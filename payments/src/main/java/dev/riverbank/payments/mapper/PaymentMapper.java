package dev.riverbank.payments.mapper;

import dev.riverbank.payments.dto.PaymentResponse;
import dev.riverbank.payments.entity.Payment;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface PaymentMapper {
    PaymentResponse toResponse(Payment payment);
}
