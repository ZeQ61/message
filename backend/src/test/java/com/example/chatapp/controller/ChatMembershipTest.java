package com.example.chatapp.controller;

import com.example.chatapp.model.Chat;
import com.example.chatapp.model.User;
import com.example.chatapp.service.ChatService;
import com.example.chatapp.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

@ExtendWith(MockitoExtension.class)
class ChatMembershipTest {
    @Mock private ChatService chatService;
    @Mock private UserService userService;
    @InjectMocks private ChatController controller;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = standaloneSetup(controller).build();
    }

    @Test
    void privateChatsHaveNoMembershipRepairRoute() {
        var mappings = mvc.getDispatcherServlet().getWebApplicationContext()
                .getBean(RequestMappingHandlerMapping.class).getHandlerMethods();
        var routes = mappings.keySet().stream().flatMap(mapping -> mapping.getPatternValues().stream()).toList();

        assertThat(routes).contains("/api/chats/private/{userId}")
                .doesNotContain("/api/chats/{chatId}/force-add/{userId}");
    }

    @Test
    void participantCanReadHistory() throws Exception {
        var member = user(1L);
        var chat = new Chat();
        chat.getParticipants().add(member);
        chat.getParticipants().add(user(2L));
        var auth = new TestingAuthenticationToken("member", null);
        when(userService.getCurrentUser(auth)).thenReturn(member);
        when(chatService.getChatById(7L)).thenReturn(chat);

        mvc.perform(get("/api/chats/7/messages").principal(auth)).andExpect(status().isOk());
        verify(chatService).getChatMessages(chat);
    }

    @Test
    void nonMemberDoesNotReachMessageHistory() throws Exception {
        var chat = new Chat();
        chat.getParticipants().add(user(1L));
        chat.getParticipants().add(user(2L));
        var auth = new TestingAuthenticationToken("outside", null);
        when(userService.getCurrentUser(auth)).thenReturn(user(3L));
        when(chatService.getChatById(7L)).thenReturn(chat);

        mvc.perform(get("/api/chats/7/messages").principal(auth)).andExpect(status().isForbidden());
        verify(chatService, never()).getChatMessages(chat);
    }

    private static User user(long id) {
        var user = new User();
        user.setId(id);
        return user;
    }
}
