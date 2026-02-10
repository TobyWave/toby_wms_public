package com.example.wms.modules.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.wms.entity.SysNotification;
import com.example.wms.exception.BusinessException;
import com.example.wms.modules.system.dto.*;
import com.example.wms.modules.system.mapper.NotificationMapper;
import org.springframework.beans.factory.annotation.Autowired;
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
@Service
public class NotificationService {

    @Autowired
    private NotificationMapper notificationMapper;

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

        // 逻辑删除
        notification.setDeleted(1);
        notification.setUpdatedBy(getCurrentUser());
        notification.setUpdatedTime(LocalDateTime.now());

        notificationMapper.updateById(notification);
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
        notification.setCreatedBy("system");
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

        for (SysNotification notification : readNotifications) {
            notification.setDeleted(1);
            notification.setUpdatedBy(getCurrentUser());
            notification.setUpdatedTime(LocalDateTime.now());
            notificationMapper.updateById(notification);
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
        // TODO: 从Spring Security上下文获取当前登录用户
        return "system";
    }
}
