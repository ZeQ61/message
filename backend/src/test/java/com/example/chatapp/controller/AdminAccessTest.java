package com.example.chatapp.controller;

import com.example.chatapp.config.JwtAuthenticationFilter;
import com.example.chatapp.config.SecurityConfig;
import com.example.chatapp.config.WebSocketConfig;
import com.example.chatapp.config.WebSocketRateLimiter;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.ExecutorSubscribableChannel;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.security.authentication.BadCredentialsException;
import com.example.chatapp.dto.AdminRequest;
import com.example.chatapp.exception.GlobalExceptionHandler;
import com.example.chatapp.model.Admin;
import com.example.chatapp.model.User;
import com.example.chatapp.repository.AdminRepository;
import com.example.chatapp.repository.GroupRepository;
import com.example.chatapp.repository.UserRepository;
import com.example.chatapp.service.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.autoconfigure.session.SessionAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Profile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes = AdminAccessTest.TestApp.class, properties = {
        "spring.datasource.url=jdbc:h2:mem:admin_access;MODE=PostgreSQL;NON_KEYWORDS=GROUPS",
        "spring.datasource.driver-class-name=org.h2.Driver", "spring.datasource.username=sa",
        "spring.datasource.password=", "spring.jpa.hibernate.ddl-auto=update",
        "spring.sql.init.mode=always", "spring.sql.init.schema-locations=classpath:legacy-admin-schema.sql",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "jwt.secret=" + AdminAccessTest.TEST_SECRET, "jwt.expiration=60000"
})
@AutoConfigureMockMvc
@ActiveProfiles("admin-access-test")
class AdminAccessTest {
    static final String TEST_SECRET = "test-fixture-only-never-use-for-signing-in-production";

