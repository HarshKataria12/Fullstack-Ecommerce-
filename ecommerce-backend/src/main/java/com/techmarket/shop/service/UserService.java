package com.techmarket.shop.service;

import com.techmarket.shop.domain.Role;
import com.techmarket.shop.domain.User;
import com.techmarket.shop.dto.*;
import com.techmarket.shop.repo.UserRepository;
import com.techmarket.shop.security.AuthUser;
import com.techmarket.shop.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UserService {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public UserService(UserRepository users, PasswordEncoder encoder, JwtService jwt) {
        this.users = users;
        this.encoder = encoder;
        this.jwt = jwt;
    }

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        String email = req.email().trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(email)) {
            throw ApiException.badRequest("User already exists");
        }
        User user = new User();
        user.setName(req.name().trim());
        user.setEmail(email);
        user.setPassword(encoder.encode(req.password()));
        user.setRole(Role.CUSTOMER);
        users.save(user);
        return AuthResponse.of(user, jwt.generate(user));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest req) {
        User user = users.findByEmailIgnoreCase(req.email().trim()).orElse(null);
        // Same message for unknown email and wrong password so accounts cannot be enumerated.
        if (user == null || !encoder.matches(req.password(), user.getPassword())) {
            throw ApiException.unauthorized("Invalid email or password");
        }
        return AuthResponse.of(user, jwt.generate(user));
    }

    @Transactional(readOnly = true)
    public UserResponse profile(AuthUser principal) {
        return UserResponse.from(load(principal.id()));
    }

    @Transactional
    public AuthResponse updateProfile(AuthUser principal, ProfileUpdateRequest req) {
        User user = load(principal.id());
        if (req.name() != null && !req.name().isBlank()) {
            user.setName(req.name().trim());
        }
        if (req.email() != null && !req.email().isBlank()) {
            String email = req.email().trim().toLowerCase();
            if (!email.equalsIgnoreCase(user.getEmail()) && users.existsByEmailIgnoreCase(email)) {
                throw ApiException.badRequest("That email is already in use");
            }
            user.setEmail(email);
        }
        if (req.password() != null && !req.password().isBlank()) {
            user.setPassword(encoder.encode(req.password()));
        }
        users.save(user);
        return AuthResponse.of(user, jwt.generate(user));
    }

    @Transactional(readOnly = true)
    public List<UserResponse> list() {
        return users.findAll(org.springframework.data.domain.Sort.by(
                org.springframework.data.domain.Sort.Direction.DESC, "createdAt")).stream().map(UserResponse::from).toList();
    }

    @Transactional
    public void delete(Long id, AuthUser admin) {
        if (admin.id().equals(id)) {
            throw ApiException.badRequest("You cannot delete your own account");
        }
        users.delete(load(id));
    }

    @Transactional
    public void updateRole(Long id, Role role, AuthUser admin) {
        if (admin.id().equals(id) && role != Role.ADMIN) {
            throw ApiException.badRequest("You cannot remove your own admin role");
        }
        User user = load(id);
        user.setRole(role);
        users.save(user);
    }

    private User load(Long id) {
        return users.findById(id).orElseThrow(() -> ApiException.notFound("User not found"));
    }
}
