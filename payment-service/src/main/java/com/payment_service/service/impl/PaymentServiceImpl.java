package com.payment_service.service.impl;

import com.payment_service.client.LedgerClient;
import com.payment_service.client.WalletClient;
import com.payment_service.config.InternalServiceConfig;
import com.payment_service.dto.ledger.EntryType;
import com.payment_service.dto.ledger.requestdto.LedgerEntryRequest;
import com.payment_service.dto.ledger.requestdto.PostLedgerTransactionRequest;
import com.payment_service.dto.ledger.responsedto.LedgerAccountResponse;
import com.payment_service.dto.ledger.responsedto.LedgerTransactionStatusResponse;
import com.payment_service.dto.requestdto.CreatePaymentRequest;
import com.payment_service.dto.responsedto.PaymentResponse;
import com.payment_service.dto.responsedto.WalletResponse;
import com.payment_service.entity.Payment;
import com.payment_service.enums.PaymentStatus;
import com.payment_service.exception.PaymentProcessingException;
import com.payment_service.exception.ResourceNotFoundException;
import com.payment_service.exception.WalletValidationException;
import com.payment_service.repository.PaymentRepository;
import com.payment_service.service.PaymentService;

import feign.FeignException;
import jakarta.persistence.OptimisticLockException;
import lombok.RequiredArgsConstructor;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository paymentRepository;
    private final WalletClient walletClient;
    private final LedgerClient ledgerClient;
    private final InternalServiceConfig internalServiceConfig;

    @Override
    public PaymentResponse createPayment(
            UUID userId,
            String authorization,
            String idempotencyKey,
            CreatePaymentRequest request
    ) {

        validateIdempotencyKey(idempotencyKey);

        // 1. Check whether this request was already processed.
        var existingPayment = paymentRepository
                .findByUserIdAndIdempotencyKey(userId, idempotencyKey);

        if (existingPayment.isPresent()) {
            Payment existing = existingPayment.get();

            validateSameRequest(existing, request);

            return mapToResponse(existing);
        }

        // 2. Basic request validation.
        if (request.senderWalletId().equals(request.receiverWalletId())) {
            throw new WalletValidationException(
                    "Sender and receiver wallets cannot be the same"
            );
        }

        String currency = request.currency().toUpperCase(Locale.ROOT);

        // 3. Verify sender wallet ownership using the user's JWT.
        WalletResponse senderWallet;

        try {
            senderWallet = walletClient.getWallet(
                    request.senderWalletId(),
                    authorization
            );
        } catch (FeignException.Forbidden | FeignException.NotFound ex) {
            throw new WalletValidationException(
                    "Sender wallet does not exist or does not belong to you"
            );
        }

        if (!senderWallet.status().equalsIgnoreCase("ACTIVE")) {
            throw new WalletValidationException(
                    "Sender wallet is not active"
            );
        }

        // 4. Verify receiver wallet.
        WalletResponse receiverWallet;

        try {
            receiverWallet = walletClient.getWallet(
                    request.receiverWalletId(),
                    authorization
            );
        } catch (FeignException.Forbidden | FeignException.NotFound ex) {
            throw new WalletValidationException(
                    "Receiver wallet does not exist"
            );
        }

        if (!"ACTIVE".equalsIgnoreCase(receiverWallet.status())) {
            throw new WalletValidationException(
                    "Receiver wallet is not active"
            );
        }

        if (!receiverWallet.currency().equalsIgnoreCase(currency)) {
            throw new WalletValidationException(
                    "Receiver wallet currency does not match payment currency"
            );
        }

        // 5. Resolve both Ledger accounts.
        String serviceKey =
                internalServiceConfig.getLedgerInternalServiceKey();

        LedgerAccountResponse senderAccount =
                ledgerClient.getAccountByWalletId(
                        request.senderWalletId(),
                        authorization,
                        serviceKey
                );

        LedgerAccountResponse receiverAccount =
                ledgerClient.getAccountByWalletId(
                        request.receiverWalletId(),
                        authorization,
                        serviceKey
                );

        // 6. Verify sender account ownership.
        if (!senderAccount.userId().equals(userId)) {
            throw new WalletValidationException(
                    "Sender wallet ownership validation failed"
            );
        }

        // 7. Validate account states.
        if (!"ACTIVE".equalsIgnoreCase(senderAccount.status())
                || !"ACTIVE".equalsIgnoreCase(receiverAccount.status())) {

            throw new WalletValidationException(
                    "Both ledger accounts must be active"
            );
        }

        // 8. Validate currencies.
        if (!senderAccount.currency().equalsIgnoreCase(currency)
                || !receiverAccount.currency().equalsIgnoreCase(currency)) {

            throw new WalletValidationException(
                    "Payment currency must match both wallet currencies"
            );
        }

        // 9. Generate unique payment reference.
        String reference = "PAY-" + UUID.randomUUID();

        Payment payment = Payment.builder()
                .userId(userId)
                .idempotencyKey(idempotencyKey)
                .senderWalletId(request.senderWalletId())
                .receiverWalletId(request.receiverWalletId())
                .amount(request.amount())
                .currency(currency)
                .reference(reference)
                .status(PaymentStatus.PENDING)
                .receiverUserId(receiverAccount.userId())
                .build();

        try {
            payment = paymentRepository.saveAndFlush(payment);
        } catch (DataIntegrityViolationException exception) {

            Payment existing = paymentRepository
                    .findByUserIdAndIdempotencyKey(userId, idempotencyKey)
                    .orElseThrow(() -> exception);

            validateSameRequest(existing, request);

            return mapToResponse(existing);
        }

        // 10. Construct a single double-entry transaction.
        PostLedgerTransactionRequest ledgerRequest =
                new PostLedgerTransactionRequest(
                        reference,
                        "Payment between wallets",
                        List.of(
                                new LedgerEntryRequest(
                                        senderAccount.id(),
                                        EntryType.DEBIT,
                                        request.amount()
                                ),
                                new LedgerEntryRequest(
                                        receiverAccount.id(),
                                        EntryType.CREDIT,
                                        request.amount()
                                )
                        )
                );

        // 11. Post to Ledger.
        try {

            ledgerClient.postTransaction(
                    ledgerRequest,
                    authorization,
                    serviceKey
            );

            payment.setStatus(PaymentStatus.COMPLETED);
            payment.setFailureReason(null);

        } catch (FeignException ex) {

            if (isDefinitiveLedgerRejection(ex)) {
                payment.setStatus(PaymentStatus.FAILED);
                payment.setFailureReason(getLedgerFailureReason(ex));

                payment = savePaymentSafely(payment);
                return mapToResponse(payment);
            }

            // The Ledger outcome is uncertain.
            // Do not mark the payment FAILED because Ledger may have committed it.
            payment.setFailureReason(
                    "Ledger processing outcome requires reconciliation"
            );

            paymentRepository.save(payment);

            throw new PaymentProcessingException(
                    "Payment processing outcome is uncertain. "
                            + "Check the payment status before retrying."
            );
        }

        payment = savePaymentSafely(payment);
        return mapToResponse(payment);
    }

    @Override
    public PaymentResponse getPayment(UUID userId, UUID paymentId) {

        Payment payment = paymentRepository
                .findByIdAndUserIdOrIdAndReceiverUserId(
                        paymentId,
                        userId,
                        paymentId,
                        userId
                )
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Payment not found"
                ));

        return mapToResponse(payment);
    }

    @Override
    public Page<PaymentResponse> getPaymentHistory(
            UUID userId,
            Pageable pageable
    ) {
        return paymentRepository
                .findAllByUserIdOrReceiverUserId(
                        userId,
                        userId,
                        pageable
                )
                .map(this::mapToResponse);
    }

    @Override
    public PaymentResponse retryPendingPayment(
            UUID userId,
            UUID paymentId,
            String authorization
    ) {

        Payment payment = paymentRepository
                .findByIdAndUserId(paymentId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Payment not found"
                ));

        if (payment.getStatus() == PaymentStatus.COMPLETED) {
            return mapToResponse(payment);
        }

        if (payment.getStatus() != PaymentStatus.PENDING) {
            throw new IllegalStateException(
                    "Only pending payments can be retried"
            );
        }

        String serviceKey =
                internalServiceConfig.getLedgerInternalServiceKey();

        WalletResponse senderWallet = walletClient.getWallet(
                payment.getSenderWalletId(),
                authorization
        );

        if (!"ACTIVE".equalsIgnoreCase(senderWallet.status())) {
            throw new WalletValidationException(
                    "Sender wallet is not active"
            );
        }

        LedgerAccountResponse senderAccount =
                ledgerClient.getAccountByWalletId(
                        payment.getSenderWalletId(),
                        authorization,
                        serviceKey
                );

        LedgerAccountResponse receiverAccount =
                ledgerClient.getAccountByWalletId(
                        payment.getReceiverWalletId(),
                        authorization,
                        serviceKey
                );

        if (!senderAccount.userId().equals(userId)) {
            throw new WalletValidationException(
                    "Sender account ownership validation failed"
            );
        }

        if (!senderAccount.status().equalsIgnoreCase("ACTIVE")
                || !receiverAccount.status().equalsIgnoreCase("ACTIVE")) {
            throw new WalletValidationException(
                    "Both ledger accounts must be active"
            );
        }

        if (!senderAccount.currency().equalsIgnoreCase(payment.getCurrency())
                || !receiverAccount.currency().equalsIgnoreCase(payment.getCurrency())) {
            throw new WalletValidationException(
                    "Ledger account currency does not match payment currency"
            );
        }

        PostLedgerTransactionRequest ledgerRequest =
                new PostLedgerTransactionRequest(
                        payment.getReference(),
                        "Payment between wallets",
                        List.of(
                                new LedgerEntryRequest(
                                        senderAccount.id(),
                                        EntryType.DEBIT,
                                        payment.getAmount()
                                ),
                                new LedgerEntryRequest(
                                        receiverAccount.id(),
                                        EntryType.CREDIT,
                                        payment.getAmount()
                                )
                        )
                );

        try {

            ledgerClient.postTransaction(
                    ledgerRequest,
                    authorization,
                    serviceKey
            );

            payment.setStatus(PaymentStatus.COMPLETED);
            payment.setFailureReason(null);

        } catch (FeignException ex) {

            if (isDefinitiveLedgerRejection(ex)) {
                payment.setStatus(PaymentStatus.FAILED);
                payment.setFailureReason(getLedgerFailureReason(ex));

                payment = savePaymentSafely(payment);
                return mapToResponse(payment);
            }

            payment.setFailureReason(
                    "Ledger processing outcome requires reconciliation"
            );

            paymentRepository.save(payment);

            throw new PaymentProcessingException(
                    "Payment is still pending. Retry or reconcile later."
            );
        }

        payment = savePaymentSafely(payment);
        return mapToResponse(payment);
    }

    @Override
    public PaymentResponse reconcilePendingPayment(
            UUID userId,
            UUID paymentId,
            String authorization
    ) {

        Payment payment = paymentRepository
                .findByIdAndUserId(paymentId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Payment not found"
                ));

        if (payment.getStatus() == PaymentStatus.COMPLETED) {
            return mapToResponse(payment);
        }

        if (payment.getStatus() != PaymentStatus.PENDING) {
            throw new IllegalStateException(
                    "Only pending payments can be reconciled"
            );
        }

        try {
            LedgerTransactionStatusResponse transaction =
                    ledgerClient.getTransactionByReference(
                            payment.getReference(),
                            authorization
                    );

            if ("POSTED".equalsIgnoreCase(transaction.status())) {
                payment.setStatus(PaymentStatus.COMPLETED);
                payment.setFailureReason(null);

                payment = savePaymentSafely(payment);
                return mapToResponse(payment);
            }

            if ("REVERSED".equalsIgnoreCase(transaction.status())) {
                payment.setStatus(PaymentStatus.FAILED);
                payment.setFailureReason(
                        "Ledger transaction was reversed"
                );

                payment = savePaymentSafely(payment);
                return mapToResponse(payment);
            }

            throw new PaymentProcessingException(
                    "Ledger transaction is still pending. Reconciliation is required."
            );

        } catch (FeignException.NotFound exception) {

            // Ledger has no visible transaction for this reference.
            // Retry using the original reference and same request payload.
            return retryPendingPayment(
                    userId,
                    paymentId,
                    authorization
            );

        } catch (FeignException exception) {

            throw new PaymentProcessingException(
                    "Unable to verify the Ledger transaction. "
                            + "Payment remains pending."
            );
        }
    }

    private void validateIdempotencyKey(String key) {

        if (key == null || key.isBlank() || key.length() > 100) {
            throw new IllegalArgumentException(
                    "A valid Idempotency-Key header is required"
            );
        }
    }

    private void validateSameRequest(
            Payment existing,
            CreatePaymentRequest request
    ) {

        boolean sameRequest =
                existing.getSenderWalletId().equals(request.senderWalletId())
                        && existing.getReceiverWalletId().equals(request.receiverWalletId())
                        && existing.getAmount().compareTo(request.amount()) == 0
                        && existing.getCurrency().equalsIgnoreCase(request.currency());

        if (!sameRequest) {
            throw new IllegalArgumentException(
                    "Idempotency key has already been used with a different request"
            );
        }
    }

    private PaymentResponse mapToResponse(Payment payment) {

        return new PaymentResponse(
                payment.getId(),
                payment.getSenderWalletId(),
                payment.getReceiverWalletId(),
                payment.getAmount(),
                payment.getCurrency(),
                payment.getStatus(),
                payment.getReference(),
                payment.getFailureReason(),
                payment.getCreatedAt(),
                payment.getUpdatedAt()
        );
    }
    private Payment savePaymentSafely(Payment payment) {
        try {
            return paymentRepository.saveAndFlush(payment);
        } catch (OptimisticLockingFailureException | OptimisticLockException exception) {
            throw new PaymentProcessingException(
                    "Payment was modified by another request. "
                            + "Fetch the latest payment status before retrying."
            );
        }
    }
    private boolean isDefinitiveLedgerRejection(FeignException exception) {

        int status = exception.status();

        return status == 400
                || status == 403
                || status == 404
                || status == 409;
    }

    private String getLedgerFailureReason(FeignException exception) {

        String responseBody = exception.contentUTF8();

        if (responseBody != null && !responseBody.isBlank()) {
            return responseBody;
        }

        return "Ledger rejected the payment with HTTP status "
                + exception.status();
    }
}