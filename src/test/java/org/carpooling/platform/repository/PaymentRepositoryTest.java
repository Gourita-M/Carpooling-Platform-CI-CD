package org.carpooling.platform.repository;

import org.carpooling.platform.entity.Payment;
import org.carpooling.platform.enums.PaymentMode;
import org.carpooling.platform.enums.PaymentStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
class PaymentRepositoryTest {

    @Autowired
    private PaymentRepository paymentRepository;

    @Test
    void findsPaymentsByPassengerAndReservationStatus() {
        Payment first = payment(10L, 7L, PaymentStatus.PAID);
        paymentRepository.saveAndFlush(first);
        paymentRepository.saveAndFlush(payment(11L, 7L, PaymentStatus.REFUNDED));
        paymentRepository.saveAndFlush(payment(12L, 8L, PaymentStatus.PAID));

        assertThat(paymentRepository.existsByReservationIdAndStatut(10L, PaymentStatus.PAID)).isTrue();
        assertThat(paymentRepository.findByReservationIdAndStatut(10L, PaymentStatus.PAID))
                .isPresent();
        assertThat(paymentRepository.findByPassagerId(7L, PageRequest.of(0, 10)).getContent())
                .extracting(Payment::getReservationId)
                .containsExactlyInAnyOrder(10L, 11L);
        assertThat(paymentRepository.findByIdAndPassagerId(first.getId(), 7L)).isPresent();
        assertThat(paymentRepository.findByIdAndPassagerId(first.getId(), 8L)).isEmpty();
    }

    private Payment payment(Long reservationId, Long passengerId, PaymentStatus status) {
        Payment payment = new Payment();
        payment.setReservationId(reservationId);
        payment.setPassagerId(passengerId);
        payment.setMontant(new BigDecimal("25.13"));
        payment.setMode(PaymentMode.CARD);
        payment.setStatut(status);
        payment.setDatePaiement(LocalDateTime.now());
        return payment;
    }
}
