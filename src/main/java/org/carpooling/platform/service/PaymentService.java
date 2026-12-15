package org.carpooling.platform.service;

import org.carpooling.platform.dto.request.PaymentRequestDTO;
import org.carpooling.platform.dto.response.PaymentResponseDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface PaymentService {

    PaymentResponseDTO pay(PaymentRequestDTO request);

    PaymentResponseDTO findById(Long id);

    Page<PaymentResponseDTO> myPayments(Pageable pageable);

    PaymentResponseDTO refund(Long id);
}