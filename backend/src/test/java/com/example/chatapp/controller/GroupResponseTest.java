package com.example.chatapp.controller;

import com.example.chatapp.config.RedisConfig;
import com.example.chatapp.model.Group;
import com.example.chatapp.model.GroupInvitation;
import com.example.chatapp.model.GroupMessage;
import com.example.chatapp.model.User;
import com.example.chatapp.service.GroupMessageService;
import com.example.chatapp.service.GroupService;
import com.example.chatapp.service.UserService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class GroupResponseTest {
    private final ObjectMapper json = new RedisConfig().objectMapper();
    private final GroupMessageService messages = mock(GroupMessageService.class);
    private final UserService users = mock(UserService.class);
    private final GroupService groups = mock(GroupService.class);
    private final User owner = user(1L, "owner");
    private final User member = user(2L, "member");
    private final Group group = new Group("Group", null, null, owner);
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        group.setId(7L);
        group.addMember(member);
        owner.setProfileImageUrl("https://example.test/owner.png");
        when(groups.getGroupById(7L)).thenReturn(group);
        mvc = standaloneSetup(new GroupController(groups, users),
                new GroupMessageController(messages, groups, users, null))
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .setMessageConverters(new MappingJackson2HttpMessageConverter(json)).build();
        actAs(member);
    }

    @AfterEach
    void clearPrincipal() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void membersExposeOnlyTheThreeDisplayFields() throws Exception {
        var rows = response("/7/members", 200);
        assertThat(rows.isArray()).isTrue();
        assertThat(rows.size()).isEqualTo(2);
        for (JsonNode row : rows) {
            assertThat(row.fieldNames()).toIterable().containsExactlyInAnyOrder("id", "username", "profileImageUrl");
        }
        var expected = json.readTree("""
                [{"id":1,"username":"owner","profileImageUrl":"https://example.test/owner.png"},
                 {"id":2,"username":"member","profileImageUrl":null}]
                """);
        assertThat((Iterable<JsonNode>) rows).containsExactlyInAnyOrderElementsOf(expected);
    }

    @Test
    void adminsExposeOnlyTheirIds() throws Exception {
        assertThat(response("/7/admins", 200)).isEqualTo(json.readTree("[{\"id\":1}]"));
    }

    @Test
    void outsidersCannotReadEitherList() throws Exception {
        actAs(user(3L, "outside"));
        response("/7/members", 403);
        response("/7/admins", 403);
    }

    @Test
    void listErrorsDoNotEchoSensitiveValues() throws Exception {
        when(groups.getGroupById(7L)).thenThrow(new IllegalStateException(owner.getPassword()));
        response("/7/members", 400);
        response("/7/admins", 400);
    }

    @Test
    void nestedUsersInGroupMessagesAndInvitationsNeverExposePasswords() throws Exception {
        when(messages.getGroupMessages(7L, member.getId())).thenReturn(List.of(new GroupMessage(owner, group, "hello")));
        when(groups.getPendingInvitationsForUser(member.getId())).thenReturn(List.of(new GroupInvitation(group, member, owner)));
        var message = response("/7/messages", 200).get(0);
        var invitation = response("/invitations", 200).get(0);
        var groupSummary = json.readTree("{\"id\":7,\"name\":\"Group\"}");
        assertThat(message.get("group")).isEqualTo(groupSummary);
        assertThat(message.get("sender")).isEqualTo(json.readTree("""
                {"id":1,"username":"owner","profileImageUrl":"https://example.test/owner.png"}
                """));
        assertThat(invitation.get("group")).isEqualTo(groupSummary);
        assertThat(invitation.get("invitedUser")).isEqualTo(json.readTree("{\"id\":2}"));
        assertThat(invitation.get("inviter")).isEqualTo(json.readTree("{\"id\":1,\"username\":\"owner\"}"));
    }

    private JsonNode response(String path, int expectedStatus) throws Exception {
        byte[] bytes = mvc.perform(get("/api/groups" + path)).andExpect(status().is(expectedStatus))
                .andReturn().getResponse().getContentAsByteArray();
        JsonNode body = json.readTree(bytes);
        assertThat(body.findValues("password")).isEmpty();
        assertThat(body.toString()).doesNotContain(owner.getPassword(), member.getPassword());
        return body;
    }

    private void actAs(User user) {
        var principal = org.springframework.security.core.userdetails.User.withUsername(user.getUsername())
                .password("").roles("USER").build();
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken(principal, null, "ROLE_USER"));
        when(users.findByUsername(user.getUsername())).thenReturn(user);
    }

    private static User user(long id, String name) {
        User user = new User();
        user.setId(id);
        user.setUsername(name);
        user.setEmail(name + "@example.test");
        user.setPassword(new BCryptPasswordEncoder(4).encode("fixture-" + name));
        return user;
    }
}
