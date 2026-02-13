package com.example.wms.modules.system.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.example.wms.common.Result;
import com.example.wms.entity.SysNotification;
import com.example.wms.modules.system.dto.*;
import com.example.wms.modules.system.service.NotificationService;
import com.example.wms.security.LoginUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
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
                    // 忽略解析错误
                }
            }
        }
        // 如果无法获取，返回默认值（不应该发生，因为所有接口都需要认证）
        return 1L;
    }

    @Operation(summary = "分页查询通知")
    @PostMapping("/page")
    public Result<IPage<NotificationResponse>> getNotificationPage(@Valid @RequestBody NotificationQueryRequest request) {
        Long userId = getCurrentUserId();
        System.out.println("========== Debug: getNotificationPage userId = " + userId);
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

    // ==================== 系统内部调用接口（不对外暴露） ====================

    @Operation(summary = "创建通知（系统调用）")
    @PostMapping("/internal/create")
    public Result<NotificationResponse> createNotification(@Valid @RequestBody NotificationCreateRequest request) {
        // TODO: 添加系统内部调用验证
        System.out.println("========== Debug: createNotification userId = " + request.getUserId());
        NotificationResponse response = notificationService.createNotification(request);
        return Result.success(response);
    }

    @Operation(summary = "创建测试通知")
    @PostMapping("/test/create")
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
}
