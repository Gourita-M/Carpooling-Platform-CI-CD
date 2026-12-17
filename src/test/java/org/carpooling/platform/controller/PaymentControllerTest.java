package org.carpooling.platform.controller;

import org.carpooling.platform.dto.request.PaymentRequestDTO;
import org.carpooling.platform.dto.response.PaymentResponseDTO;
import org.carpooling.platform.enums.PaymentMode;
import org.carpooling.platform.enums.PaymentStatus;
import org.carpooling.platform.service.PaymentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class PaymentControllerTest {

    @Mock private PaymentService paymentService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new PaymentController(paymentService))
                .setCustomArgumentResolvers(new PageableHandlerMethodArgumentResolver())
                .build();
    }

    @Test
    void payReturnsCreated() throws Exception {
        when(paymentService.pay(any(PaymentRequestDTO.class))).thenReturn(paymentResponse());

        mockMvc.perform(post("/api/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reservationId\":10,\"mode\":\"CARD\",\"numeroCarteDerniers4\":\"1234\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(100));

        verify(paymentService).pay(any(PaymentRequestDTO.class));
    }

    @Test
    void findByIdReturnsPayment() throws Exception {
        when(paymentService.findById(100L)).thenReturn(paymentResponse());

        mockMvc.perform(get("/api/payments/100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reservationId").value(10));
    }

    @Test
    void myPaymentsReturnsPage() {
        when(paymentService.myPayments(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(paymentResponse())));

        org.springframework.http.ResponseEntity<org.springframework.data.domain.Page<PaymentResponseDTO>> response =
                new PaymentController(paymentService).myPayments(Pageable.unpaged());

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getContent()).extracting(PaymentResponseDTO::id).containsExactly(100L);
    }

    @Test
    void refundReturnsUpdatedPayment() throws Exception {
        when(paymentService.refund(100L)).thenReturn(paymentResponse());

        mockMvc.perform(patch("/api/payments/100/refund"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("PAID"));
    }

    private PaymentResponseDTO paymentResponse() {
        return new PaymentResponseDTO(100L, 10L, 7L, new BigDecimal("25.13"),
                PaymentMode.CARD, PaymentStatus.PAID, "1234", LocalDateTime.now(), null);
    }
}
