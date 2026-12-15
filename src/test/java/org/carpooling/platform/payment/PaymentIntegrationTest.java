package org.carpooling.platform.payment;

import org.carpooling.platform.dto.request.PaymentRequestDTO;
import org.carpooling.platform.dto.response.BookingResponseDTO;
import org.carpooling.platform.entity.Payment;
import org.carpooling.platform.enums.*;
import org.carpooling.platform.exception.ResourceNotFoundException;
import org.carpooling.platform.repository.PaymentRepository;
import org.carpooling.platform.service.*;
import org.carpooling.platform.service.impl.CustomUserDetailsService;
import org.carpooling.platform.service.impl.JwtService;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.PlatformTransactionManager;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:payments;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop", "spring.jpa.open-in-view=false",
        "spring.jpa.properties.hibernate.hbm2ddl.halt_on_error=true"
})
class PaymentIntegrationTest {
    @Autowired WebApplicationContext context;
    @Autowired PaymentRepository repository;
    @Autowired PaymentService service;
    @Autowired JwtService jwt;
    @Autowired PlatformTransactionManager transactionManager;
    @MockitoBean BookingService bookings;
    @MockitoBean PassengerService passengers;
    @MockitoBean CustomUserDetailsService users;
    MockMvc mvc;
    String token;
    UserDetails passenger;

    @BeforeEach void setup() {
        repository.deleteAll();
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        passenger = User.withUsername("passenger@example.test").password("unused").roles("PASSENGER").build();
        when(users.loadUserByUsername(passenger.getUsername())).thenReturn(passenger);
        when(passengers.findPassengerIdByEmail(passenger.getUsername())).thenReturn(7L);
        when(bookings.findById(10L)).thenReturn(booking(7L, BookingStatus.CONFIRMED));
        token = jwt.generateAccessToken(passenger);
    }
    @AfterEach void clear() { SecurityContextHolder.clearContext(); }

