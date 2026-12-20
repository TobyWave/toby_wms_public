package com.example.wms.modules.system.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.example.wms.common.Result;
import com.example.wms.entity.SysNotification;
import com.example.wms.exception.BusinessException;
import com.example.wms.security.AuthExpressions;
import com.example.wms.modules.system.dto.*;
import com.example.wms.modules.system.mapper.NotificationMapper;
import com.example.wms.modules.system.service.NotificationService;
import com.example.wms.modules.system.service.NotificationTaskManager;
import com.example.wms.security.LoginUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 通知Controller
 */
@Tag(name = "通知管理", description = "通知管理接口")
@RestController
@RequestMapping("/api/sys/notifications")
@SecurityRequirement(name = "Bearer")
@Slf4j
public class NotificationController {

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private NotificationMapper notificationMapper;

    /**
     * 从Spring Security上下文获取当前登录用户ID
     * 支持 LoginUser 和 UsernamePasswordAuthenticationToken（WebSocket 连接）
     */
    private Long getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null) {
            // 支持 LoginUser（HTTP 请求）
            if (authentication.getPrincipal() instanceof LoginUser) {
                LoginUser loginUser = (LoginUser) authentication.getPrincipal();
                return loginUser.getUserId();
            }
            // 支持 UsernamePasswordAuthenticationToken（WebSocket 连接）
            // WebSocketAuthChannelInterceptor 将 userId 存储在 details 中
            if (authentication.getDetails() instanceof Long) {
                return (Long) authentication.getDetails();
            }
            // 从 Principal 的 name 获取（现在是 userId 字符串）
            if (authentication.getName() != null) {
                try {
                    return Long.parseLong(authentication.getName());
                } catch (NumberFormatException e) {
                    // 用户名不是数字时继续失败
                }
            }
        }
        throw new BusinessException("无法获取当前用户");
    }

    @Operation(summary = "分页查询通知")
    @PostMapping("/page")
    public Result<IPage<NotificationResponse>> getNotificationPage(@Valid @RequestBody NotificationQueryRequest request) {
        Long userId = getCurrentUserId();
        IPage<NotificationResponse> page = notificationService.getNotificationPage(request, userId);
        return Result.success(page);
    }

    @Operation(summary = "获取未读数量")
    @GetMapping("/unread-count")
    public Result<Integer> getUnreadCount() {
        Long userId = getCurrentUserId();
        Integer count = notificationService.getUnreadCount(userId);
        return Result.success(count);
    }

    @Operation(summary = "根据ID获取通知")
    @PostMapping("/get-by-id")
    public Result<SysNotification> getNotificationById(@Valid @RequestBody NotificationIdRequest request) {
        Long userId = getCurrentUserId();
        return Result.success(
                notificationService.getNotificationById(request.getNotificationId(), userId)
        );
    }

    @Operation(summary = "标记为已读")
    @PostMapping("/{id}/read")
    public Result<Void> markAsRead(
            @Parameter(description = "通知ID") @PathVariable Long id) {
        Long userId = getCurrentUserId();
        notificationService.markAsRead(id, userId);
        return Result.success();
    }

    @Operation(summary = "全部标记为已读")
    @PostMapping("/read-all")
    public Result<Void> markAllAsRead() {
        Long userId = getCurrentUserId();
        notificationService.markAllAsRead(userId);
        return Result.success();
    }

    @Operation(summary = "删除通知")
    @PostMapping("/delete")
    public Result<Void> deleteNotification(@Valid @RequestBody NotificationIdRequest request) {
        Long userId = getCurrentUserId();
        notificationService.deleteNotification(request.getNotificationId(), userId);
        return Result.success();
    }

    @Operation(summary = "批量删除通知")
    @PostMapping("/batch-delete")
    public Result<Void> batchDeleteNotifications(@Valid @RequestBody NotificationBatchDeleteRequest request) {
        Long userId = getCurrentUserId();
        notificationService.batchDeleteNotifications(request.getNotificationIds(), userId);
        return Result.success();
    }

    @Operation(summary = "获取统计信息")
    @GetMapping("/statistics")
    public Result<Map<String, Object>> getStatistics() {
        Long userId = getCurrentUserId();
        Map<String, Object> stats = notificationService.getStatistics(userId);
        return Result.success(stats);
    }

    @Operation(summary = "删除所有已读通知")
    @PostMapping("/delete-all-read")
    public Result<Void> deleteAllReadNotifications() {
        Long userId = getCurrentUserId();
        notificationService.deleteAllReadNotifications(userId);
        return Result.success();
    }

    // ==================== 系统通知创建（仅管理员） ====================

    @Operation(summary = "创建通知（系统调用）")
    @PostMapping("/internal/create")
    @PreAuthorize(AuthExpressions.ADMIN)
    public Result<NotificationResponse> createNotification(@Valid @RequestBody NotificationCreateRequest request) {
        NotificationResponse response = notificationService.createNotification(request);
        return Result.success(response);
    }

    @Operation(summary = "创建测试通知")
    @PostMapping("/test/create")
    @PreAuthorize(AuthExpressions.ADMIN)
    public Result<NotificationResponse> createTestNotification() {
        Long userId = getCurrentUserId();
        NotificationCreateRequest request = new NotificationCreateRequest();
        request.setUserId(userId);
        request.setType("info");
        request.setTitle("测试通知");
        request.setContent("这是一条测试通知，用于验证 WebSocket 推送功能。");
        request.setPriority("normal");
        request.setCategory("informational");
        request.setLink("/notifications");
        request.setLinkText("查看详情");
        request.setLinkType("custom");
        request.setLinkTarget("current");

        NotificationResponse response = notificationService.createNotification(request);
        return Result.success(response);
    }

    // ==================== 新增多目标通知接口 ====================

    @Operation(summary = "创建通知（支持多种目标类型）")
    @PostMapping("/create")
    @PreAuthorize(AuthExpressions.NOTIFICATIONS)
    public Result<NotificationBatchResult> createNotificationTarget(
            @Valid @RequestBody com.example.wms.modules.system.dto.NotificationTargetRequest request) {
        NotificationBatchResult result = notificationService.createNotification(request);
        return Result.success(result);
    }

    @Operation(summary = "按角色发送通知")
    @PostMapping("/send-to-role")
    @PreAuthorize(AuthExpressions.NOTIFICATIONS)
    public Result<NotificationBatchResult> sendToRole(
            @Parameter(description = "角色ID") @RequestParam String roleId,
            @RequestBody com.example.wms.modules.system.dto.NotificationTargetRequest request) {

        // 先设置目标类型，避免验证失败
        request.setTargetType(com.example.wms.enums.NotificationTargetType.ROLE);
        request.setTargetId(roleId);

        NotificationBatchResult result = notificationService.createNotification(request);
        return Result.success(result);
    }

    @Operation(summary = "全员广播")
    @PostMapping("/broadcast")
    @PreAuthorize(AuthExpressions.NOTIFICATIONS)
    public Result<NotificationBatchResult> broadcast(
            @RequestBody com.example.wms.modules.system.dto.NotificationTargetRequest request) {

        // 先设置目标类型，避免验证失败
        request.setTargetType(com.example.wms.enums.NotificationTargetType.ALL);

        NotificationBatchResult result = notificationService.createNotification(request);
        return Result.success(result);
    }

    @Operation(summary = "查询任务状态（异步任务）")
    @GetMapping("/task/{batchId}")
    @PreAuthorize(AuthExpressions.NOTIFICATIONS)
    public Result<NotificationTaskManager.TaskInfo> getTaskStatus(
            @Parameter(description = "批量ID/任务ID") @PathVariable Long batchId) {

        NotificationTaskManager.TaskInfo taskInfo = notificationService.getTaskStatus(batchId);
        if (taskInfo == null) {
            return Result.error("任务不存在或已过期");
        }
        return Result.success(taskInfo);
    }

    @Operation(summary = "查询批量通知结果")
    @GetMapping("/batch/{batchId}")
    @PreAuthorize(AuthExpressions.NOTIFICATIONS)
    public Result<NotificationBatchResult> getBatchResult(
            @Parameter(description = "批量ID") @PathVariable Long batchId) {

        // 查询该批次的通知统计信息
        LambdaQueryWrapper<SysNotification> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysNotification::getBatchId, batchId);
        queryWrapper.eq(SysNotification::getDeleted, 0);

        java.util.List<SysNotification> notifications = notificationMapper.selectList(queryWrapper);

        NotificationBatchResult result = new NotificationBatchResult();
        result.setBatchId(batchId);
        result.setTotalCount(notifications.size());

        if (!notifications.isEmpty()) {
            SysNotification first = notifications.get(0);
            result.setTargetType(first.getTargetType());
            result.setTargetId(first.getTargetId());
        }

        return Result.success(result);
    }
}
