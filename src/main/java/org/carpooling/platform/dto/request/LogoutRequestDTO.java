package org.carpooling.platform.dto.request;

import jakarta.validation.constraints.NotBlank;

public record LogoutRequestDTO(
        @NotBlank
        String refreshToken
) {
}
