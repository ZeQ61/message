package com.example.chatapp.websocket;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import com.example.chatapp.controller.GroupMessageController;
import com.example.chatapp.controller.UserController;
import com.example.chatapp.dto.StatusUpdateRequest;
import com.example.chatapp.messaging.RedisMessageSubscriber;
import com.example.chatapp.model.Chat;
import com.example.chatapp.model.Group;
import com.example.chatapp.model.GroupMessage;
import com.example.chatapp.model.MessageType;
import com.example.chatapp.model.User;
import com.example.chatapp.model.UserPrincipal;
import com.example.chatapp.service.ChatService;
import com.example.chatapp.service.FriendshipService;
import com.example.chatapp.service.GroupMessageService;
import com.example.chatapp.service.GroupService;
import com.example.chatapp.service.JwtService;
import com.example.chatapp.service.UserService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.slf4j.LoggerFactory;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(OutputCaptureExtension.class)
class LoggingPrivacyTest {
    private final String marker = "private-" + UUID.randomUUID();

    @Test
    void privateSendAndEchoDeliverTextWithoutLoggingIt(CapturedOutput output) throws Exception {
        var sender = user(1L, "sender");
        var recipient = user(2L, "recipient");
        var chat = new Chat();
        chat.getParticipants().add(sender);
        chat.getParticipants().add(recipient);
        var users = mock(UserService.class);
        var chats = mock(ChatService.class);
        var friends = mock(FriendshipService.class);
        var dispatcher = mock(WebSocketMessageDispatcher.class);
        var controller = new ChatWebSocketController();
        ReflectionTestUtils.setField(controller, "userService", users);
        ReflectionTestUtils.setField(controller, "chatService", chats);
        ReflectionTestUtils.setField(controller, "friendshipService", friends);
        ReflectionTestUtils.setField(controller, "messageDispatcher", dispatcher);
        when(users.findByUsername("sender")).thenReturn(sender);
        when(chats.getChatWithParticipants(4L)).thenReturn(chat);
        when(friends.areFriends(1L, 2L)).thenReturn(true);
        when(chats.sendMessage(sender, chat, marker)).thenReturn(new com.example.chatapp.model.ChatMessage());

        var message = new ChatWebSocketController.ChatMessage();
        message.setChatId(4L);
        message.setContent(marker);
        controller.sendMessage(message, sender::getUsername);
        verify(dispatcher).sendChatMessage("recipient", message);
        assertEquals(marker, message.getContent());

        var socket = mock(WebSocketSession.class);
        new ChatWebSocketHandler().handleTextMessage(socket, new TextMessage(marker));
        verify(socket).sendMessage(new TextMessage("Mesajınız alındı: " + marker));
        assertFalse(output.getAll().contains(marker));
    }

    @Test
    void groupSendKeepsContentOutOfDebugAndErrorOutput(CapturedOutput output) {
        var sender = user(1L, "sender");
        var group = new Group();
        group.getMembers().add(sender);
        var headers = mock(SimpMessageHeaderAccessor.class);
        when(headers.getUser()).thenReturn(new UserPrincipal("sender", null));
        var users = mock(UserService.class);
        var groups = mock(GroupService.class);
        var messages = mock(GroupMessageService.class);
        var dispatcher = mock(WebSocketMessageDispatcher.class);
        when(users.findByUsername("sender")).thenReturn(sender);
        when(groups.getGroupByIdWithMembers(5L)).thenReturn(group);
        var saved = new GroupMessage(sender, group, marker);
        when(messages.saveGroupMessage(5L, 1L, marker, MessageType.MESSAGE))
                .thenReturn(saved).thenThrow(new IllegalStateException(marker));
        var controller = new GroupMessageController(messages, groups, users, dispatcher);
        Logger logger = (Logger) LoggerFactory.getLogger(GroupMessageController.class);
        Level previous = logger.getLevel();
        try {
            logger.setLevel(Level.DEBUG);
            var payload = Map.<String, Object>of("content", marker, "type", marker);
            controller.sendGroupMessage(5L, payload, headers);
            controller.sendGroupMessage(5L, payload, headers);
            verify(dispatcher).sendGroupMessage(5L, saved);
            assertFalse(output.getAll().contains(marker));
        } finally {
            logger.setLevel(previous);
        }
    }

    @Test
    void rejectedStatusRequestDoesNotPrintBearerPrefixOrExceptionText(CapturedOutput output) throws Exception {
        String token = UUID.randomUUID().toString();
        var jwt = mock(JwtService.class);
        when(jwt.extractUsername(token)).thenThrow(new IllegalArgumentException("Token " + marker));
        var users = new UserService();
        ReflectionTestUtils.setField(users, "jwtService", jwt);
        var controller = new UserController();
        ReflectionTestUtils.setField(controller, "userService", users);
        var response = controller.updateStatus("Bearer " + token, new StatusUpdateRequest(true));
        assertEquals(401, response.getStatusCode().value());
        assertFalse(output.getAll().contains(token.substring(0, 8)));
        assertFalse(output.getAll().contains(marker));
    }

    @Test
    void unreadableRedisMessageDoesNotPrintItsContents(CapturedOutput output) {
        var subscriber = new RedisMessageSubscriber(null, new ObjectMapper(), "test");
        subscriber.receiveGroupMessage("invalid" + marker.replace("-", ""));
        assertFalse(output.getAll().contains(marker.replace("-", "")));
    }

    private static User user(long id, String username) {
        var user = new User();
        user.setId(id);
        user.setUsername(username);
        return user;
    }
}
