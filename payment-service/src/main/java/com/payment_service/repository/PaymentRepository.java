package com.payment_service.repository;

import com.payment_service.entity.Payment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {

    Optional<Payment> findByReference(String reference);

    Optional<Payment> findByUserIdAndIdempotencyKey(
            UUID userId,
            String idempotencyKey
    );

    boolean existsByReference(String reference);

    Page<Payment> findAllByUserIdOrReceiverUserId(
            UUID userId,
            UUID receiverUserId,
            Pageable pageable
    );

    Optional<Payment> findByIdAndUserIdOrIdAndReceiverUserId(
            UUID paymentId,
            UUID userId,
            UUID samePaymentId,
            UUID receiverUserId
    );
    Optional<Payment> findByIdAndUserId(
            UUID paymentId,
            UUID userId
    );
}