package com.example.chatapp.config;

import java.nio.charset.StandardCharsets;

/**
 * Zorunlu gizli anahtarların başlangıçta denetlenmesi.
 * Hata mesajları yalnızca ayar ve ortam değişkeni adını içerir, değeri asla içermez.
 */
public final class RequiredSecrets {

    private RequiredSecrets() {
    }

    public static String requireNonBlank(String value, String property, String envVar) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(property + " ayarlanmamış. " + envVar
                    + " ortam değişkenini boş olmayan bir değerle tanımlayın; uygulama sabit bir anahtarla başlatılmaz.");
        }
        return value;
    }

    public static String requireMinBytes(String value, int minBytes, String property, String envVar) {
        requireNonBlank(value, property, envVar);
        if (value.getBytes(StandardCharsets.UTF_8).length < minBytes) {
            throw new IllegalStateException(property + " en az " + minBytes + " bayt (UTF-8) olmalı. "
                    + envVar + " ortam değişkenini daha uzun bir değerle tanımlayın.");
        }
        return value;
    }
}
