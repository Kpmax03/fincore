package com.payment_service.service;

import com.payment_service.dto.requestdto.CreatePaymentRequest;
import com.payment_service.dto.responsedto.PaymentResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface PaymentService {

    PaymentResponse createPayment(
            UUID userId,
            String authorization,
            String idempotencyKey,
            CreatePaymentRequest request
    );

    PaymentResponse getPayment(UUID userId, UUID paymentId);

    Page<PaymentResponse> getPaymentHistory(
            UUID userId,
            Pageable pageable
    );

    PaymentResponse retryPendingPayment(
            UUID userId,
            UUID paymentId,
            String authorization
    );

    PaymentResponse reconcilePendingPayment(
            UUID userId,
            UUID paymentId,
            String authorization
    );
}
