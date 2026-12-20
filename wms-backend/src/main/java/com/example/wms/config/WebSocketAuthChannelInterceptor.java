package com.example.wms.config;

import com.example.wms.security.JwtUtils;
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
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Set;

/**
 * WebSocket 认证拦截器。CONNECT 失败直接拒绝，不放行未认证帧。
 */
@Component
public class WebSocketAuthChannelInterceptor implements ChannelInterceptor {

    private static final Logger logger = LoggerFactory.getLogger(WebSocketAuthChannelInterceptor.class);

    private static final Set<String> DASHBOARD_TOPICS = Set.of(
            "/topic/dashboard/overview");

    private final JwtUtils jwtUtils;
    private final UserDetailsService userDetailsService;

    public WebSocketAuthChannelInterceptor(JwtUtils jwtUtils, UserDetailsService userDetailsService) {
        this.jwtUtils = jwtUtils;
        this.userDetailsService = userDetailsService;
    }

    @Override
    @NonNull
    public Message<?> preSend(@NonNull Message<?> message, @NonNull MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null) {
            throw new IllegalArgumentException("缺少 STOMP 头");
        }
        StompCommand command = accessor.getCommand();
        if (command == null) {
            return message;
        }
        if (StompCommand.CONNECT.equals(command) || StompCommand.STOMP.equals(command)) {
            authenticateConnect(accessor);
            return message;
        }
        if (StompCommand.SUBSCRIBE.equals(command)) {
            authorizeSubscribe(accessor);
            return message;
        }
        if (StompCommand.SEND.equals(command)) {
            throw new IllegalArgumentException("不允许发送消息");
        }
        return message;
    }

    private void authenticateConnect(StompHeaderAccessor accessor) {
        String token = extractToken(accessor);
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("WebSocket 缺少令牌");
        }
        boolean valid;
        try {
            valid = jwtUtils.validateToken(token);
        } catch (RuntimeException ex) {
            throw new IllegalArgumentException("WebSocket 令牌无效");
        }
        if (!valid) {
            throw new IllegalArgumentException("WebSocket 令牌无效");
        }
        String username;
        Long userId;
        try {
            username = jwtUtils.getUsernameFromToken(token);
            userId = jwtUtils.getUserIdFromToken(token);
        } catch (RuntimeException ex) {
            throw new IllegalArgumentException("WebSocket 令牌无效");
        }
        if (userId == null || username == null || username.isBlank()) {
            throw new IllegalArgumentException("WebSocket 用户无效");
        }
        UserDetails userDetails;
        try {
            userDetails = userDetailsService.loadUserByUsername(username);
        } catch (UsernameNotFoundException ex) {
            throw new IllegalArgumentException("用户不存在或未启用");
        }
        if (userDetails == null || !userDetails.isEnabled()) {
            throw new IllegalArgumentException("用户未启用");
        }
        String userIdStr = userId.toString();
        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(userIdStr, null, userDetails.getAuthorities());
        authentication.setDetails(userId);
        accessor.setUser(authentication);
        Map<String, Object> sessionAttributes = accessor.getSessionAttributes();
        if (sessionAttributes != null) {
            sessionAttributes.put("userId", userId);
            sessionAttributes.put("username", username);
        }
        logger.info("WebSocket 已认证 userId={}", userId);
    }

    private void authorizeSubscribe(StompHeaderAccessor accessor) {
        if (!(accessor.getUser() instanceof Authentication authentication)
                || !authentication.isAuthenticated()
                || authentication.getName() == null
                || authentication.getName().isBlank()) {
            throw new IllegalArgumentException("订阅未认证");
        }
        String userId = authentication.getName();
        String destination = accessor.getDestination();
        if (!isAllowedDestination(destination, userId)) {
            throw new IllegalArgumentException("不允许订阅该目的地");
        }
    }

    private boolean isAllowedDestination(String destination, String userId) {
        if (destination == null || destination.isBlank()) {
            return false;
        }
        if (DASHBOARD_TOPICS.contains(destination)) {
            return true;
        }
        if ("/user/queue/notifications".equals(destination) || "/user/queue/unread-count".equals(destination)) {
            return true;
        }
        return destination.equals("/user/" + userId + "/queue/notifications")
                || destination.equals("/user/" + userId + "/queue/unread-count");
    }

    private String extractToken(StompHeaderAccessor accessor) {
        String authHeader = accessor.getFirstNativeHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7).trim();
        }
        String tokenHeader = accessor.getFirstNativeHeader("token");
        if (tokenHeader != null && !tokenHeader.isBlank()) {
            return tokenHeader.trim();
        }
        return null;
    }
}
