package com.techmarket.shop.web;

import com.techmarket.shop.dto.*;
import com.techmarket.shop.security.AuthUser;
import com.techmarket.shop.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {
    private final UserService users;

    public UserController(UserService users) {
        this.users = users;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    AuthResponse register(@Valid @RequestBody RegisterRequest req) {
        return users.register(req);
    }

    @PostMapping("/login")
    AuthResponse login(@Valid @RequestBody LoginRequest req) {
        return users.login(req);
    }

    @GetMapping("/profile")
    UserResponse profile(@AuthenticationPrincipal AuthUser principal) {
        return users.profile(principal);
    }

    @PutMapping("/profile")
    AuthResponse updateProfile(@AuthenticationPrincipal AuthUser principal, @Valid @RequestBody ProfileUpdateRequest req) {
        return users.updateProfile(principal, req);
    }

    @GetMapping
    List<UserResponse> list() {
        return users.list();
    }

    @DeleteMapping("/{id}")
    MessageResponse delete(@PathVariable Long id, @AuthenticationPrincipal AuthUser admin) {
        users.delete(id, admin);
        return new MessageResponse("User removed");
    }

    @PutMapping("/{id}/role")
    MessageResponse updateRole(@PathVariable Long id, @Valid @RequestBody RoleUpdateRequest req,
                               @AuthenticationPrincipal AuthUser admin) {
        users.updateRole(id, req.role(), admin);
        return new MessageResponse("User role updated");
    }
}
