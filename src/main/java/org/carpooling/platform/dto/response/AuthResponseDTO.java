package org.carpooling.platform.dto.response;

public record AuthResponseDTO(
        String accessToken,
        String refreshToken
) {
}
