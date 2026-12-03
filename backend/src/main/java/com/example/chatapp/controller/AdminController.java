package com.example.chatapp.controller;

import com.example.chatapp.dto.AdminRequest;
import com.example.chatapp.model.User;
import com.example.chatapp.service.AdminService;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/admin")
public class AdminController {
    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @PostMapping("/register")
    public String registerAdmin(@RequestBody AdminRequest request) {
        return adminService.registerAdmin(request.getUsername(), request.getPassword());
    }

    @PostMapping("/login")
    public String loginAdmin(@RequestBody AdminRequest request) {
        return adminService.loginAdmin(request.getUsername(), request.getPassword());
    }

    @PostMapping("/fix-profile-images")
    public Map<String, Integer> repairProfileImages() {
        return Map.of("updated", adminService.repairProfileImages());
    }

    @GetMapping("/users")
    public List<User> getAllUsers() {
        return adminService.getAllUsers();
    }

    @DeleteMapping("/delete/{id}")
    public String deleteUser(@PathVariable Long id) {
        adminService.deleteUserById(id);
        return "Kullanıcı başarıyla silindi.";
    }
}
