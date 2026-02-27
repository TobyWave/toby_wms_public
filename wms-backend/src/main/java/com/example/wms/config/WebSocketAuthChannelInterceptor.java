package com.example.wms.config;

import com.example.wms.security.JwtUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.lang.NonNull;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;

import java.util.Collections;

/**
 * WebSocket 认证拦截器
 * 用于验证 STOMP 连接中的 JWT token
 */
@Component
public class WebSocketAuthChannelInterceptor implements ChannelInterceptor {

    private static final Logger logger = LoggerFactory.getLogger(WebSocketAuthChannelInterceptor.class);

    private final JwtUtil jwtUtil;

    public WebSocketAuthChannelInterceptor(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    @NonNull
    public Message<?> preSend(@NonNull Message<?> message, @NonNull MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);

        if (accessor == null) {
            logger.warn("Message accessor is null, returning message as-is");
            return message;
        }

        // 记录所有命令类型，用于调试
        StompCommand command = accessor.getCommand();
        if (command != null) {
            logger.info("WebSocket command: {}", command);
        }

        // 只在 CONNECT 命令时进行认证
        if (StompCommand.CONNECT.equals(accessor.getCommand())) {
            logger.info("========== WebSocket CONNECT received ==========");
            // 获取连接头信息用于调试
            java.util.Map<String, Object> headers = new java.util.HashMap<>();
            if (accessor.getFirstNativeHeader("Authorization") != null) {
                headers.put("Authorization", "Bearer ***");
            }
            if (accessor.getFirstNativeHeader("token") != null) {
                headers.put("token", "***");
            }
            logger.info("Connect headers (filtered): {}", headers);

            String token = extractToken(accessor);
            logger.info("Extracted token: {}", token != null ? "Token found (length: " + token.length() + ")" : "No token found");

            if (token != null && !token.isEmpty()) {
                try {
                    // 验证 token
                    String username = jwtUtil.getUsernameFromToken(token);
                    Long userId = jwtUtil.getUserIdFromToken(token);

                    logger.info("Token parsed - username: {}, userId: {}", username, userId);

                    if (!jwtUtil.isTokenExpired(token)) {
                        logger.info("WebSocket authenticated user: {}, userId: {}", username, userId);

                        // 设置认证信息到 Spring Security 上下文
                        // 使用 userId 作为 Principal 的 name，确保 convertAndSendToUser() 正确路由
                        String userIdStr = userId.toString();
                        UsernamePasswordAuthenticationToken authentication =
                            new UsernamePasswordAuthenticationToken(
                                userIdStr,  // 使用 userId 字符串作为用户标识
                                null,
                                Collections.singletonList(new SimpleGrantedAuthority("ROLE_USER"))
                            );
                        // 将 userId 存储在 details 中供后续使用
                        authentication.setDetails(userId);
                        accessor.setUser(authentication);

                        logger.info("WebSocket Principal set - name: {}, details (userId): {}", authentication.getName(), authentication.getDetails());

                        // 将 userId 存储到 session 属性中，供后续使用
                        java.util.Map<String, Object> sessionAttributes = accessor.getSessionAttributes();
                        if (sessionAttributes != null) {
                            sessionAttributes.put("userId", userId);
                            sessionAttributes.put("username", username);
                            logger.info("WebSocket session attributes set - userId: {}, username: {}", userId, username);
                        }

                        logger.info("========== WebSocket CONNECT successful ==========");
                        return message;
                    } else {
                        logger.warn("Token expired for user: {}", username);
                    }
                } catch (Exception e) {
                    logger.error("WebSocket authentication failed: {}", e.getMessage(), e);
                    // 不抛出异常，允许连接建立但标记为未认证
                }
            }

            logger.warn("WebSocket connection attempt without valid token");
            // 可以选择断开连接或允许连接但不授权
            // 这里我们允许连接，但用户将无法订阅需要认证的主题
        }

        // 记录 SUBSCRIBE 命令
        if (StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {
            String destination = accessor.getDestination();
            logger.info("WebSocket SUBSCRIBE - destination: {}, user: {}", destination, accessor.getUser());
        }

        // 记录 MESSAGE 命令（发送给客户端的消息）
        if (StompCommand.MESSAGE.equals(accessor.getCommand())) {
            Object payload = message.getPayload();
            String destination = accessor.getDestination();
            logger.info("WebSocket MESSAGE - destination: {}, payload: {}, user: {}",
                destination,
                payload != null ? payload.toString() : "null",
                accessor.getUser());
        }

        // 记录 SEND 命令
        if (StompCommand.SEND.equals(accessor.getCommand())) {
            String destination = accessor.getDestination();
            Object payload = message.getPayload();
            logger.info("WebSocket SEND - destination: {}, payload: {}", destination, payload != null ? payload.toString() : "null");
        }

        return message;
    }

    /**
     * 从 STOMP 头中提取 token
     * 支持多种格式:
     * 1. Authorization: Bearer <token>
     * 2. token: <token>
     * 3. query parameter: ?token=<token>
     */
    private String extractToken(StompHeaderAccessor accessor) {
        // 首先尝试从 Authorization 头获取
        String authHeader = accessor.getFirstNativeHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7);
        }

        // 尝试从 token 头获取
        String tokenHeader = accessor.getFirstNativeHeader("token");
        if (tokenHeader != null && !tokenHeader.isEmpty()) {
            return tokenHeader;
        }

        // 尝试从 query 参数获取
        String nativeHost = accessor.getFirstNativeHeader("host");
        if (nativeHost != null && nativeHost.contains("?token=")) {
            String[] parts = nativeHost.split("\\?token=");
            if (parts.length > 1) {
                return parts[1].split("&")[0]; // 获取 token 参数值
            }
        }

        return null;
    }
}