    BookingResponseDTO booking(Long owner, BookingStatus status) {
        return new BookingResponseDTO(10L, owner, 1L, 1L, 2L, 1,
                new BigDecimal("25.125"), LocalDateTime.now(), status);
    }
    void authenticate() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(passenger, null, passenger.getAuthorities()));
    }
    Payment paid() {
        Payment p = new Payment();
        p.setReservationId(10L); p.setPassagerId(7L); p.setMontant(new BigDecimal("25.13"));
        p.setMode(PaymentMode.CARD); p.setStatut(PaymentStatus.PAID); p.setDatePaiement(LocalDateTime.now());
        return repository.saveAndFlush(p);
    }
    org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder create(String body) {
        return post("/api/payments").header("Authorization", "Bearer " + token)
                .contentType("application/json").content(body);
    }
    static final String CARD = "{\"reservationId\":10,\"mode\":\"CARD\",\"numeroCarteDerniers4\":\"1234\"}";

    @Test void createsCardWithServerAmountAndJwtOwner() throws Exception {
        mvc.perform(create(CARD)).andExpect(status().isCreated())
                .andExpect(jsonPath("passagerId").value(7))
                .andExpect(jsonPath("montant").value(25.13))
                .andExpect(jsonPath("numeroCarteDerniers4").value("1234"));
        assertThat(repository.findAll()).singleElement().satisfies(p ->
                assertThat(p.getMontant()).isEqualByComparingTo("25.13"));
    }
    @Test void cashDiscardsCardDigits() throws Exception {
        mvc.perform(create(CARD.replace("CARD", "CASH"))).andExpect(status().isCreated());
        assertThat(repository.findAll().get(0).getNumeroCarteDerniers4()).isNull();
    }
    @Test void cardDigitsAreOptional() throws Exception {
        mvc.perform(create("{\"reservationId\":10,\"mode\":\"CARD\"}")).andExpect(status().isCreated());
    }
    @Test void unauthenticatedIs401() throws Exception {
        mvc.perform(get("/api/payments")).andExpect(status().isUnauthorized()).andExpect(jsonPath("status").value(401));
    }
    @Test void basicAuthenticationDoesNotReplaceJwt() throws Exception {
        mvc.perform(get("/api/payments").header("Authorization", "Basic cGFzc2VuZ2VyOnBhc3M="))
                .andExpect(status().isUnauthorized());
    }
    @Test void missingPassengerProfileIs403() throws Exception {
        when(passengers.findPassengerIdByEmail(passenger.getUsername())).thenThrow(
                new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.FORBIDDEN, "Passenger not found"));
        mvc.perform(create(CARD)).andExpect(status().isForbidden());
    }
    @Test void suppliedOwnerAndAmountCannotOverrideServerValues() throws Exception {
        mvc.perform(create(CARD.replace("}", ",\"passagerId\":999,\"montant\":0.01}")))
                .andExpect(status().isCreated()).andExpect(jsonPath("passagerId").value(7))
                .andExpect(jsonPath("montant").value(25.13));
    }
    @Test void optimisticConflictMapsTo409() {
        var response = new org.carpooling.platform.exception.GlobalExceptionHandler()
                .handleConcurrentUpdate(new org.springframework.dao.OptimisticLockingFailureException("conflict"));
        assertThat(response.getStatusCode().value()).isEqualTo(409);
    }
    @Test void malformedJwtIs401() throws Exception {
        mvc.perform(get("/api/payments").header("Authorization", "Bearer invalid")).andExpect(status().isUnauthorized());
    }
    @Test void refreshTokenIs401() throws Exception {
        mvc.perform(get("/api/payments").header("Authorization", "Bearer " + jwt.generateRefreshToken(passenger)))
                .andExpect(status().isUnauthorized());
    }
    @Test void deletedUserIs401() throws Exception {
        when(users.loadUserByUsername(passenger.getUsername())).thenThrow(
                new org.springframework.security.core.userdetails.UsernameNotFoundException("Deleted"));
        mvc.perform(get("/api/payments").header("Authorization", "Bearer " + token)).andExpect(status().isUnauthorized());
    }
    @Test void driverIs403ForAllOperations() throws Exception {
        UserDetails driver = User.withUsername("driver@example.test").password("unused").roles("DRIVER").build();
        when(users.loadUserByUsername(driver.getUsername())).thenReturn(driver);
        String auth = "Bearer " + jwt.generateAccessToken(driver);
        for (var request : List.of(get("/api/payments"), get("/api/payments/1"),
                post("/api/payments").contentType("application/json").content(CARD), patch("/api/payments/1/refund"))) {
            mvc.perform(request.header("Authorization", auth)).andExpect(status().isForbidden());
        }
    }
    @Test void methodSecurityIsActive() {
        var driver = User.withUsername("driver").password("unused").roles("DRIVER").build();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(driver, null, driver.getAuthorities()));
        assertThatThrownBy(() -> service.findById(1L)).isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
    }
    @Test void invalidRequestsAre400WithoutEchoingCard() throws Exception {
        for (String body : List.of("{}", CARD.replace("1234", "1234567890123456"),
                CARD.replace("CARD", "UNKNOWN"), CARD.replace(":10", ":-1"), "{")) {
            mvc.perform(create(body)).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("message").value("Invalid request"));
        }
    }
    @Test void otherBookingOwnerIs403() throws Exception {
        when(bookings.findById(10L)).thenReturn(booking(8L, BookingStatus.CONFIRMED));
        mvc.perform(create(CARD)).andExpect(status().isForbidden());
        assertThat(repository.count()).isZero();
    }
    @Test void missingBookingIs404() throws Exception {
        when(bookings.findById(10L)).thenThrow(new ResourceNotFoundException("Booking not found"));
        mvc.perform(create(CARD)).andExpect(status().isNotFound()).andExpect(jsonPath("status").value(404));
    }
    @Test void cancelledBookingIs409() throws Exception {
        when(bookings.findById(10L)).thenReturn(booking(7L, BookingStatus.CANCELLED));
        mvc.perform(create(CARD)).andExpect(status().isConflict());
    }
    @Test void duplicateIs409() throws Exception {
        paid();
        mvc.perform(create(CARD)).andExpect(status().isConflict());
        assertThat(repository.count()).isOne();
    }
    @Test void retrievalAndPaginationRespectOwnership() throws Exception {
        Payment own = paid();
        Payment other = new Payment();
        other.setReservationId(11L); other.setPassagerId(8L); other.setMontant(BigDecimal.ONE);
        other.setMode(PaymentMode.CASH); other.setStatut(PaymentStatus.PAID); other.setDatePaiement(LocalDateTime.now());
        other = repository.saveAndFlush(other);
        String auth = "Bearer " + token;
        mvc.perform(get("/api/payments/" + own.getId()).header("Authorization", auth)).andExpect(status().isOk());
        mvc.perform(get("/api/payments/" + other.getId()).header("Authorization", auth)).andExpect(status().isForbidden());
        mvc.perform(patch("/api/payments/" + other.getId() + "/refund").header("Authorization", auth)).andExpect(status().isForbidden());
        mvc.perform(get("/api/payments?page=0&size=1").header("Authorization", auth))
                .andExpect(status().isOk()).andExpect(jsonPath("totalElements").value(1))
                .andExpect(jsonPath("content[0].passagerId").value(7));
        mvc.perform(get("/api/payments/999999").header("Authorization", auth)).andExpect(status().isNotFound());
        mvc.perform(get("/api/payments/not-a-number").header("Authorization", auth)).andExpect(status().isBadRequest());
    }
    @Test void refundRequiresCancellationAndCannotRepeat() throws Exception {
        Payment p = paid();
        String path = "/api/payments/" + p.getId() + "/refund";
        mvc.perform(patch(path).header("Authorization", "Bearer " + token)).andExpect(status().isConflict());
        when(bookings.findById(10L)).thenReturn(booking(7L, BookingStatus.CANCELLED));
        mvc.perform(patch(path).header("Authorization", "Bearer " + token)).andExpect(status().isOk())
                .andExpect(jsonPath("statut").value("REFUNDED")).andExpect(jsonPath("dateRemboursement").exists());
        mvc.perform(patch(path).header("Authorization", "Bearer " + token)).andExpect(status().isConflict());
    }
    @Test void refundAlsoChecksBookingOwner() throws Exception {
        Payment p = paid();
        when(bookings.findById(10L)).thenReturn(booking(8L, BookingStatus.CANCELLED));
        mvc.perform(patch("/api/payments/" + p.getId() + "/refund").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }
    @Test void concurrentCreatesHaveOneWinner() throws Exception {
        // Hold both transactions after the duplicate check, before the insert.
        CyclicBarrier barrier = new CyclicBarrier(2);
        race(() -> {
            TransactionTemplate tx = new TransactionTemplate(transactionManager);
            tx.executeWithoutResult(status -> {
                assertThat(repository.existsByReservationIdAndStatut(10L, PaymentStatus.PAID)).isFalse();
                await(barrier);
                service.pay(new PaymentRequestDTO(10L, PaymentMode.CASH, null));
            });
        });
        assertThat(repository.count()).isOne();
    }
    @Test void concurrentRefundsHaveOneWinner() throws Exception {
        Payment p = paid();
        CyclicBarrier barrier = new CyclicBarrier(2);
        when(bookings.findById(10L)).thenAnswer(invocation -> {
            await(barrier); // Both transactions have read PAID with the same version.
            return booking(7L, BookingStatus.CANCELLED);
        });
        race(() -> service.refund(p.getId()));
        assertThat(repository.findById(p.getId()).orElseThrow().getStatut()).isEqualTo(PaymentStatus.REFUNDED);
    }
    void race(Runnable action) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(2);
        AtomicInteger successes = new AtomicInteger();
        try {
            Callable<Throwable> task = () -> {
                authenticate();
                try { action.run(); successes.incrementAndGet(); return null; }
                catch (RuntimeException ex) { return ex; }
                finally { SecurityContextHolder.clearContext(); }
            };
            var first = pool.submit(task);
            var second = pool.submit(task);
            Throwable a = first.get(15, TimeUnit.SECONDS);
            Throwable b = second.get(15, TimeUnit.SECONDS);
            assertThat(successes.get()).isOne();
            assertThat(a == null ? b : a).isInstanceOfAny(
                    org.springframework.web.server.ResponseStatusException.class,
                    org.springframework.dao.OptimisticLockingFailureException.class);
        } finally { pool.shutdownNow(); }
    }
    static void await(CyclicBarrier barrier) {
        try { barrier.await(10, TimeUnit.SECONDS); }
        catch (Exception ex) { throw new IllegalStateException(ex); }
    }
}
