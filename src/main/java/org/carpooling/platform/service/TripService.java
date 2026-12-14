package org.carpooling.platform.service;

import org.carpooling.platform.dto.TripSearchResultDTO;
import org.carpooling.platform.dto.request.TripRequestDTO;
import org.carpooling.platform.dto.response.TripResponseDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDate;

public interface TripService {
    TripResponseDTO create(TripRequestDTO dto);
    TripResponseDTO findById(Long id);
    Page<TripResponseDTO> findAll(Pageable pageable);
    Page<TripResponseDTO> findByDriverId(Long driverId, Pageable pageable);
    Page<TripSearchResultDTO> search(
            String departureCity,
            String destinationCity,
            LocalDate date,
            Long numberOfSeats,
            BigDecimal maxPrice,
            Pageable pageable);
    TripResponseDTO update(Long tripId, TripRequestDTO request);
    TripResponseDTO complete(Long tripId, Long driverId);
    TripResponseDTO cancel(Long tripId, Long driverId);
    int getRemainingSeats(Long tripId);
}