    @Configuration(proxyBeanMethods = false)
    @Profile("admin-access-test")
    @EnableAutoConfiguration(exclude = SessionAutoConfiguration.class)
    @EntityScan(basePackageClasses = Admin.class)
    @EnableJpaRepositories(basePackageClasses = AdminRepository.class)
    @Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtService.class,
            UserDetailsServiceImpl.class, AdminDetailsServiceImpl.class, AdminService.class,
            AdminPasswords.class, AdminController.class, UserController.class, UserService.class, GlobalExceptionHandler.class})
    static class TestApp {}

    @MockitoBean CloudinaryService cloudinary;
    @MockitoBean FriendshipService friendships;
    @MockitoBean SimpMessagingTemplate messaging;
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate db;
    @Autowired AdminRepository admins;
    @Autowired UserRepository users;
    @Autowired GroupRepository groups;
    @Autowired AdminPasswords migration;
    @Autowired PasswordEncoder bcrypt;
    @Autowired JwtService jwt;
    @Autowired UserDetailsServiceImpl userDetails;

    @BeforeEach
    void clearDatabase() {
        db.update("delete from admin where username <> 'startup-fixture'");
        users.deleteAll();
    }

    @Test
    void existingSchemaAndAccountAreUpgradedDuringBoot() throws Exception {
        Admin admin = admins.findByUsername("startup-fixture").orElseThrow();
        assertThat(admin.getPassword()).isNull();
        assertThat(bcrypt.matches("fixture-password", admin.getPasswordHash())).isTrue();
        signIn("startup-fixture", "fixture-password").andExpect(status().isOk());
    }

    @Test
    void startupMigrationPreservesCredentialsAndIsIdempotent() throws Exception {
        // The previous implementation stored every supplied string verbatim, even hash-shaped ones.
        String original = bcrypt.encode("not-the-original-password");
        legacyAdmin("old", original);
        migration.run(null);
        Admin migrated = admins.findByUsername("old").orElseThrow();
        assertThat(migrated.getPassword()).isNull();
        assertThat(bcrypt.matches(original, migrated.getPasswordHash())).isTrue();
        migration.run(null);
        assertThat(admins.findByUsername("old").orElseThrow().getPasswordHash()).isEqualTo(migrated.getPasswordHash());
        signIn("old", original).andExpect(status().isOk());
        signIn("old", "not-the-original-password").andExpect(status().isUnauthorized());
        signIn("old", migrated.getPasswordHash()).andExpect(status().isUnauthorized());
    }

    @Test
    void firstLoginUpgradesOnlyAfterSuccessfulPasswordCheck() throws Exception {
        legacyAdmin("old", "existing-password");
        signIn("old", "wrong").andExpect(status().isUnauthorized());
        assertThat(admins.findByUsername("old").orElseThrow().getPasswordHash()).isNull();
        String token = signIn("old", "existing-password").andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(jwt.verify(token).accountType()).isEqualTo(JwtService.AccountType.ADMIN);
        var migrated = admins.findByUsername("old").orElseThrow();
        assertThat(migrated.getPassword()).isNull();
        assertThat(bcrypt.matches("existing-password", migrated.getPasswordHash())).isTrue();
        signIn("old", "existing-password").andExpect(status().isOk());
    }

    @Test
    void longLegacyPasswordsKeepTheirEntireUtf8Value() throws Exception {
        String prefix = "ü".repeat(36);
        legacyAdmin("long", prefix + "A");
        migration.run(null);
        signIn("long", prefix + "A").andExpect(status().isOk());
        signIn("long", prefix + "B").andExpect(status().isUnauthorized());
        signIn("long", prefix).andExpect(status().isUnauthorized());
    }

    @Test
    void onlyAnExistingAdminCanRegisterAnotherAdmin() throws Exception {
        legacyAdmin("shared", "existing-password");
        createUser("shared");
        register(null).andExpect(status().isUnauthorized());
        register("malformed").andExpect(status().isUnauthorized());
        register(legacyToken("shared")).andExpect(status().isUnauthorized());
        register(jwt.generateToken("shared")).andExpect(status().isForbidden());
        register(jwt.generateAdminToken("deleted-admin")).andExpect(status().isUnauthorized());
        assertThat(admins.existsByUsername("new-admin")).isFalse();

        String token = signIn("shared", "existing-password").andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        register(token).andExpect(status().isOk());
        register(token).andExpect(status().isConflict());
        var created = admins.findByUsername("new-admin").orElseThrow();
        assertThat(created.getPassword()).isNull();
        assertThat(bcrypt.matches("new-password", created.getPasswordHash())).isTrue();
        signIn("new-admin", "new-password").andExpect(status().isOk());
        mvc.perform(get("/admin/users").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].password").doesNotExist());
        assertThatThrownBy(() -> jwt.extractUsername(token)).isInstanceOf(JwtException.class);
        mvc.perform(get("/ws/info").header("Authorization", "Bearer " + token)).andExpect(status().isForbidden());
        mvc.perform(get("/user/users/search").header("Authorization", "Bearer " + token)).andExpect(status().isForbidden());
        mvc.perform(post("/user/auth/refresh").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void legacyUserSessionIsPreservedOnlyInItsOwnAccountDomain() throws Exception {
        createUser("ordinary");
        String legacy = legacyToken("ordinary");
        assertThat(jwt.extractUsername(legacy)).isEqualTo("ordinary");
        register(legacy).andExpect(status().isForbidden());
    }

    @Test
    void websocketConnectRequiresItsOwnUserCredential() {
        class InboundChannel extends ChannelRegistration {
            ChannelInterceptor authentication() { return getInterceptors().get(0); }
        }
        var registration = new InboundChannel();
        new WebSocketConfig(jwt, userDetails, new WebSocketRateLimiter(), groups).configureClientInboundChannel(registration);
        var connect = StompHeaderAccessor.create(StompCommand.CONNECT);
        connect.setUser(() -> "shared");
        connect.setLeaveMutable(true);
        var message = MessageBuilder.createMessage(new byte[0], connect.getMessageHeaders());
        var channel = new ExecutorSubscribableChannel();
        var interceptor = registration.authentication();
        assertThatThrownBy(() -> interceptor.preSend(message, channel)).isInstanceOf(BadCredentialsException.class);
        createUser("shared");
        connect.setNativeHeader("Authorization", "Bearer " + jwt.generateAdminToken("shared"));
        assertThatThrownBy(() -> interceptor.preSend(message, channel)).isInstanceOf(JwtException.class);
        connect.setNativeHeader("Authorization", "Bearer " + jwt.generateToken("shared"));
        assertThat(interceptor.preSend(message, channel)).isSameAs(message);
        assertThat(connect.getUser()).isInstanceOf(com.example.chatapp.model.UserPrincipal.class);
    }

    @Test
    void profileMaintenanceRejectsOrdinaryUsersWithoutChangingAnyProfile() throws Exception {
        createMaintenanceProfiles();
        var before = db.queryForList("select * from users order by id");
        String normalUser = jwt.generateToken("startup-fixture"); // Same name as an existing admin.
        mvc.perform(post("/admin/fix-profile-images").header("Authorization", "Bearer " + normalUser))
                .andExpect(status().isForbidden());
        assertThat(db.queryForList("select * from users order by id")).isEqualTo(before);

        mvc.perform(post("/admin/fix-profile-images")).andExpect(status().isUnauthorized());
        assertThat(db.queryForList("select * from users order by id")).isEqualTo(before);

        mvc.perform(get("/user/fix-profile-images").header("Authorization", "Bearer " + normalUser))
                .andExpect(status().isNotFound());
        assertThat(db.queryForList("select * from users order by id")).isEqualTo(before);
    }

    @Test
    void adminMaintenanceUpdatesOnlyEligibleImagesAndCanBeRepeated() throws Exception {
        createMaintenanceProfiles();
        String token = signIn("startup-fixture", "fixture-password").andReturn().getResponse().getContentAsString();
        mvc.perform(post("/admin/fix-profile-images").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.updated").value(4));
        for (String name : List.of("startup-fixture", "empty", "legacy", "legacy2")) {
            assertThat(users.findByUsername(name).orElseThrow().getProfileImageUrl()).isEqualTo("default-avatar.png");
        }
        assertThat(users.findByUsername("keep").orElseThrow().getProfileImageUrl()).isEqualTo("https://example.test/profile.png");
        mvc.perform(post("/admin/fix-profile-images").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.updated").value(0));
    }

    private void createMaintenanceProfiles() {
        for (String name : List.of("startup-fixture", "empty", "legacy", "legacy2", "keep")) {
            createUser(name);
        }
        db.update("update users set profile_image_url = '' where username = 'empty'");
        db.update("update users set profile_image_url = 'https://google.com/old.png' where username = 'legacy'");
        db.update("update users set profile_image_url = 'https://vecteezy.com/old.png' where username = 'legacy2'");
        db.update("update users set profile_image_url = 'https://example.test/profile.png' where username = 'keep'");
    }

    private void createUser(String username) {
        User user = new User();
        user.setUsername(username);
        user.setPassword(bcrypt.encode("user-password"));
        user.setIsim("Test");
        user.setSoyad("User");
        user.setEmail(username + "@example.test");
        users.save(user);
    }

    private void legacyAdmin(String name, String rawPassword) {
        db.update("insert into admin (username, password) values (?, ?)", name, rawPassword);
    }

    private String legacyToken(String name) {
        return Jwts.builder().setSubject(name).setExpiration(new Date(System.currentTimeMillis() + 60000))
                .signWith(Keys.hmacShaKeyFor(TEST_SECRET.getBytes(StandardCharsets.UTF_8))).compact();
    }

    private ResultActions register(String token) throws Exception {
        var request = post("/admin/register").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(new AdminRequest("new-admin", "new-password")));
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        return mvc.perform(request);
    }

    private ResultActions signIn(String name, String password) throws Exception {
        return mvc.perform(post("/admin/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(new AdminRequest(name, password))));
    }
}
