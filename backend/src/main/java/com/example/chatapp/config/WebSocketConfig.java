package com.example.chatapp.config;

import com.example.chatapp.model.UserPrincipal;
import com.example.chatapp.repository.GroupRepository;
import com.example.chatapp.service.JwtService;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Configuration;
import org.springframework.lang.NonNull;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessageType;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    private static final Logger logger = LoggerFactory.getLogger(WebSocketConfig.class);
    private static final String GROUP_TOPIC = "/topic/group/";
    private static final AntPathMatcher TOPIC_MATCHER = new AntPathMatcher();

    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;
    private final WebSocketRateLimiter webSocketRateLimiter;
    private final GroupRepository groups;
    // Broker deliveries identify the recipient by session ID, not by the sender's principal.
    private final ConcurrentMap<String, String> groupSubscribers = new ConcurrentHashMap<>();

    public WebSocketConfig(JwtService jwtService, @Qualifier("userDetailsServiceImpl") UserDetailsService users,
                           WebSocketRateLimiter webSocketRateLimiter, GroupRepository groups) {
        this.jwtService = jwtService;
        this.userDetailsService = users;
        this.webSocketRateLimiter = webSocketRateLimiter;
        this.groups = groups;
    }

    @Override
    public void configureMessageBroker(@NonNull MessageBrokerRegistry config) {
        config.enableSimpleBroker("/topic", "/queue", "/user");
        config.setApplicationDestinationPrefixes("/app");
        config.setUserDestinationPrefix("/user");

        logger.info("WebSocket mesaj brokeri yapılandırıldı");
        logger.debug("- Broker ön ekleri: /topic, /queue, /user");
        logger.debug("- Uygulama hedef ön eki: /app");
        logger.debug("- Kullanıcı hedef ön eki: /user");
    }

    @Override
    public void registerStompEndpoints(@NonNull StompEndpointRegistry registry) {
        registry.addEndpoint("/ws")
                // ✅ setAllowedOrigins → setAllowedOriginPatterns
                // AbstractSockJsService kendi origin kontrolünü burada yapar
                // setAllowedOrigins credentials ile birlikte 403 verir
                .setAllowedOriginPatterns(
                        "https://zekicalikoglu.info",
                        "https://*.zekicalikoglu.info",
                        "http://localhost:3000",
                        "http://localhost:*"
                )
                .withSockJS()
                .setWebSocketEnabled(true)
                .setHeartbeatTime(25000)
                .setDisconnectDelay(5000)
                .setSessionCookieNeeded(false);

        logger.info("WebSocket endpoint kaydedildi: /ws (SockJS aktif, origin pattern ile)");
    }

    @Override
    public void configureClientInboundChannel(@NonNull ChannelRegistration registration) {
        registration.interceptors(new ChannelInterceptor() {
            @Override
            public Message<?> preSend(@NonNull Message<?> message, @NonNull MessageChannel channel) {
                StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);

                if (accessor == null) {
                    return message;
                }
                StompCommand command = accessor.getCommand();
                if (command == StompCommand.CONNECT || command == StompCommand.STOMP) {
                    String token = extractToken(accessor);
                    accessor.removeNativeHeader("Authorization");
                    if (token == null) {
                        throw new BadCredentialsException("WebSocket için kullanıcı oturumu gerekli");
                    }
                    String username = jwtService.extractUsername(token);
                    UserDetails user = userDetailsService.loadUserByUsername(username);
                    accessor.setUser(new UserPrincipal(username, user));
                } else if (command == StompCommand.SUBSCRIBE) {
                    authorizeSubscription(accessor);
                } else if (command == StompCommand.SEND) {
                    String destination = accessor.getDestination();
                    if (destination == null || !destination.startsWith("/app/")) {
                        throw new AccessDeniedException("Mesajlar uygulama adresine gönderilmeli");
                    }
                } else if (command == StompCommand.DISCONNECT && accessor.getSessionId() != null) {
                    groupSubscribers.remove(accessor.getSessionId());
                }

                return message;
            }

            private String extractToken(StompHeaderAccessor accessor) {
                try {
                    // 1. Authorization header'dan al
                    String authHeader = accessor.getFirstNativeHeader("Authorization");
                    if (authHeader != null && authHeader.startsWith("Bearer ")) {
                        logger.debug("Token Authorization header'dan alındı");
                        return authHeader.substring(7);
                    }

                    // 2. Session attribute'dan al (handshake sırasında set edildiyse)
                    if (accessor.getSessionAttributes() != null) {
                        Object tokenObj = accessor.getSessionAttributes().get("token");
                        if (tokenObj != null) {
                            logger.debug("Token session attribute'dan alındı");
                            return tokenObj.toString();
                        }
                    }

                    logger.debug("Token bulunamadı");
                    return null;
                } catch (Exception e) {
                    logger.error("Token çıkarılırken hata: {}", e.getClass().getSimpleName());
                    return null;
                }
            }
        });

        // Rate limiter interceptor
        registration.interceptors(webSocketRateLimiter);
    }

    private void authorizeSubscription(StompHeaderAccessor accessor) {
        String destination = accessor.getDestination();
        if (destination == null) {
            throw new AccessDeniedException("Abonelik hedefi gerekli");
        }
        // The simple broker matches topic subscription patterns against future publications.
        if (destination.startsWith("/topic") && TOPIC_MATCHER.isPattern(destination)) {
            throw new AccessDeniedException("Abonelik için tek bir konu seçilmeli");
        }
        if (!destination.startsWith(GROUP_TOPIC)) {
            return;
        }
        if (accessor.getSessionId() == null || !(accessor.getUser() instanceof UserPrincipal user)
                || !groups.existsByIdAndMembers_Username(groupId(destination), user.getName())) {
            throw new AccessDeniedException("Bu gruba abone olma izniniz yok");
        }
        groupSubscribers.put(accessor.getSessionId(), user.getName());
    }

    @Override
    public void configureClientOutboundChannel(@NonNull ChannelRegistration registration) {
        registration.interceptors(new ChannelInterceptor() {
            @Override
            public Message<?> preSend(@NonNull Message<?> message, @NonNull MessageChannel channel) {
                var headers = message.getHeaders();
                String destination = SimpMessageHeaderAccessor.getDestination(headers);
                if (SimpMessageHeaderAccessor.getMessageType(headers) == SimpMessageType.MESSAGE
                        && destination != null && destination.startsWith(GROUP_TOPIC)) {
                    String sessionId = SimpMessageHeaderAccessor.getSessionId(headers);
                    String username = sessionId == null ? null : groupSubscribers.get(sessionId);
                    if (username == null || !groups.existsByIdAndMembers_Username(groupId(destination), username)) {
                        return null;
                    }
                }
                return message;
            }
        });
    }

    private long groupId(String destination) {
        try {
            return Long.parseLong(destination.substring(GROUP_TOPIC.length()));
        } catch (NumberFormatException e) {
            throw new AccessDeniedException("Geçersiz grup adresi");
        }
    }
}
