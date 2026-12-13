package com.techmarket.shop.security;

import com.techmarket.shop.domain.Role;

/** The authenticated principal placed in the SecurityContext. */
public record AuthUser(Long id, String email, Role role) {
    public boolean isAdmin() {
        return role == Role.ADMIN;
    }
}
