package com.example.wms.config;

import com.example.wms.security.JwtUtils;
import com.example.wms.security.LoginUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessageType;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.user.DefaultUserDestinationResolver;
import org.springframework.messaging.simp.user.UserDestinationMessageHandler;
import org.springframework.messaging.support.ExecutorSubscribableChannel;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.socket.messaging.DefaultSimpUserRegistry;
import org.springframework.web.socket.messaging.SessionConnectedEvent;
import org.springframework.web.socket.messaging.SessionSubscribeEvent;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetailsService;

import java.lang.reflect.Field;
import java.security.Principal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class WebSocketAuthInterceptorTest {

    private JwtUtils jwtUtils;
    private UserDetailsService userDetailsService;
    private WebSocketAuthChannelInterceptor interceptor;
    private MessageChannel channel;

    @BeforeEach
    void setUp() throws Exception {
        jwtUtils = new JwtUtils();
        set(jwtUtils, "secret", "0123456789abcdef0123456789abcdef");
        set(jwtUtils, "expiration", 3_600_000L);
        userDetailsService = mock(UserDetailsService.class);
        LoginUser user = new LoginUser();
        user.setUsername("alice");
        user.setStatus(1);
        user.setAuthorities(List.of(
                new SimpleGrantedAuthority("ROLE_USER"),
                new SimpleGrantedAuthority("ROLE_OPERATOR")));
        when(userDetailsService.loadUserByUsername("alice")).thenReturn(user);
        interceptor = new WebSocketAuthChannelInterceptor(jwtUtils, userDetailsService);
        channel = mock(MessageChannel.class);
    }

    @Test
    void connectRejectsMissingExpiredAndForgedTokens() throws Exception {
        assertThrows(IllegalArgumentException.class, () -> interceptor.preSend(connect(null), channel));

        JwtUtils expired = new JwtUtils();
        set(expired, "secret", "0123456789abcdef0123456789abcdef");
        set(expired, "expiration", -10_000L);
        String expiredToken = expired.generateToken("alice", Map.of("userId", 7L));
        assertThrows(IllegalArgumentException.class, () -> interceptor.preSend(connect(expiredToken), channel));

        JwtUtils otherKey = new JwtUtils();
        set(otherKey, "secret", "abcdef0123456789abcdef0123456789");
        set(otherKey, "expiration", 3_600_000L);
        String forged = otherKey.generateToken("alice", Map.of("userId", 7L));
        assertThrows(IllegalArgumentException.class, () -> interceptor.preSend(connect(forged), channel));
    }

    @Test
    void subscribeAndSendFollowDestinationRules() throws Exception {
        String token = jwtUtils.generateToken("alice", Map.of("userId", 7));
        Message<?> connected = interceptor.preSend(connect(token), channel);
        StompHeaderAccessor connectedAccessor = StompHeaderAccessor.wrap(connected);
        assert connectedAccessor.getUser() != null;

        UsernamePasswordAuthenticationToken self = new UsernamePasswordAuthenticationToken(
                "7", null, List.of(new SimpleGrantedAuthority("ROLE_USER")));
        assertThrows(IllegalArgumentException.class,
                () -> interceptor.preSend(frame(StompCommand.SUBSCRIBE, "/user/999/queue/notifications", self), channel));

        Message<?> own = frame(StompCommand.SUBSCRIBE, "/user/7/queue/notifications", self);
        assertSame(own, interceptor.preSend(own, channel));
        Message<?> unread = frame(StompCommand.SUBSCRIBE, "/user/7/queue/unread-count", self);
        assertSame(unread, interceptor.preSend(unread, channel));

        assertThrows(IllegalArgumentException.class,
                () -> interceptor.preSend(frame(StompCommand.SUBSCRIBE, "/topic/secret", self), channel));
        for (String topic : List.of(
                "/topic/dashboard/overview")) {
            Message<?> message = frame(StompCommand.SUBSCRIBE, topic, self);
            assertSame(message, interceptor.preSend(message, channel));
        }

        assertThrows(IllegalArgumentException.class,
                () -> interceptor.preSend(frame(StompCommand.SEND, "/topic/dashboard/overview", self), channel));
    }

    @Test
    void stompCommandAuthenticatesAndSubscribesStandardQueue() throws Exception {
        assertThrows(IllegalArgumentException.class, () -> interceptor.preSend(connect(StompCommand.STOMP, null), channel));

        JwtUtils expired = new JwtUtils();
        set(expired, "secret", "0123456789abcdef0123456789abcdef");
        set(expired, "expiration", -10_000L);
        assertThrows(IllegalArgumentException.class, () -> interceptor.preSend(
                connect(StompCommand.STOMP, expired.generateToken("alice", Map.of("userId", 7L))), channel));

        JwtUtils otherKey = new JwtUtils();
        set(otherKey, "secret", "abcdef0123456789abcdef0123456789");
        set(otherKey, "expiration", 3_600_000L);
        assertThrows(IllegalArgumentException.class, () -> interceptor.preSend(
                connect(StompCommand.STOMP, otherKey.generateToken("alice", Map.of("userId", 7L))), channel));

        String token = jwtUtils.generateToken("alice", Map.of("userId", 7L));
        Message<?> connected = interceptor.preSend(connect(StompCommand.STOMP, token), channel);
        Principal user = StompHeaderAccessor.wrap(connected).getUser();
        assert user != null;
        Message<?> subscribed = frame(StompCommand.SUBSCRIBE, "/user/queue/notifications",
                (UsernamePasswordAuthenticationToken) user);
        assertSame(subscribed, interceptor.preSend(subscribed, channel));
        Message<?> unread = frame(StompCommand.SUBSCRIBE, "/user/queue/unread-count",
                (UsernamePasswordAuthenticationToken) user);
        assertSame(unread, interceptor.preSend(unread, channel));
    }

    @Test
    void userDestinationReachesOnlyTheSubscribedSession() throws Exception {
        DefaultSimpUserRegistry registry = new DefaultSimpUserRegistry();
        DefaultUserDestinationResolver resolver = new DefaultUserDestinationResolver(registry);
        resolver.setUserDestinationPrefix("/user/");
        ExecutorSubscribableChannel clientInbound = new ExecutorSubscribableChannel();
        ExecutorSubscribableChannel broker = new ExecutorSubscribableChannel();
        clientInbound.addInterceptor(interceptor);
        UserDestinationMessageHandler handler = new UserDestinationMessageHandler(clientInbound, broker, resolver);
        handler.start();
        List<String> delivered = new ArrayList<>();
        broker.subscribe(message -> {
            String destination = SimpMessageHeaderAccessor.getDestination(message.getHeaders());
            SimpMessageType type = SimpMessageHeaderAccessor.getMessageType(message.getHeaders());
            if (type == SimpMessageType.MESSAGE
                    && destination != null
                    && destination.startsWith("/queue/notifications-user")) {
                delivered.add(destination);
            }
        });

        String token7 = jwtUtils.generateToken("alice", Map.of("userId", 7L));
        String token8 = jwtUtils.generateToken("alice", Map.of("userId", 8L));
        registerSession(registry, clientInbound, "s7", token7, "7");
        registerSession(registry, clientInbound, "s8", token8, "8");

        new SimpMessagingTemplate(broker).convertAndSendToUser("7", "/queue/notifications", "hello");

        assertEquals(List.of("/queue/notifications-users7"), delivered);
        assertTrue(delivered.stream().noneMatch(destination -> destination.endsWith("s8")));
        handler.stop();
    }

    @Test
    void heartbeatReturnsOriginalMessageAndNullAccessorIsRejected() {
        StompHeaderAccessor heartbeat = StompHeaderAccessor.createForHeartbeat();
        Message<byte[]> message = MessageBuilder.createMessage(new byte[0], heartbeat.getMessageHeaders());
        assertSame(message, interceptor.preSend(message, channel));

        Message<String> plain = MessageBuilder.withPayload("x").build();
        assertThrows(IllegalArgumentException.class, () -> interceptor.preSend(plain, channel));
    }

    private Message<?> connect(String token) {
        return connect(StompCommand.CONNECT, token);
    }

    private Message<?> connect(StompCommand command, String token) {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(command);
        accessor.setLeaveMutable(true);
        if (token != null) {
            accessor.setNativeHeader("Authorization", "Bearer " + token);
        }
        return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
    }

    private void registerSession(DefaultSimpUserRegistry registry, ExecutorSubscribableChannel inbound,
                                 String sessionId, String token, String userId) {
        StompHeaderAccessor connectAccessor = StompHeaderAccessor.create(StompCommand.CONNECT);
        connectAccessor.setLeaveMutable(true);
        connectAccessor.setSessionId(sessionId);
        connectAccessor.setNativeHeader("Authorization", "Bearer " + token);
        Message<?> connected = interceptor.preSend(
                MessageBuilder.createMessage(new byte[0], connectAccessor.getMessageHeaders()), channel);
        Principal principal = StompHeaderAccessor.wrap(connected).getUser();
        registry.onApplicationEvent(new SessionConnectedEvent(this, bytes(connected), principal));

        StompHeaderAccessor subscribeAccessor = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
        subscribeAccessor.setLeaveMutable(true);
        subscribeAccessor.setSessionId(sessionId);
        subscribeAccessor.setSubscriptionId("sub-" + sessionId);
        subscribeAccessor.setDestination("/user/queue/notifications");
        subscribeAccessor.setUser(principal);
        Message<?> subscribe = MessageBuilder.createMessage(new byte[0], subscribeAccessor.getMessageHeaders());
        interceptor.preSend(subscribe, channel);
        inbound.send(subscribe);
        registry.onApplicationEvent(new SessionSubscribeEvent(this, bytes(subscribe), principal));
        if (!userId.equals(principal.getName())) {
            throw new IllegalStateException("principal");
        }
    }

    private Message<?> frame(StompCommand command, String destination, UsernamePasswordAuthenticationToken user) {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(command);
        accessor.setLeaveMutable(true);
        accessor.setDestination(destination);
        accessor.setUser(user);
        return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
    }

    @SuppressWarnings("unchecked")
    private static Message<byte[]> bytes(Message<?> message) {
        return (Message<byte[]>) message;
    }

    private static void set(Object target, String name, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }
}
