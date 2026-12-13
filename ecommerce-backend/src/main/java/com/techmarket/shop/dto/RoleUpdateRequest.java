package com.techmarket.shop.dto;

import com.techmarket.shop.domain.Role;
import jakarta.validation.constraints.NotNull;

public record RoleUpdateRequest(@NotNull(message = "Role is required") Role role) {
}
