package com.payment_service.controller;

import com.payment_service.dto.requestdto.CreatePaymentRequest;
import com.payment_service.dto.responsedto.PaymentResponse;
import com.payment_service.service.PaymentService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping
    public ResponseEntity<PaymentResponse> createPayment(
            @RequestHeader("Authorization") String authorization,
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody CreatePaymentRequest request
    ) {

        UUID userId = getAuthenticatedUserId();

        PaymentResponse response = paymentService.createPayment(
                userId,
                authorization,
                idempotencyKey,
                request
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping("/{paymentId}")
    public ResponseEntity<PaymentResponse> getPayment(
            @PathVariable UUID paymentId
    ) {

        UUID userId = getAuthenticatedUserId();

        return ResponseEntity.ok(
                paymentService.getPayment(userId, paymentId)
        );
    }

    private UUID getAuthenticatedUserId() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || authentication.getPrincipal() == null) {
            throw new IllegalStateException(
                    "Authenticated user not found"
            );
        }

        return UUID.fromString(authentication.getPrincipal().toString());
    }

    @GetMapping
    public ResponseEntity<Page<PaymentResponse>> getPaymentHistory(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {

        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException(
                    "Page must be non-negative and size must be between 1 and 100"
            );
        }

        UUID userId = getAuthenticatedUserId();

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        return ResponseEntity.ok(
                paymentService.getPaymentHistory(userId, pageable)
        );
    }

    @PostMapping("/{paymentId}/retry")
    public ResponseEntity<PaymentResponse> retryPayment(
            @PathVariable UUID paymentId,
            @RequestHeader("Authorization") String authorization
    ) {

        UUID userId = getAuthenticatedUserId();

        PaymentResponse response =
                paymentService.retryPendingPayment(
                        userId,
                        paymentId,
                        authorization
                );

        return ResponseEntity.ok(response);
    }

    @PostMapping("/{paymentId}/reconcile")
    public ResponseEntity<PaymentResponse> reconcilePayment(
            @PathVariable UUID paymentId,
            @RequestHeader("Authorization") String authorization
    ) {

        UUID userId = getAuthenticatedUserId();

        return ResponseEntity.ok(
                paymentService.reconcilePendingPayment(
                        userId,
                        paymentId,
                        authorization
                )
        );
    }
}