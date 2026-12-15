package org.carpooling.platform.mapper;

import org.carpooling.platform.dto.response.PaymentResponseDTO;
import org.carpooling.platform.entity.Payment;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface PaymentMapper {

    PaymentResponseDTO toResponseDTO(Payment payment);
}