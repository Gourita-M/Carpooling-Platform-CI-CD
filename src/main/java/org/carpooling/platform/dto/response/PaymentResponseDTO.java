package org.carpooling.platform.dto.response;

import org.carpooling.platform.enums.PaymentMode;
import org.carpooling.platform.enums.PaymentStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaymentResponseDTO(

        Long id,
        Long reservationId,
        Long passagerId,
        BigDecimal montant,
        PaymentMode mode,
        PaymentStatus statut,
        String numeroCarteDerniers4,
        LocalDateTime datePaiement,
        LocalDateTime dateRemboursement

) {}