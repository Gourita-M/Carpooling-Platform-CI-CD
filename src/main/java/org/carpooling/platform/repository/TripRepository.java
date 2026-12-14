package org.carpooling.platform.repository;

import org.carpooling.platform.dto.TripSearchResultDTO;
import org.carpooling.platform.entity.Booking;
import org.carpooling.platform.entity.Trip;
import org.carpooling.platform.enums.BookingStatus;
import org.carpooling.platform.enums.TripStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface TripRepository extends JpaRepository<Trip, Long> {
    Page<Trip> findByDriverId(Long driverId, Pageable pageable);
//    Page<Trip> findByDepartureCityContainingIgnoreCaseOrDestinationCityContainingIgnoreCaseOrDepartureDateContainingIgnoreCaseOrSeatsOfferedContainingIgnoreCase(
//            String departureCity,
//            String destinationCity,
//            LocalDate departureDate,
//            int numberOfSeats,
//            Pageable pageable
//    );
    Trip findByIdAndDriver_Id(Long tripId, Long driverId);
    @Query(
            value = """
            SELECT new org.carpooling.platform.dto.TripSearchResultDTO(
                t.id,
                t.departureDate,
                pickup,
                dropOff,

                (dropOff.priceFromDeparture - pickup.priceFromDeparture),

                (
                    t.seatsOffered -
                    COALESCE(
                        (
                            SELECT SUM(b.numberOfSeats)
                            FROM Booking b
                            WHERE b.trip = t
                            AND b.status = :bookingStatus
                        ),
                        0L
                    )
                )
            )

            FROM Trip t

            JOIN t.stoppingPoints pickup
            JOIN t.stoppingPoints dropOff

            WHERE LOWER(pickup.city) = LOWER(:departureCity)
            AND LOWER(dropOff.city) = LOWER(:destinationCity)

            AND dropOff.pointOrder > pickup.pointOrder

            AND t.status = :tripStatus

            AND t.departureDate >= :dateFrom
            AND t.departureDate < :dateTo

            AND (
                :maxPrice IS NULL
                OR (dropOff.priceFromDeparture - pickup.priceFromDeparture) <= :maxPrice
            )

            AND (
                t.seatsOffered -
                COALESCE(
                    (
                        SELECT SUM(b.numberOfSeats)
                        FROM Booking b
                        WHERE b.trip = t
                        AND b.status = :bookingStatus
                    ),
                    0L
                )
            ) >= :requestedSeats

            ORDER BY t.departureDate ASC
            """,

            countQuery = """
            SELECT COUNT(DISTINCT t.id)

            FROM Trip t

            JOIN t.stoppingPoints pickup
            JOIN t.stoppingPoints dropOff

            WHERE LOWER(pickup.city) = LOWER(:departureCity)
            AND LOWER(dropOff.city) = LOWER(:destinationCity)

            AND dropOff.pointOrder > pickup.pointOrder

            AND t.status = :tripStatus

            AND t.departureDate >= :dateFrom
            AND t.departureDate < :dateTo

            AND (
                :maxPrice IS NULL
                OR (dropOff.priceFromDeparture - pickup.priceFromDeparture) <= :maxPrice
            )

            AND (
                t.seatsOffered -
                COALESCE(
                    (
                        SELECT SUM(b.numberOfSeats)
                        FROM Booking b
                        WHERE b.trip = t
                        AND b.status = :bookingStatus
                    ),
                    0L
                )
            ) >= :requestedSeats
            """
    )
    Page<TripSearchResultDTO> searchTrips(
            @Param("departureCity") String departureCity,
            @Param("destinationCity") String destinationCity,
            @Param("dateFrom") LocalDateTime dateFrom,
            @Param("dateTo") LocalDateTime dateTo,
            @Param("requestedSeats") Long requestedSeats,
            @Param("maxPrice") BigDecimal maxPrice,
            @Param("tripStatus") TripStatus tripStatus,
            @Param("bookingStatus") BookingStatus bookingStatus,
            Pageable pageable
    );

}
