package org.carpooling.platform.dto.request;


import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record DriverRequestDTO(
        @NotBlank
        String lastName,
        @NotBlank
        String firstName,
        @NotNull
        String email,
        @NotNull
        String password,
        @NotNull
        String phone,
        @NotNull
        String licenseNumber
) {}

