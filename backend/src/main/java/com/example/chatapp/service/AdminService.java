package com.example.chatapp.service;

import com.example.chatapp.exception.ApiException;
import com.example.chatapp.model.Admin;
import com.example.chatapp.model.User;
import com.example.chatapp.repository.AdminRepository;
import com.example.chatapp.repository.FriendshipRepository;
import com.example.chatapp.repository.UserRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminService {
    private final AdminRepository admins;
    private final UserRepository users;
    private final FriendshipRepository friendships;
    private final AdminPasswords passwords;
    private final JwtService tokens;

    public AdminService(AdminRepository admins, UserRepository users, FriendshipRepository friendships,
                        AdminPasswords passwords, JwtService tokens) {
        this.admins = admins;
        this.users = users;
        this.friendships = friendships;
        this.passwords = passwords;
        this.tokens = tokens;
    }

    @Transactional
    public String registerAdmin(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            throw new IllegalArgumentException("Kullanıcı adı ve parola gerekli");
        }
        if (admins.existsByUsername(username)) {
            throw new ApiException("Yönetici adı kullanımda", HttpStatus.CONFLICT);
        }
        Admin admin = new Admin();
        admin.setUsername(username);
        passwords.setPassword(admin, password);
        admins.save(admin);
        return "Admin kaydı başarılı.";
    }

    @Transactional
    public String loginAdmin(String username, String password) {
        if (username == null || password == null) {
            throw new BadCredentialsException("Giriş başarısız");
        }
        Admin admin = admins.lockForLogin(username).orElseThrow(() -> new BadCredentialsException("Giriş başarısız"));
        if (!passwords.matches(admin, password)) {
            throw new BadCredentialsException("Giriş başarısız");
        }
        return tokens.generateAdminToken(admin.getUsername());
    }

    @Transactional
    public int repairProfileImages() {
        return users.repairProfileImages(User.DEFAULT_PROFILE_IMAGE);
    }

    public List<User> getAllUsers() {
        return users.findAll();
    }

    @Transactional
    public void deleteUserById(Long targetUserId) {
        User user = users.findById(targetUserId)
                .orElseThrow(() -> new ApiException("Kullanıcı bulunamadı", HttpStatus.NOT_FOUND));
        friendships.deleteAll(friendships.findByRequesterOrReceiver(user, user));
        users.delete(user);
    }
}
