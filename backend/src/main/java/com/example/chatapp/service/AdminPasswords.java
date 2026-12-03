package com.example.chatapp.service;

import com.example.chatapp.model.Admin;
import com.example.chatapp.repository.AdminRepository;
import com.google.common.hash.Hashing;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminPasswords implements ApplicationRunner {
    private static final String LONG_PASSWORD_FORMAT = "{bcrypt-sha256}";
    private final AdminRepository admins;
    private final PasswordEncoder bcrypt;

    public AdminPasswords(AdminRepository admins, PasswordEncoder bcrypt) {
        this.admins = admins;
        this.bcrypt = bcrypt;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        for (Admin admin : admins.lockLegacyAccounts()) {
            setPassword(admin, admin.getPassword());
        }
    }

    void setPassword(Admin admin, String password) {
        byte[] bytes = password.getBytes(StandardCharsets.UTF_8);
        // BCrypt accepts up to 72 bytes. Preserve the entire legacy credential above that limit.
        String hash = bytes.length > 72
                ? LONG_PASSWORD_FORMAT + bcrypt.encode(Hashing.sha256().hashBytes(bytes).toString())
                : bcrypt.encode(password);
        admin.setPasswordHash(hash);
        admin.setPassword(null);
    }

    boolean matches(Admin admin, String password) {
        byte[] bytes = password.getBytes(StandardCharsets.UTF_8);
        String hash = admin.getPasswordHash();
        if (hash == null) {
            // A login can arrive while the startup migration is beginning.
            if (admin.getPassword() == null || !MessageDigest.isEqual(bytes, admin.getPassword().getBytes(StandardCharsets.UTF_8))) {
                return false;
            }
            setPassword(admin, password);
            return true;
        }
        if (hash.startsWith(LONG_PASSWORD_FORMAT)) {
            return bytes.length > 72 && bcrypt.matches(Hashing.sha256().hashBytes(bytes).toString(),
                    hash.substring(LONG_PASSWORD_FORMAT.length()));
        }
        return bytes.length <= 72 && bcrypt.matches(password, hash);
    }
}
