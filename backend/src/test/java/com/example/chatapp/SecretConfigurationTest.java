package com.example.chatapp;

import com.example.chatapp.service.EncryptionService;
import com.example.chatapp.service.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.core.userdetails.User;

import java.security.SecureRandom;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Rapor 06: JWT ve mesaj şifreleme anahtarları zorunlu olmalı, sabit bir değere dönülmemeli.
 * Gerçek application.properties yüklenir; sistem ortam değişkenleri yerine MockEnvironment
 * kullanıldığı için "eksik" durumu makinedeki ortamdan etkilenmez. Geçerli anahtarlar test
 * sırasında rastgele üretilir ve hiçbir yere yazdırılmaz.
 */
@ExtendWith(OutputCaptureExtension.class)
class SecretConfigurationTest {

    /** Yalnızca bu test için: 855dce7 sürümündeki EncryptionService ile üretilmiş şifreli metin. */
    private static final String LEGACY_TEST_KEY = "legacy-fixture-test-key-not-for-production";
    private static final String LEGACY_CIPHERTEXT =
            "b5a77DN5PzhPUZyWiFb0c99ieKo51SECRazM5K4WX1E2R4V5i3NL1Y/14FbPJBmizj6OcMnJWQ==";
    private static final String LEGACY_PLAINTEXT = "Legacy test message 855dce7";

    private static String randomSecret() {
        byte[] bytes = new byte[48];
        new SecureRandom().nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }

    private ApplicationContextRunner runner(Class<?> service) {
        return new ApplicationContextRunner(() -> {
            AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext();
            ctx.setEnvironment(new MockEnvironment());
            return ctx;
        })
                .withInitializer(new ConfigDataApplicationContextInitializer())
                .withUserConfiguration(service);
    }

    @Test
    void jwtSecretMissingFailsStartup() {
        runner(JwtService.class).run(ctx -> {
            assertThat(ctx).hasFailed();
            assertThat(ctx.getStartupFailure()).rootCause()
                    .isInstanceOf(IllegalStateException.class).hasMessageContaining("JWT_SECRET");
        });
    }

    @Test
    void encryptionSecretMissingFailsStartup() {
        runner(EncryptionService.class).run(ctx -> {
            assertThat(ctx).hasFailed();
            assertThat(ctx.getStartupFailure()).rootCause()
                    .isInstanceOf(IllegalStateException.class).hasMessageContaining("ENCRYPTION_SECRET");
        });
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void blankSecretsFailStartup(String blank) {
        runner(JwtService.class).withPropertyValues("JWT_SECRET=" + blank).run(ctx ->
                assertThat(ctx.getStartupFailure()).rootCause().hasMessageContaining("JWT_SECRET"));
        runner(EncryptionService.class).withPropertyValues("ENCRYPTION_SECRET=" + blank).run(ctx ->
                assertThat(ctx.getStartupFailure()).rootCause().hasMessageContaining("ENCRYPTION_SECRET"));
    }

    @Test
    void shortJwtSecretFailsWithoutRevealingValue(CapturedOutput output) {
        String shortSecret = randomSecret().substring(0, 20);
        runner(JwtService.class).withPropertyValues("JWT_SECRET=" + shortSecret).run(ctx -> {
            assertThat(ctx).hasFailed();
            assertThat(ctx.getStartupFailure()).rootCause()
                    .hasMessageContaining("JWT_SECRET").message().doesNotContain(shortSecret);
        });
        assertThat(output.getAll()).doesNotContain(shortSecret);
    }

    @Test
    void validJwtSecretIssuesAndValidatesToken(CapturedOutput output) {
        String secret = randomSecret();
        runner(JwtService.class).withPropertyValues("JWT_SECRET=" + secret).run(ctx -> {
            assertThat(ctx).hasNotFailed();
            JwtService jwt = ctx.getBean(JwtService.class);
            String token = jwt.generateToken("alice");
            assertThat(jwt.extractUsername(token)).isEqualTo("alice");
            assertThat(jwt.isTokenValid(token,
                    User.withUsername("alice").password("x").roles("USER").build())).isTrue();
        });
        assertThat(output.getAll()).doesNotContain(secret);
    }

    @Test
    void validEncryptionSecretRoundTripsNewMessages(CapturedOutput output) {
        String secret = randomSecret();
        runner(EncryptionService.class).withPropertyValues("ENCRYPTION_SECRET=" + secret).run(ctx -> {
            assertThat(ctx).hasNotFailed();
            EncryptionService enc = ctx.getBean(EncryptionService.class);
            String plain = "Merhaba, şifreli dünya ğüİç";
            String cipher = enc.encrypt(plain);
            assertThat(cipher).doesNotContain(plain);
            assertThat(enc.decrypt(cipher)).isEqualTo(plain);
        });
        assertThat(output.getAll()).doesNotContain(secret);
    }

    @Test
    void messagesEncryptedByPreviousVersionRemainReadable() {
        runner(EncryptionService.class).withPropertyValues("ENCRYPTION_SECRET=" + LEGACY_TEST_KEY).run(ctx -> {
            assertThat(ctx).hasNotFailed();
            assertThat(ctx.getBean(EncryptionService.class).decrypt(LEGACY_CIPHERTEXT))
                    .isEqualTo(LEGACY_PLAINTEXT);
        });
    }
}
