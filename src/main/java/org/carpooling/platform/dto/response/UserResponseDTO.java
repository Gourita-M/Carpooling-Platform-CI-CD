package org.carpooling.platform.dto.response;

import org.carpooling.platform.enums.UserRole;

import javax.management.relation.Role;

public record UserResponseDTO(
        Long id,
        String email,
        UserRole role
) {}
