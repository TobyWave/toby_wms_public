package com.example.wms.modules.system.service;

import com.example.wms.modules.system.dto.NotificationResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.lang.NonNull;
import org.springframework.messaging.simp.SimpMessagingTemplate;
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
}
