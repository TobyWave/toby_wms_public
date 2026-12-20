package com.example.wms.modules.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.wms.entity.SysNotification;
import com.example.wms.exception.BusinessException;
import com.example.wms.modules.system.dto.*;
import com.example.wms.modules.system.mapper.NotificationMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.concurrent.DelegatingSecurityContextExecutor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 通知Service
 */
@Slf4j
@Service
public class NotificationService {

    @Autowired
    private NotificationMapper notificationMapper;

    @Autowired
    @Qualifier("notificationTaskExecutor")
    private java.util.concurrent.Executor notificationTaskExecutor;

    @Autowired
    private WebSocketService webSocketService;

    /**
     * 分页查询通知
     */
    public IPage<NotificationResponse> getNotificationPage(NotificationQueryRequest request, Long userId) {
        Page<SysNotification> page = new Page<>(request.getPageNum(), request.getPageSize());
        LambdaQueryWrapper<SysNotification> queryWrapper = new LambdaQueryWrapper<>();

        // 只查询当前用户的通知
        queryWrapper.eq(SysNotification::getUserId, userId);
        queryWrapper.eq(SysNotification::getDeleted, 0);

        // 按类型筛选
        if (StringUtils.hasText(request.getType())) {
            queryWrapper.eq(SysNotification::getType, request.getType());
        }

        // 只查询未读
        if (request.getUnreadOnly()) {
            queryWrapper.eq(SysNotification::getIsRead, 0);
        }

        // 按优先级筛选
        if (StringUtils.hasText(request.getPriority())) {
            queryWrapper.eq(SysNotification::getPriority, request.getPriority());
        }

        // 关键词搜索
        if (StringUtils.hasText(request.getKeyword())) {
            queryWrapper.and(wrapper -> wrapper
                    .like(SysNotification::getTitle, request.getKeyword())
                    .or()
                    .like(SysNotification::getContent, request.getKeyword())
            );
        }

        // 按创建时间倒序
        queryWrapper.orderByDesc(SysNotification::getCreatedTime);

        IPage<SysNotification> notificationPage = notificationMapper.selectPage(page, queryWrapper);

        // 转换为响应DTO
        Page<NotificationResponse> responsePage = new Page<>(
                notificationPage.getCurrent(),
                notificationPage.getSize(),
                notificationPage.getTotal()
        );

        List<NotificationResponse> records = notificationPage.getRecords().stream()
                .map(this::convertToResponse)
                .collect(java.util.stream.Collectors.toList());

        responsePage.setRecords(records);

        return responsePage;
    }

    /**
     * 获取未读数量
     */
    public Integer getUnreadCount(Long userId) {
        LambdaQueryWrapper<SysNotification> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysNotification::getUserId, userId);
        queryWrapper.eq(SysNotification::getIsRead, 0);
        queryWrapper.eq(SysNotification::getDeleted, 0);

