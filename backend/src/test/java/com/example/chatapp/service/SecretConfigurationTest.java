package com.example.chatapp.service;

import com.example.chatapp.repository.AdminRepository;
import java.io.IOException;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.BeanCreationException;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.support.PropertySourcesPlaceholderConfigurer;
import org.springframework.core.io.support.ResourcePropertySource;
import org.springframework.mock.env.MockEnvironment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

class SecretConfigurationTest {
    // Frozen ciphertext from the previous SHA-256 / AES-GCM format with a test-only key.
    private static final String ARCHIVED_MESSAGE = "AAECAwQFBgcICQoLVOfkVB2eWpypCOtRIiQJxOCsjHo7nksAsXIv0zEC";
    private static final String ARCHIVE_KEY = "  eski-test-" + Character.toString(0x131) + "  ";

    private AnnotationConfigApplicationContext context(String signing, String encryption) throws IOException {
        // No access to host secrets, external services or application auto-configuration.
        MockEnvironment environment = new MockEnvironment();
        environment.getPropertySources().addLast(new ResourcePropertySource("classpath:application.properties"));
        if (signing != null) {
            environment.setProperty("JWT_SECRET", signing);
        }
        if (encryption != null) {
            environment.setProperty("ENCRYPTION_SECRET", encryption);
        }
        var context = new AnnotationConfigApplicationContext();
        context.setEnvironment(environment);
        context.registerBean(PropertySourcesPlaceholderConfigurer.class);
        context.registerBean(AdminRepository.class, () -> mock(AdminRepository.class));
        context.register(JwtService.class, EncryptionService.class);
        return context;
    }

    @ParameterizedTest(name = "JWT configuration case {index}")
    @NullAndEmptySource
    @ValueSource(strings = {"                                        "})
    void rejectsMissingOrBlankSigningKey(String signing) throws IOException {
        try (var context = context(signing, ARCHIVE_KEY)) {
            var error = assertThrows(BeanCreationException.class, context::refresh);
            assertEquals("jwtService", error.getBeanName());
        }
    }

    @ParameterizedTest(name = "Encryption configuration case {index}")
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void rejectsMissingOrBlankEncryptionKey(String encryption) throws IOException {
        try (var context = context(UUID.randomUUID().toString(), encryption)) {
            var error = assertThrows(BeanCreationException.class, context::refresh);
            assertEquals("encryptionService", error.getBeanName());
        }
    }

    @Test
    void validKeysSupportSignedTokensAndBothArchivedAndNewMessages() throws IOException {
        try (var context = context(UUID.randomUUID().toString(), ARCHIVE_KEY)) {
            context.refresh();
            JwtService jwt = context.getBean(JwtService.class);
            assertEquals("alice", jwt.extractUsername(jwt.generateToken("alice")));

            EncryptionService messages = context.getBean(EncryptionService.class);
            assertEquals("Arşiv mesajı", messages.decrypt(ARCHIVED_MESSAGE));
            assertEquals("Yeni mesaj", messages.decrypt(messages.encrypt("Yeni mesaj")));
        }
    }
}
