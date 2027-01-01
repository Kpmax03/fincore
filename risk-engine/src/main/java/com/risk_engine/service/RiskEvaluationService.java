package com.risk_engine.service;

import com.risk_engine.model.RiskDecision;
import com.risk_engine.dto.requestdto.RiskAssessmentRequest;
import com.risk_engine.dto.responsedto.RiskAssessmentResponse;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class RiskEvaluationService {

    private static final BigDecimal LARGE_PAYMENT_THRESHOLD =
            new BigDecimal("10000");

    public RiskAssessmentResponse evaluate(
            RiskAssessmentRequest request
    ) {

        validateRequest(request);

        int score = 0;
        List<String> reasons = new ArrayList<>();

        // Rule 1: Large payment
        if (request.amount().compareTo(
                LARGE_PAYMENT_THRESHOLD
        ) > 0) {

            score += 25;
            reasons.add("Large payment amount");
        }

        // Rule 2: High transaction velocity
        if (request.recentTransactionCount() > 10) {

            score += 30;
            reasons.add("High transaction velocity");
        }

        // Rule 3: New recipient
        if (request.newRecipient()) {

            score += 15;
            reasons.add("First payment to this recipient");
        }

        // Rule 4: Multiple failed attempts
        if (request.failedAttempts() >= 3) {

            score += 20;
            reasons.add("Multiple recent failed attempts");
        }

        // Rule 5: Flagged sender
        if (request.senderFlagged()) {

            score += 30;
            reasons.add("Sender account is flagged");
        }

        RiskDecision decision = determineDecision(score);

        if (reasons.isEmpty()) {
            reasons.add("No risk indicators detected");
        }

        return new RiskAssessmentResponse(
                request.paymentId(),
                score,
                decision,
                reasons
        );
    }

    private RiskDecision determineDecision(int score) {

        if (score >= 60) {
            return RiskDecision.REJECT;
        }

        if (score >= 30) {
            return RiskDecision.REVIEW;
        }

        return RiskDecision.APPROVE;
    }

    private void validateRequest(
            RiskAssessmentRequest request
    ) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Risk assessment request is required"
            );
        }

        if (request.paymentId() == null
                || request.senderWalletId() == null
                || request.receiverWalletId() == null) {

            throw new IllegalArgumentException(
                    "Payment and wallet IDs are required"
            );
        }

        if (request.senderWalletId().equals(
                request.receiverWalletId()
        )) {
            throw new IllegalArgumentException(
                    "Sender and receiver wallets cannot be the same"
            );
        }

        if (request.amount() == null
                || request.amount().compareTo(BigDecimal.ZERO) <= 0) {

            throw new IllegalArgumentException(
                    "Payment amount must be greater than zero"
            );
        }

        if (request.currency() == null
                || !request.currency().matches("[A-Za-z]{3}")) {

            throw new IllegalArgumentException(
                    "A valid three-letter currency is required"
            );
        }

        if (request.recentTransactionCount() < 0
                || request.failedAttempts() < 0) {

            throw new IllegalArgumentException(
                    "Transaction counts cannot be negative"
            );
        }
    }
}

