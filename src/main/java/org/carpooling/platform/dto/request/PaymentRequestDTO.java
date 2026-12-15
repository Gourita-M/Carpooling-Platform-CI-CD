package org.carpooling.platform.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Pattern;
import org.carpooling.platform.enums.PaymentMode;

public record PaymentRequestDTO(

        @NotNull
        @Positive
        Long reservationId,

        @NotNull
        PaymentMode mode,

        @Pattern(regexp = "\\d{4}")
        String numeroCarteDerniers4

) {}