        return Math.toIntExact(notificationMapper.selectCount(queryWrapper));
    }

    /**
     * 根据ID获取通知
     */
    public SysNotification getNotificationById(Long id, Long userId) {
        SysNotification notification = notificationMapper.selectById(id);
        if (notification == null) {
            throw new BusinessException("通知不存在");
        }

        // 验证是否属于当前用户
        if (!notification.getUserId().equals(userId)) {
            throw new BusinessException("无权访问此通知");
        }

        if (notification.getDeleted() == 1) {
            throw new BusinessException("通知已被删除");
        }

        return notification;
    }

    /**
     * 标记为已读
     */
    @Transactional
    public void markAsRead(Long id, Long userId) {
        SysNotification notification = getNotificationById(id, userId);

        if (notification.getIsRead() == 1) {
            return; // 已经是已读状态
        }

        notification.setIsRead(1);
        notification.setReadTime(LocalDateTime.now());
        notification.setUpdatedBy(getCurrentUser());
        notification.setUpdatedTime(LocalDateTime.now());

        notificationMapper.updateById(notification);

        // 推送未读数量更新
        Integer unreadCount = getUnreadCount(userId);
        webSocketService.sendUnreadCountToUser(userId, unreadCount);
    }

    /**
     * 全部标记为已读
     */
    @Transactional
    public void markAllAsRead(Long userId) {
        LambdaQueryWrapper<SysNotification> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysNotification::getUserId, userId);
        queryWrapper.eq(SysNotification::getIsRead, 0);
        queryWrapper.eq(SysNotification::getDeleted, 0);

        List<SysNotification> unreadNotifications = notificationMapper.selectList(queryWrapper);

        for (SysNotification notification : unreadNotifications) {
            notification.setIsRead(1);
            notification.setReadTime(LocalDateTime.now());
            notification.setUpdatedBy(getCurrentUser());
            notification.setUpdatedTime(LocalDateTime.now());
            notificationMapper.updateById(notification);
        }

        // 推送未读数量更新（全部已读后未读数量为0）
        webSocketService.sendUnreadCountToUser(userId, 0);
    }

    /**
     * 删除通知
     */
    @Transactional
    public void deleteNotification(Long id, Long userId) {
        SysNotification notification = getNotificationById(id, userId);

        // 使用 MyBatis-Plus 的逻辑删除功能
        // 直接调用 removeById 方法，MyBatis-Plus 会自动将 deleted 设置为 1
        notificationMapper.deleteById(notification.getId());
    }

    /**
     * 批量删除通知
     */
    @Transactional
    public void batchDeleteNotifications(List<Long> ids, Long userId) {
        for (Long id : ids) {
            deleteNotification(id, userId);
        }
    }

    /**
     * 创建通知（系统内部调用）
     */
    @Transactional
    public NotificationResponse createNotification(NotificationCreateRequest request) {
        SysNotification notification = new SysNotification();
        notification.setUserId(request.getUserId());
        notification.setType(request.getType());
        notification.setTitle(request.getTitle());
        notification.setTitleParams(request.getTitleParams());
        notification.setContent(request.getContent());
        notification.setContentParams(request.getContentParams());
        notification.setLink(request.getLink());
        notification.setLinkText(request.getLinkText());
        notification.setLinkType(request.getLinkType() != null ? request.getLinkType() : "custom");
        notification.setLinkTarget(request.getLinkTarget() != null ? request.getLinkTarget() : "current");
        notification.setMenuId(request.getMenuId());
        notification.setIsRead(0);
        notification.setPriority(request.getPriority() != null ? request.getPriority() : "normal");
        notification.setCategory(request.getCategory() != null ? request.getCategory() : "informational");
        notification.setData(request.getData());
        notification.setDeleted(0);
        notification.setCreatedBy(getCurrentUser());
        notification.setCreatedTime(LocalDateTime.now());

        notificationMapper.insert(notification);

        // 通过WebSocket推送给用户
        NotificationResponse response = convertToResponse(notification);
        webSocketService.sendNotificationToUser(request.getUserId(), response);

        // 推送未读数量更新
        Integer unreadCount = getUnreadCount(request.getUserId());
        webSocketService.sendUnreadCountToUser(request.getUserId(), unreadCount);

        return response;
    }

    /**
     * 获取统计信息
     */
    public Map<String, Object> getStatistics(Long userId) {
        Map<String, Object> stats = new HashMap<>();

        // 全部通知数量
        LambdaQueryWrapper<SysNotification> allWrapper = new LambdaQueryWrapper<>();
        allWrapper.eq(SysNotification::getUserId, userId);
        allWrapper.eq(SysNotification::getDeleted, 0);
        stats.put("total", notificationMapper.selectCount(allWrapper));

        // 未读数量
        stats.put("unread", getUnreadCount(userId));

        // 待处理数量（可操作且未读）
        LambdaQueryWrapper<SysNotification> actionableWrapper = new LambdaQueryWrapper<>();
        actionableWrapper.eq(SysNotification::getUserId, userId);
        actionableWrapper.eq(SysNotification::getCategory, "actionable");
        actionableWrapper.eq(SysNotification::getIsRead, 0);
        actionableWrapper.eq(SysNotification::getDeleted, 0);
        stats.put("actionable", notificationMapper.selectCount(actionableWrapper));

        // 已读数量
        LambdaQueryWrapper<SysNotification> readWrapper = new LambdaQueryWrapper<>();
        readWrapper.eq(SysNotification::getUserId, userId);
        readWrapper.eq(SysNotification::getIsRead, 1);
        readWrapper.eq(SysNotification::getDeleted, 0);
        stats.put("read", notificationMapper.selectCount(readWrapper));

        return stats;
    }

    /**
     * 删除所有已读通知
     */
    @Transactional
    public void deleteAllReadNotifications(Long userId) {
        LambdaQueryWrapper<SysNotification> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysNotification::getUserId, userId);
        queryWrapper.eq(SysNotification::getIsRead, 1);
        queryWrapper.eq(SysNotification::getDeleted, 0);

        List<SysNotification> readNotifications = notificationMapper.selectList(queryWrapper);

        // 使用 MyBatis-Plus 的逻辑删除功能
        for (SysNotification notification : readNotifications) {
            notificationMapper.deleteById(notification.getId());
        }
    }

    // ==================== 私有方法 ====================

    private NotificationResponse convertToResponse(SysNotification notification) {
        NotificationResponse response = new NotificationResponse();
        response.setId(notification.getId());
        response.setUserId(notification.getUserId());
        response.setType(notification.getType());
        response.setTitle(notification.getTitle());
        response.setTitleParams(notification.getTitleParams());
        response.setContent(notification.getContent());
        response.setContentParams(notification.getContentParams());
        response.setLink(notification.getLink());
        response.setLinkText(notification.getLinkText());
        response.setLinkType(notification.getLinkType());
        response.setLinkTarget(notification.getLinkTarget());
        response.setMenuId(notification.getMenuId());
        response.setIsRead(notification.getIsRead());
        response.setPriority(notification.getPriority());
        response.setCategory(notification.getCategory());
        response.setData(notification.getData());
        response.setReadTime(notification.getReadTime());
        response.setCreatedTime(notification.getCreatedTime());

        return response;
    }

    private String getCurrentUser() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            return "system";
        }
        return auth.getName();
    }

    // ==================== 多目标通知方法 ====================

    @Autowired
    private com.example.wms.modules.system.mapper.UserRoleMapper userRoleMapper;

    @Autowired
    private com.example.wms.modules.system.mapper.UserMapper userMapper;

    @Autowired
    private NotificationTaskManager taskManager;

    /**
     * 统一创建通知入口（支持多种目标类型）
     * 小规模（<500用户）同步处理，大规模异步处理
     */
    public NotificationBatchResult createNotification(com.example.wms.modules.system.dto.NotificationTargetRequest request) {
        // 根据目标类型预估用户数量，决定同步/异步
        int estimatedUserCount = estimateUserCount(request.getTargetType(), request.getTargetId());

        // 小于500用户：同步处理
        if (estimatedUserCount < 500) {
            return createNotificationSync(request);
        }

        // 大于等于500用户：异步处理
        return createNotificationAsync(request);
    }

    /**
     * 预估用户数量
     */
    private int estimateUserCount(com.example.wms.enums.NotificationTargetType targetType, String targetId) {
        switch (targetType) {
            case USER:
                return 1;
            case ROLE:
                if (targetId != null) {
                    try {
                        Long roleId = Long.parseLong(targetId);
                        java.util.List<Long> userIds = userRoleMapper.selectActiveUserIdsByRoleId(roleId);
                        return userIds.size();
                    } catch (NumberFormatException e) {
                        return 0;
                    }
                }
                return 0;
            case ALL:
                // 全员广播假设大于500，使用异步
                return 1000;
            default:
                return 0;
        }
    }

    /**
     * 同步创建通知
     */
    @Transactional
    public NotificationBatchResult createNotificationSync(com.example.wms.modules.system.dto.NotificationTargetRequest request) {
        switch (request.getTargetType()) {
            case USER:
                return createSingleNotification(request);
            case ROLE:
                return createRoleNotificationSync(request);
            case ALL:
                return createBroadcastNotificationSync(request);
            default:
                throw new BusinessException("不支持的目标类型: " + request.getTargetType());
        }
    }

    /**
     * 异步创建通知
     */
    public NotificationBatchResult createNotificationAsync(com.example.wms.modules.system.dto.NotificationTargetRequest request) {
        // 生成batchId
        Long batchId = System.currentTimeMillis();

        // 预估用户数量
        int estimatedCount = estimateUserCount(request.getTargetType(), request.getTargetId());

        // 创建任务记录
        NotificationTaskManager.TaskInfo taskInfo = taskManager.createTask(batchId, estimatedCount);

        // 异步执行
        java.util.concurrent.CompletableFuture.runAsync(() -> {
            try {
                taskManager.markRunning(batchId);

                switch (request.getTargetType()) {
                    case ROLE:
                        createRoleNotificationAsync(request, batchId, taskInfo);
                        break;
                    case ALL:
                        createBroadcastNotificationAsync(request, batchId, taskInfo);
                        break;
                    default:
                        throw new BusinessException("异步不支持的目标类型: " + request.getTargetType());
                }

                taskManager.markCompleted(batchId);
            } catch (Exception e) {
                log.error("异步创建通知失败", e);
                taskManager.markFailed(batchId, e.getMessage());
            }
        }, new DelegatingSecurityContextExecutor(notificationTaskExecutor));

        // 返回任务信息
        NotificationBatchResult result = new NotificationBatchResult();
        result.setBatchId(batchId);
        result.setTargetType(request.getTargetType().name());
        // targetId: String -> Long conversion for result
        String targetIdStr = request.getTargetId();
        Long targetId = targetIdStr != null && !targetIdStr.isEmpty() ? Long.parseLong(targetIdStr) : null;
        result.setTargetId(targetId);
        result.setTotalCount(estimatedCount);
        result.setSuccessCount(0);
        result.setFailedCount(0);
        return result;
    }

    /**
     * 创建单个用户通知（兼容现有逻辑）
     */
    private NotificationBatchResult createSingleNotification(com.example.wms.modules.system.dto.NotificationTargetRequest request) {
        // 转换为现有的 NotificationCreateRequest
        NotificationCreateRequest createRequest = convertToCreateRequest(request);
        // 生成batchId
        Long batchId = System.currentTimeMillis();
        // 注意：NotificationCreateRequest 没有 batchId 和 targetType 字段，这里直接使用现有方法
        NotificationResponse response = createNotification(createRequest);

        return NotificationBatchResult.success("USER", null, batchId, 1);
    }

    /**
     * 按角色创建通知（同步）
     */
    @Transactional
    public NotificationBatchResult createRoleNotificationSync(com.example.wms.modules.system.dto.NotificationTargetRequest request) {
        if (request.getTargetId() == null) {
            throw new BusinessException("角色ID不能为空");
        }

        // 1. 查询角色下所有用户
        Long roleId = Long.parseLong(request.getTargetId());
        java.util.List<Long> userIds = userRoleMapper.selectActiveUserIdsByRoleId(roleId);

        if (userIds.isEmpty()) {
            return NotificationBatchResult.failure("ROLE", roleId,
                "该角色下没有有效用户");
        }

        // 2. 批量创建通知
        return createBulkNotifications(request, userIds);
    }

    /**
     * 按角色创建通知（异步）
     */
    private void createRoleNotificationAsync(com.example.wms.modules.system.dto.NotificationTargetRequest request,
                                            Long batchId,
                                            NotificationTaskManager.TaskInfo taskInfo) {
        if (request.getTargetId() == null) {
            throw new BusinessException("角色ID不能为空");
        }

        // 1. 查询角色下所有用户
        Long roleId = Long.parseLong(request.getTargetId());
        java.util.List<Long> userIds = userRoleMapper.selectActiveUserIdsByRoleId(roleId);

        if (userIds.isEmpty()) {
            taskManager.markFailed(batchId, "该角色下没有有效用户");
            return;
        }

        // 更新任务总数
        taskInfo.setTotalCount(userIds.size());

        // 2. 批量创建通知
        createBulkNotificationsAsync(request, userIds, batchId, taskInfo);
    }

    /**
     * 创建全员广播通知（同步）
     */
    @Transactional
    public NotificationBatchResult createBroadcastNotificationSync(com.example.wms.modules.system.dto.NotificationTargetRequest request) {
        // 1. 查询所有活跃用户
        java.util.List<Long> userIds = userMapper.selectAllActiveUserIds();

        if (userIds.isEmpty()) {
            return NotificationBatchResult.failure("ALL", null,
                "系统中没有有效用户");
        }

        // 2. 批量创建通知
        return createBulkNotifications(request, userIds);
    }

    /**
     * 创建全员广播通知（异步）
     */
    private void createBroadcastNotificationAsync(com.example.wms.modules.system.dto.NotificationTargetRequest request,
                                                 Long batchId,
                                                 NotificationTaskManager.TaskInfo taskInfo) {
        // 1. 查询所有活跃用户
        java.util.List<Long> userIds = userMapper.selectAllActiveUserIds();

        if (userIds.isEmpty()) {
            taskManager.markFailed(batchId, "系统中没有有效用户");
            return;
        }

        // 更新任务总数
        taskInfo.setTotalCount(userIds.size());

        // 2. 批量创建通知
        createBulkNotificationsAsync(request, userIds, batchId, taskInfo);
    }

    /**
     * 批量创建通知（同步核心方法）
     */
    @Transactional
    public NotificationBatchResult createBulkNotifications(com.example.wms.modules.system.dto.NotificationTargetRequest request,
                                                          java.util.List<Long> userIds) {
        Long batchId = System.currentTimeMillis();
        return doCreateBulkNotifications(request, userIds, batchId, null);
    }

    /**
     * 批量创建通知（异步核心方法）
     */
    private void createBulkNotificationsAsync(com.example.wms.modules.system.dto.NotificationTargetRequest request,
                                             java.util.List<Long> userIds,
                                             Long batchId,
                                             NotificationTaskManager.TaskInfo taskInfo) {
        doCreateBulkNotifications(request, userIds, batchId, taskInfo);
    }

    /**
     * 执行批量创建通知
     */
    private NotificationBatchResult doCreateBulkNotifications(com.example.wms.modules.system.dto.NotificationTargetRequest request,
                                                             java.util.List<Long> userIds,
                                                             Long batchId,
                                                             NotificationTaskManager.TaskInfo taskInfo) {
        String targetType = request.getTargetType().name();
        String targetIdStr = request.getTargetId();
        Long targetId = targetIdStr != null ? Long.parseLong(targetIdStr) : null;

        // 构建通知实体列表
        java.util.List<SysNotification> notifications = new java.util.ArrayList<>();
        LocalDateTime now = LocalDateTime.now();

        for (Long userId : userIds) {
            SysNotification notification = new SysNotification();
            notification.setUserId(userId);
            notification.setTargetType(targetType);
            notification.setTargetId(targetId);
            notification.setBatchId(batchId);
            notification.setType(request.getType());
            notification.setTitle(request.getTitle());
            notification.setTitleParams(request.getTitleParams());
            notification.setContent(request.getContent());
            notification.setContentParams(request.getContentParams());
            notification.setLink(request.getLink());
            notification.setLinkText(request.getLinkText());
            notification.setLinkType(request.getLinkType() != null ? request.getLinkType() : "custom");
            notification.setLinkTarget(request.getLinkTarget() != null ? request.getLinkTarget() : "current");
            // 转换menuId字符串为Long
            if (request.getMenuId() != null && !request.getMenuId().isEmpty()) {
                try {
                    notification.setMenuId(Long.parseLong(request.getMenuId()));
                } catch (NumberFormatException e) {
                    // 如果转换失败，保持为null
                    notification.setMenuId(null);
                }
            }
            notification.setIsRead(0);
            notification.setPriority(request.getPriority() != null ? request.getPriority() : "normal");
            notification.setCategory(request.getCategory() != null ? request.getCategory() : "informational");
            notification.setData(request.getData());
            notification.setDeleted(0);
            notification.setCreatedBy(getCurrentUser());
            notification.setCreatedTime(now);

            notifications.add(notification);
        }

        // 批量插入
        int batchSize = 1000;
        int successCount = 0;
        int failedCount = 0;
        java.util.List<Long> failedUserIds = new java.util.ArrayList<>();

        // 分批处理
        for (int i = 0; i < notifications.size(); i += batchSize) {
            int end = Math.min(i + batchSize, notifications.size());
            java.util.List<SysNotification> batch = notifications.subList(i, end);

            try {
                for (SysNotification notification : batch) {
                    notificationMapper.insert(notification);
                    successCount++;

                    // 更新进度（异步模式）
                    if (taskInfo != null) {
                        taskManager.updateProgress(batchId,
                            successCount + failedCount, successCount, failedCount);
                    }
                }
            } catch (Exception e) {
                log.error("批量插入通知失败", e);
                // 单条处理失败的记录
                for (SysNotification notification : batch) {
                    try {
                        notificationMapper.insert(notification);
                        successCount++;
                    } catch (Exception ex) {
                        failedCount++;
                        failedUserIds.add(notification.getUserId());
                        log.error("插入通知失败，用户ID: {}", notification.getUserId(), ex);
                    }
                }

                // 更新进度（异步模式）
                if (taskInfo != null) {
                    taskManager.updateProgress(batchId,
                        successCount + failedCount, successCount, failedCount);
                }
            }
        }

        // 异步推送通知
        asyncPushNotifications(notifications, failedUserIds);

        // 构建结果
        NotificationBatchResult result = new NotificationBatchResult();
        result.setTargetType(targetType);
        result.setTargetId(targetId);
        result.setBatchId(batchId);
        result.setTotalCount(userIds.size());
        result.setSuccessCount(successCount);
        result.setFailedCount(failedCount);
        result.setFailedUserIds(failedUserIds);

        return result;
    }

    /**
     * 异步推送通知（使用现有线程池）
     */
    @org.springframework.scheduling.annotation.Async("notificationExecutor")
    private void asyncPushNotifications(java.util.List<SysNotification> notifications,
                                       java.util.List<Long> failedUserIds) {
        for (SysNotification notification : notifications) {
            // 跳过插入失败的记录
            if (failedUserIds.contains(notification.getUserId())) {
                continue;
            }

            try {
                NotificationResponse response = convertToResponse(notification);
                webSocketService.sendNotificationToUser(notification.getUserId(), response);

                // 推送未读数量更新
                Integer unreadCount = getUnreadCount(notification.getUserId());
                webSocketService.sendUnreadCountToUser(notification.getUserId(), unreadCount);
            } catch (Exception e) {
                log.error("推送通知失败，用户ID: {}", notification.getUserId(), e);
            }
        }
    }

    /**
     * 查询任务状态
     */
    public NotificationTaskManager.TaskInfo getTaskStatus(Long batchId) {
        return taskManager.getTask(batchId);
    }

    /**
     * 转换为现有的NotificationCreateRequest
     */
    private NotificationCreateRequest convertToCreateRequest(com.example.wms.modules.system.dto.NotificationTargetRequest request) {
        NotificationCreateRequest createRequest = new NotificationCreateRequest();
        // 当targetType=USER时，targetId就是userId
        String targetIdStr = request.getTargetId();
        Long userId = targetIdStr != null ? Long.parseLong(targetIdStr) : null;
        createRequest.setUserId(userId);
        createRequest.setType(request.getType());
        createRequest.setTitle(request.getTitle());
        createRequest.setTitleParams(request.getTitleParams());
        createRequest.setContent(request.getContent());
        createRequest.setContentParams(request.getContentParams());
        createRequest.setLink(request.getLink());
        createRequest.setLinkText(request.getLinkText());
        createRequest.setLinkType(request.getLinkType());
        createRequest.setLinkTarget(request.getLinkTarget());
        // menuId: String -> Long conversion (snowflake ID)
        String menuIdStr = request.getMenuId();
        if (menuIdStr != null && !menuIdStr.isEmpty()) {
            try {
                createRequest.setMenuId(Long.parseLong(menuIdStr));
            } catch (NumberFormatException e) {
                createRequest.setMenuId(null);
            }
        } else {
            createRequest.setMenuId(null);
        }
        createRequest.setPriority(request.getPriority());
        createRequest.setCategory(request.getCategory());
        createRequest.setData(request.getData());
        return createRequest;
    }
}
