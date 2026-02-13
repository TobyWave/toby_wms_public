package com.example.wms.modules.system.service;

import com.example.wms.modules.system.dto.NotificationResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.lang.NonNull;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.user.SimpUserRegistry;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * WebSocket推送服务
 */
@Service
public class WebSocketService {

    private static final Logger log = LoggerFactory.getLogger(WebSocketService.class);

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    @Autowired(required = false)
    private SimpUserRegistry userRegistry;

    /**
     * 调试方法：打印 messagingTemplate 的信息
     */
    private void logMessagingTemplateInfo() {
        if (messagingTemplate != null) {
            log.info("MessagingTemplate is available");
        } else {
            log.warn("MessagingTemplate is NULL!");
        }
    }

    /**
     * 强制广播消息到用户的所有会话（降级方案）
     * 如果 convertAndSendToUser 由于会话问题失败，使用直接广播
     */
    private void broadcastToUserSessions(Long userId, String destination, Object message) {
        // 直接发送到 /user/{userId}/queue/...，绕过 Spring 的会话管理
        String broadcastDestination = "/user/" + userId.toString() + destination;
        try {
            messagingTemplate.convertAndSend(broadcastDestination, message);
            log.info("Broadcast to: {} for user: {}", broadcastDestination, userId);
        } catch (Exception e) {
            log.error("Failed to broadcast to: {}", broadcastDestination, e);
        }
    }

    /**
     * 检查用户会话是否存在（用于调试）
     */
    private void logUserSessionInfo(Long userId) {
        if (userRegistry == null) {
            log.warn("UserRegistry is null, cannot check user sessions");
            return;
        }
        try {
            // 使用 userRegistry 检查用户的会话状态
            log.info("User session check: userId={}, registry available", userId);
        } catch (Exception e) {
            log.warn("Failed to check user sessions: {}", e.getMessage());
        }
    }

    /**
     * 向指定用户推送通知
     *
     * @param userId 用户ID
     * @param notification 通知对象
     */
    public void sendNotificationToUser(@NonNull Long userId, @NonNull NotificationResponse notification) {
        log.info("Sending notification to user: userId={}, notificationId={}", userId, notification.getId());
        // 使用用户专属队列推送消息
        // /queue/user/{userId}/notifications 会被转换为 /user/queue/notifications
        messagingTemplate.convertAndSendToUser(
                userId.toString(),
                "/queue/notifications",
                notification
        );
        log.info("Notification sent to: /user/{}/queue/notifications", userId);
    }

    /**
     * 向指定用户推送未读数量更新
     *
     * @param userId 用户ID
     * @param count 未读数量
     */
    public void sendUnreadCountToUser(@NonNull Long userId, @NonNull Integer count) {
        log.info("Sending unread count to user: userId={}, count={}", userId, count);
        UnreadCountMessage message = new UnreadCountMessage(count);
        messagingTemplate.convertAndSendToUser(
                userId.toString(),
                "/queue/unread-count",
                message
        );
        log.info("Unread count sent to: /user/{}/queue/unread-count", userId);
    }

    /**
     * 向指定用户推送导出任务更新
     *
     * @param userId 用户ID
     * @param message 导出任务消息
     */
    @SuppressWarnings("null")
    public void sendExportTaskToUser(@NonNull Long userId, @NonNull com.example.wms.modules.system.dto.ExportTaskWebSocketMessage message) {
        log.info("========== sendExportTaskToUser START ==========");
        log.info("Sending export task to user: userId={}, messageType={}", userId, message.getMessageType());
        log.info("userId (Long): {} | userId (String): {}", userId, userId.toString());
        logMessagingTemplateInfo();
        logUserSessionInfo(userId);

        String destination = "/queue/export-tasks";

        // 先尝试通过 Spring 的用户会话机制发送
        try {
            String userIdStr = userId.toString();
            String fullDestination = "/user/" + userIdStr + destination;

            log.info("Attempting convertAndSendToUser with:");
            log.info("  - User: {}", userIdStr);
            log.info("  - Destination: {}", destination);
            log.info("  - Full path: {}", fullDestination);

            // Spring会自动添加 /user/ 前缀
            // 所以 convertAndSendToUser(userId, "/queue/export-tasks") 会发送到 /user/{userId}/queue/export-tasks
            messagingTemplate.convertAndSendToUser(
                    userIdStr,
                    destination,
                    message
            );
            log.info("Export task sent via convertAndSendToUser to: {} for user: {}", fullDestination, userId);
        } catch (Exception e) {
            log.error("Failed to send via convertAndSendToUser: {}", e.getMessage(), e);
            // 降级：使用直接广播到用户的所有会话
            log.warn("convertAndSendToUser failed, using broadcast fallback");
            broadcastToUserSessions(userId, destination, message);
        }
        log.info("========== sendExportTaskToUser END ==========");
    }

    /**
     * 向指定用户推送导出待下载数量更新
     *
     * @param userId 用户ID
     * @param pendingCount 待下载数量
     */
    @SuppressWarnings("null")
    public void sendExportPendingCountToUser(@NonNull Long userId, @NonNull Integer pendingCount) {
        log.info("========== sendExportPendingCountToUser START ==========");
        log.info("Sending export pending count to user: userId={}, pendingCount={}", userId, pendingCount);
        log.info("userId (Long): {} | userId (String): {}", userId, userId.toString());
        logUserSessionInfo(userId);

        String queueDestination = "/queue/export-pending-count";
        String userIdStr = userId.toString();
        String fullDestination = "/user/" + userIdStr + queueDestination;

        log.info("Attempting to send to: {}", fullDestination);

        // 方法1: 先尝试 convertAndSendToUser
        try {
            messagingTemplate.convertAndSendToUser(
                    userIdStr,
                    queueDestination,
                    new ExportPendingCountMessage(pendingCount)
            );
            log.info("Method 1 (convertAndSendToUser) succeeded");
        } catch (Exception e) {
            log.warn("Method 1 (convertAndSendToUser) failed: {}", e.getMessage());
        }

        // 方法2: 直接 convertAndSend 到完整路径（绕过会话查找）
        try {
            messagingTemplate.convertAndSend(fullDestination, new ExportPendingCountMessage(pendingCount));
            log.info("Method 2 (direct convertAndSend to {}) succeeded", fullDestination);
        } catch (Exception e) {
            log.error("Method 2 (direct convertAndSend) failed: {}", e.getMessage(), e);
        }

        log.info("========== sendExportPendingCountToUser END ==========");
    }

    /**
     * 广播消息（不推荐使用，仅用于特殊情况）
     *
     * @param destination 目标地址
     * @param message 消息内容
     */
    public void broadcast(@NonNull String destination, @NonNull Object message) {
        messagingTemplate.convertAndSend(destination, message);
    }

    /**
     * 未读数量消息
     */
    public static class UnreadCountMessage {
        private Integer count;

        public UnreadCountMessage(Integer count) {
            this.count = count;
        }

        public Integer getCount() {
            return count;
        }

        public void setCount(Integer count) {
            this.count = count;
        }
    }

    /**
     * 导出待下载数量消息
     */
    public static class ExportPendingCountMessage {
        private Integer pendingCount;

        public ExportPendingCountMessage(Integer pendingCount) {
            this.pendingCount = pendingCount;
        }

        public Integer getPendingCount() {
            return pendingCount;
        }

        public void setPendingCount(Integer pendingCount) {
            this.pendingCount = pendingCount;
        }
    }
}
