package org.carpooling.platform.dto;

import org.carpooling.platform.entity.StoppingPoint;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TripSearchResultDTO(
        Long tripId,
        LocalDateTime departureDate,
        StoppingPoint pickupPoint,
        StoppingPoint dropOffPoint,
        BigDecimal segmentPrice,
        Long remainingSeats
) {
}