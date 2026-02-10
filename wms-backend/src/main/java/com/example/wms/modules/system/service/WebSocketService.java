package com.example.wms.modules.system.service;

import com.example.wms.modules.system.dto.NotificationResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.lang.NonNull;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

/**
 * WebSocket推送服务
 */
@Service
public class WebSocketService {

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    /**
     * 向指定用户推送通知
     *
     * @param userId 用户ID
     * @param notification 通知对象
     */
    public void sendNotificationToUser(@NonNull Long userId, @NonNull NotificationResponse notification) {
        // 使用用户专属队列推送消息
        // /queue/user/{userId}/notifications 会被转换为 /user/queue/notifications
        messagingTemplate.convertAndSendToUser(
                userId.toString(),
                "/queue/notifications",
                notification
        );
    }

    /**
     * 向指定用户推送未读数量更新
     *
     * @param userId 用户ID
     * @param count 未读数量
     */
    public void sendUnreadCountToUser(@NonNull Long userId, @NonNull Integer count) {
        UnreadCountMessage message = new UnreadCountMessage(count);
        messagingTemplate.convertAndSendToUser(
                userId.toString(),
                "/queue/unread-count",
                message
        );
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
}
