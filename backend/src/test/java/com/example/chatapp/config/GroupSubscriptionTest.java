package com.example.chatapp.config;

import com.example.chatapp.model.Group;
import com.example.chatapp.model.User;
import com.example.chatapp.repository.GroupRepository;
import com.example.chatapp.repository.UserRepository;
import com.example.chatapp.service.JwtService;
import com.example.chatapp.service.UserDetailsServiceImpl;
import java.security.Principal;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessageType;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.broker.SimpleBrokerMessageHandler;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ExecutorSubscribableChannel;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.security.access.AccessDeniedException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest(showSql = false, properties = {
        "spring.datasource.url=jdbc:h2:mem:group_subscription;MODE=PostgreSQL;NON_KEYWORDS=GROUPS",
        "spring.datasource.driver-class-name=org.h2.Driver", "spring.datasource.username=sa",
        "spring.datasource.password=", "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "jwt.secret=test-fixture-only-never-use-for-signing-in-production", "jwt.expiration=60000"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({JwtService.class, UserDetailsServiceImpl.class})
class GroupSubscriptionTest {
    @Autowired GroupRepository groups;
    @Autowired UserRepository users;
    @Autowired JwtService jwt;
    @Autowired UserDetailsServiceImpl userDetails;

    // With no executor, all frames (including deliveries) are handled before send returns.
    private final ExecutorSubscribableChannel inbound = new ExecutorSubscribableChannel();
    private final ExecutorSubscribableChannel outbound = new ExecutorSubscribableChannel();
    private final ExecutorSubscribableChannel publications = new ExecutorSubscribableChannel();

    private final List<String> recipients = new ArrayList<>();
    private final SimpleBrokerMessageHandler broker = new SimpleBrokerMessageHandler(inbound, outbound, publications, List.of("/topic"));
    private final SimpMessagingTemplate publisher = new SimpMessagingTemplate(publications);

    @BeforeEach
    void startBroker() {
        class Registration extends ChannelRegistration {
            void install(ExecutorSubscribableChannel channel) { channel.setInterceptors(getInterceptors()); }
        }
        var config = new WebSocketConfig(jwt, userDetails, new WebSocketRateLimiter(), groups);
        var incoming = new Registration();
        var outgoing = new Registration();
        config.configureClientInboundChannel(incoming);
        config.configureClientOutboundChannel(outgoing);
        incoming.install(inbound);
        outgoing.install(outbound);
        outbound.subscribe(message -> {
            if (SimpMessageType.MESSAGE == SimpMessageHeaderAccessor.getMessageType(message.getHeaders())) {
                assertThat(message.getPayload()).isEqualTo("group update");
                recipients.add(SimpMessageHeaderAccessor.getSessionId(message.getHeaders()));
            }
        });
        broker.start();
    }

    @AfterEach
    void stopBroker() {
        broker.stop();
    }

    @Test
    void groupMessageIsDeliveredOnlyToSubscribedGroupMembers() {
        var admin = user("group-admin");
        var member = user("member");
        var outside = user("outside");
        var group = new Group("Local group", null, null, admin);
        group.addMember(member);
        groups.saveAndFlush(group);
        groups.saveAndFlush(new Group("Other group", null, null, outside));
        String destination = "/topic/group/" + group.getId();
        subscribe(connect(member), destination);
        subscribe(connect(admin), destination);
        Principal otherGroupAdmin = connect(outside);
        assertThatThrownBy(() -> subscribe(otherGroupAdmin, destination))
                .isInstanceOf(MessageDeliveryException.class).hasCauseInstanceOf(AccessDeniedException.class);

        publisher.convertAndSend(destination, "group update");
        assertThat(recipients).containsExactlyInAnyOrder(member.getUsername(), admin.getUsername());

        group.removeMember(member);
        groups.saveAndFlush(group);
        recipients.clear();
        publisher.convertAndSend(destination, "group update");
        assertThat(recipients).containsExactly(admin.getUsername());
    }

    @Test
    void groupSubscriptionsRequireAnIdentityAndASpecificTopic() {
        var admin = user("group-admin");
        var group = groups.saveAndFlush(new Group("Local group", null, null, admin));
        assertThatThrownBy(() -> subscribe(null, "/topic/group/" + group.getId()))
                .hasCauseInstanceOf(AccessDeniedException.class);
        var principal = connect(admin);
        assertThatThrownBy(() -> subscribe(principal, "/topic/group/*"))
                .hasCauseInstanceOf(AccessDeniedException.class);
        subscribe(principal, "/topic/status");
        publisher.convertAndSend("/topic/status", "group update");
        assertThat(recipients).containsExactly(admin.getUsername());
    }

    @Test
    void clientsCanSendOnlyToApplicationDestinations() {
        var user = user("member");
        var group = groups.saveAndFlush(new Group("Local group", null, null, user));
        String destination = "/topic/group/" + group.getId();
        var principal = connect(user);
        subscribe(principal, destination);
        assertThatThrownBy(() -> send(principal, destination))
                .hasCauseInstanceOf(AccessDeniedException.class);
        assertThat(recipients).isEmpty();
        assertThat(send(principal, "/app/group.message." + group.getId())).isTrue();
    }

    private boolean send(Principal principal, String destination) {
        var headers = StompHeaderAccessor.create(StompCommand.SEND);
        headers.setUser(principal);
        headers.setSessionId(principal.getName());
        headers.setDestination(destination);
        return inbound.send(MessageBuilder.createMessage("group update", headers.getMessageHeaders()));
    }

    private Principal connect(User user) {
        var headers = StompHeaderAccessor.create(StompCommand.CONNECT);
        headers.setNativeHeader("Authorization", "Bearer " + jwt.generateToken(user.getUsername()));
        headers.setSessionId(user.getUsername());
        headers.setLeaveMutable(true);
        inbound.send(MessageBuilder.createMessage(new byte[0], headers.getMessageHeaders()));
        return headers.getUser();
    }

    private void subscribe(Principal principal, String destination) {
        var headers = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
        headers.setUser(principal);
        headers.setSessionId(principal == null ? "anonymous-session" : principal.getName());
        headers.setSubscriptionId("sub-1");
        headers.setDestination(destination);
        inbound.send(MessageBuilder.createMessage(new byte[0], headers.getMessageHeaders()));
    }

    private User user(String username) {
        var user = new User();
        user.setUsername(username);
        user.setEmail(username + "@example.test");
        user.setPassword("fixture-password");
        user.setIsim("Fixture");
        user.setSoyad("User");
        return users.save(user);
    }
}
