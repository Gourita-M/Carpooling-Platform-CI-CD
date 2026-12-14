package org.carpooling.platform.dto.request;

import jakarta.validation.constraints.NotNull;

public record BookingRequestDTO(
        @NotNull
        Long passengerId,
        @NotNull
        Long tripId,
        @NotNull
        Long pickUpPointId,
        @NotNull
        Long dropOffPointId,
        @NotNull
        int numberOfSeats
) {}

