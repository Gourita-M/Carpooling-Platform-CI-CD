package org.carpooling.platform.repository;

import org.carpooling.platform.entity.Passenger;
import org.carpooling.platform.entity.Payment;
import org.carpooling.platform.enums.PaymentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<PaymentRepository, Long> {


    boolean existsByReservationIdAndStatut(Long reservationId, PaymentStatus statut);


    Page<Payment> findByPassagerId(Long passagerId, Pageable pageable);


    Optional<Payment> findByIdAndPassagerId(Long id, Long passagerId);


    Optional<Passenger> findByUserEmail(String email);


    Optional<Payment> findByReservationIdAndStatut(Long reservationId, PaymentStatus statut);
}