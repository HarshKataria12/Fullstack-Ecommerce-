package com.techmarket.shop.dto;

import com.techmarket.shop.domain.Role;
import com.techmarket.shop.domain.User;

public record AuthResponse(Long id, String name, String email, Role role, String token) {
    public static AuthResponse of(User u, String token) {
        return new AuthResponse(u.getId(), u.getName(), u.getEmail(), u.getRole(), token);
    }
}
