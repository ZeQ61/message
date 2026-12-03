package com.example.chatapp.service;

import com.example.chatapp.repository.AdminRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtService {
    public enum AccountType { USER, ADMIN }
    public record Identity(String username, AccountType accountType) {}

    private final SecretKey signingKey;
    private final long expirationTime;
    private final AdminRepository admins;

    public JwtService(@Value("${jwt.secret}") String secret, @Value("${jwt.expiration}") long expirationTime,
                      AdminRepository admins) {
        if (secret.isBlank()) {
            throw new IllegalArgumentException("JWT_SECRET boş olamaz");
        }
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationTime = expirationTime;
        this.admins = admins;
    }

    public String generateToken(String username) {
        return issue(username, AccountType.USER);
    }

    public String generateAdminToken(String username) {
        return issue(username, AccountType.ADMIN);
    }

    private String issue(String username, AccountType accountType) {
        Date now = new Date();
        return Jwts.builder().setSubject(username)
                .claim("accountType", accountType.name())
                .setIssuedAt(now).setExpiration(new Date(now.getTime() + expirationTime))
                .signWith(signingKey).compact();
    }

    public Identity verify(String token) {
        Claims claims = Jwts.parserBuilder().setSigningKey(signingKey).build()
                .parseClaimsJws(token).getBody();
        String username = claims.getSubject();
        if (username == null || username.isBlank() || claims.getExpiration() == null) {
            throw new JwtException("Eksik oturum bilgisi");
        }
        String type = claims.get("accountType", String.class);
        if (type == null) {
            // Old tokens did not distinguish user and admin accounts with the same name.
            if (admins.existsByUsername(username)) {
                throw new JwtException("Yeniden giriş gerekiyor");
            }
            return new Identity(username, AccountType.USER);
        }
        return new Identity(username, AccountType.valueOf(type));
    }

    public String extractUsername(String token) {
        Identity identity = verify(token);
        if (identity.accountType() != AccountType.USER) {
            throw new JwtException("Kullanıcı oturumu gerekli");
        }
        return identity.username();
    }
}
