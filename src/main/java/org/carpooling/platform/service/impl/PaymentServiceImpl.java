package org.carpooling.platform.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.carpooling.platform.dto.request.PaymentRequestDTO;
import org.carpooling.platform.dto.response.PaymentResponseDTO;
import org.carpooling.platform.dto.response.BookingResponseDTO;
import org.carpooling.platform.entity.Payment;
import org.carpooling.platform.enums.BookingStatus;
import org.carpooling.platform.enums.PaymentStatus;
import org.carpooling.platform.enums.PaymentMode;
import org.carpooling.platform.exception.ResourceNotFoundException;
import org.carpooling.platform.mapper.PaymentMapper;
import org.carpooling.platform.repository.PaymentRepository;
import org.carpooling.platform.service.BookingService;
import org.carpooling.platform.service.PassengerService;
import org.carpooling.platform.service.PaymentService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.RoundingMode;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
@PreAuthorize("hasRole('PASSENGER')")
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository paymentRepository;
    private final BookingService bookingService;
    private final PassengerService passengerService;
    private final PaymentMapper paymentMapper;

    @Override
    public PaymentResponseDTO pay(PaymentRequestDTO request) {

        Long passengerId = getCurrentPassengerId();

        if (request == null || request.reservationId() == null
                || request.reservationId() <= 0 || request.mode() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Reservation and payment mode are required");
        }
        if (request.numeroCarteDerniers4() != null
                && !request.numeroCarteDerniers4().matches("[0-9]{4}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid last four card digits");
        }

        BookingResponseDTO booking =
                bookingService.findById(request.reservationId());

        verifyOwnership(booking.passengerId(), passengerId);

        if (booking.status() != BookingStatus.CONFIRMED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Booking must be confirmed"
            );
        }

        if (paymentRepository.existsByReservationIdAndStatut(
                booking.id(), PaymentStatus.PAID)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Booking already paid"
            );
        }

        Payment payment = new Payment();

        payment.setReservationId(booking.id());
        payment.setPassagerId(passengerId);
        payment.setMontant(
                booking.totalAmount()
                        .setScale(2, RoundingMode.HALF_UP)
        );
        payment.setMode(request.mode());
        payment.setStatut(PaymentStatus.PAID);
        payment.setDatePaiement(LocalDateTime.now());

        if (request.mode() == PaymentMode.CARD) {
            payment.setNumeroCarteDerniers4(request.numeroCarteDerniers4());
        }

        Payment savedPayment;

        try {
            savedPayment = paymentRepository.saveAndFlush(payment);
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Payment conflicts with an existing record"
            );
        }

        log.info("Payment created: {}", savedPayment.getId());

        return paymentMapper.toResponseDTO(savedPayment);
    }

    @Override
    @Transactional(readOnly = true)
    public PaymentResponseDTO findById(Long id) {

        Long passengerId = getCurrentPassengerId();

        Payment payment = getPaymentById(id);

        verifyOwnership(payment.getPassagerId(), passengerId);

        return paymentMapper.toResponseDTO(payment);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<PaymentResponseDTO> myPayments(Pageable pageable) {

        Long passengerId = getCurrentPassengerId();

        return paymentRepository
                .findByPassagerId(passengerId, pageable)
                .map(paymentMapper::toResponseDTO);
    }

    @Override
    public PaymentResponseDTO refund(Long id) {

        Long passengerId = getCurrentPassengerId();

        Payment payment = getPaymentById(id);

        verifyOwnership(payment.getPassagerId(), passengerId);

        BookingResponseDTO booking =
                bookingService.findById(payment.getReservationId());

        verifyOwnership(booking.passengerId(), passengerId);

        if (booking.status() != BookingStatus.CANCELLED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Booking must be cancelled before refund"
            );
        }

        if (payment.getStatut() != PaymentStatus.PAID) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only paid payments can be refunded"
            );
        }

        payment.setStatut(PaymentStatus.REFUNDED);
        payment.setDateRemboursement(LocalDateTime.now());

        // Flush the versioned update here so a competing refund fails before returning.
        Payment savedPayment = paymentRepository.saveAndFlush(payment);

        log.info("Payment refunded: {}", id);

        return paymentMapper.toResponseDTO(savedPayment);
    }

    private Payment getPaymentById(Long id) {

        if (id == null || id <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Payment ID must be positive");
        }
        return paymentRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Payment not found"
                        )
                );
    }

    private void verifyOwnership(Long ownerId, Long passengerId) {

        if (!ownerId.equals(passengerId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You cannot access another passenger's payment"
            );
        }
    }

    private Long getCurrentPassengerId() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication required"
            );
        }

        boolean isPassenger = authentication.getAuthorities()
                .stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_PASSENGER"));

        if (!isPassenger) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only passengers can access payments"
            );
        }

        return passengerService.findPassengerIdByEmail(
                authentication.getName()
        );
    }
}