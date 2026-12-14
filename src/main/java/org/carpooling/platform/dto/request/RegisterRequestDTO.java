package org.carpooling.platform.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.carpooling.platform.enums.UserRole;

public record RegisterRequestDTO(
        @NotNull
        String lastName,
        @NotNull
        String firstName,
        @NotNull
        String phone,
        @NotNull
        @Email
        String email,
        @NotBlank
        @Size(min = 8)
        String password,
        @NotNull
        UserRole role,
        String licenseNumber
) {}
