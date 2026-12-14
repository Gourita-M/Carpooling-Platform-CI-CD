package org.carpooling.platform.dto.request;

import jakarta.persistence.Column;
import jakarta.validation.constraints.NotNull;

public record LoginRequestDTO(
        @NotNull
        String email,
        @NotNull
        String password
) {
}
