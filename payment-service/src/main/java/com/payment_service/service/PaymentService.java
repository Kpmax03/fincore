package com.payment_service.service;

import com.payment_service.dto.requestdto.CreatePaymentRequest;
import com.payment_service.dto.responsedto.PaymentResponse;

import java.util.UUID;

public interface PaymentService {

    PaymentResponse createPayment(
            UUID userId,
            String authorization,
            String idempotencyKey,
            CreatePaymentRequest request
    );

    PaymentResponse getPayment(UUID userId, UUID paymentId);

}
