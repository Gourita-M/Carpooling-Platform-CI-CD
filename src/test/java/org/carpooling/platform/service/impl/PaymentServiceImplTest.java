package org.carpooling.platform.service.impl;

import org.carpooling.platform.dto.request.PaymentRequestDTO;
import org.carpooling.platform.dto.response.BookingResponseDTO;
import org.carpooling.platform.dto.response.PaymentResponseDTO;
import org.carpooling.platform.entity.Payment;
import org.carpooling.platform.enums.BookingStatus;
import org.carpooling.platform.enums.PaymentMode;
import org.carpooling.platform.enums.PaymentStatus;
import org.carpooling.platform.mapper.PaymentMapper;
import org.carpooling.platform.repository.PaymentRepository;
import org.carpooling.platform.service.BookingService;
import org.carpooling.platform.service.PassengerService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceImplTest {

    @Mock private PaymentRepository paymentRepository;
    @Mock private BookingService bookingService;
    @Mock private PassengerService passengerService;
    @Mock private PaymentMapper paymentMapper;
    @InjectMocks private PaymentServiceImpl paymentService;

    @BeforeEach
    void authenticatePassenger() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("passenger@example.test", null,
                        List.of(new SimpleGrantedAuthority("ROLE_PASSENGER"))));
        when(passengerService.findPassengerIdByEmail("passenger@example.test")).thenReturn(7L);
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void payCreatesPaymentWithServerAmountAndPassengerId() {
        BookingResponseDTO booking = booking(BookingStatus.CONFIRMED);
        when(bookingService.findById(10L)).thenReturn(booking);
        when(paymentRepository.existsByReservationIdAndStatut(10L, PaymentStatus.PAID)).thenReturn(false);
        when(paymentRepository.saveAndFlush(any(Payment.class))).thenAnswer(invocation -> {
            Payment payment = invocation.getArgument(0);
            payment.setId(100L);
            return payment;
        });
        PaymentResponseDTO response = paymentResponse();
        when(paymentMapper.toResponseDTO(any(Payment.class))).thenReturn(response);

        PaymentResponseDTO result = paymentService.pay(
                new PaymentRequestDTO(10L, PaymentMode.CARD, "1234"));

        assertThat(result).isSameAs(response);
        verify(paymentRepository).saveAndFlush(org.mockito.ArgumentMatchers.argThat(payment ->
                payment.getPassagerId().equals(7L)
                        && payment.getMontant().compareTo(new BigDecimal("25.13")) == 0
                        && payment.getStatut() == PaymentStatus.PAID
                        && "1234".equals(payment.getNumeroCarteDerniers4())));
    }

    @Test
    void payRejectsAlreadyPaidBooking() {
        when(bookingService.findById(10L)).thenReturn(booking(BookingStatus.CONFIRMED));
        when(paymentRepository.existsByReservationIdAndStatut(10L, PaymentStatus.PAID)).thenReturn(true);

        assertThatThrownBy(() -> paymentService.pay(
                new PaymentRequestDTO(10L, PaymentMode.CASH, null)))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Booking already paid");
    }

    @Test
    void refundMarksPaidPaymentRefundedWhenBookingIsCancelled() {
        Payment payment = new Payment();
        payment.setId(100L);
        payment.setReservationId(10L);
        payment.setPassagerId(7L);
        payment.setStatut(PaymentStatus.PAID);
        when(paymentRepository.findById(100L)).thenReturn(Optional.of(payment));
        when(bookingService.findById(10L)).thenReturn(booking(BookingStatus.CANCELLED));
        when(paymentRepository.saveAndFlush(payment)).thenReturn(payment);
        when(paymentMapper.toResponseDTO(payment)).thenReturn(paymentResponse());

        paymentService.refund(100L);

        assertThat(payment.getStatut()).isEqualTo(PaymentStatus.REFUNDED);
        assertThat(payment.getDateRemboursement()).isNotNull();
    }

    private BookingResponseDTO booking(BookingStatus status) {
        return new BookingResponseDTO(10L, 7L, 1L, 2L, 3L, 1,
                new BigDecimal("25.125"), LocalDateTime.now(), status);
    }

    private PaymentResponseDTO paymentResponse() {
        return new PaymentResponseDTO(100L, 10L, 7L, new BigDecimal("25.13"),
                PaymentMode.CARD, PaymentStatus.PAID, "1234", LocalDateTime.now(), null);
    }
}
