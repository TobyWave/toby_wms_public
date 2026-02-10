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
            return message;
        }

        // 只在 CONNECT 命令时进行认证
        if (StompCommand.CONNECT.equals(accessor.getCommand())) {
            String token = extractToken(accessor);

            if (token != null && !token.isEmpty()) {
                try {
                    // 验证 token
                    String username = jwtUtil.getUsernameFromToken(token);
                    Long userId = jwtUtil.getUserIdFromToken(token);

                    if (!jwtUtil.isTokenExpired(token)) {
                        logger.info("WebSocket authenticated user: {}, userId: {}", username, userId);

                        // 设置认证信息到 Spring Security 上下文
                        UsernamePasswordAuthenticationToken authentication =
                            new UsernamePasswordAuthenticationToken(
                                username,
                                null,
                                Collections.singletonList(new SimpleGrantedAuthority("ROLE_USER"))
                            );
                        accessor.setUser(authentication);

                        // 将 userId 存储到 session 属性中，供后续使用
                        java.util.Map<String, Object> sessionAttributes = accessor.getSessionAttributes();
                        if (sessionAttributes != null) {
                            sessionAttributes.put("userId", userId);
                            sessionAttributes.put("username", username);
                        }

                        return message;
                    }
                } catch (Exception e) {
                    logger.error("WebSocket authentication failed: {}", e.getMessage());
                    // 不抛出异常，允许连接建立但标记为未认证
                }
            }

            logger.warn("WebSocket connection attempt without valid token");
            // 可以选择断开连接或允许连接但不授权
            // 这里我们允许连接，但用户将无法订阅需要认证的主题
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
