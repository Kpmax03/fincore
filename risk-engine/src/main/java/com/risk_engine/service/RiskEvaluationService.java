package com.risk_engine.service;

import com.risk_engine.model.RiskDecision;
import com.risk_engine.dto.requestdto.RiskAssessmentRequest;
import com.risk_engine.dto.responsedto.RiskAssessmentResponse;
import com.risk_engine.model.RiskRuleResult;
import com.risk_engine.rules.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import java.util.ArrayList;
import java.util.List;

public class RiskEvaluationService {

    private final List<RiskRule> rules = List.of(
            new LargePaymentRule(),
            new HighTransactionVelocityRule(),
            new NewRecipientRule(),
            new FailedAttemptsRule(),
            new FlaggedSenderRule()
    );

    public RiskAssessmentResponse assessRisk(RiskAssessmentRequest request) {

        validateRequest(request);

        int totalScore = 0;
        List<String> reasons = new ArrayList<>();

        for (RiskRule rule : rules) {

            RiskRuleResult result = rule.evaluate(request);

            totalScore += result.score();

            if (result.reason() != null) {
                reasons.add(result.reason());
            }
        }

        RiskDecision decision = determineDecision(totalScore);

        return new RiskAssessmentResponse(
                request.paymentId(),
                totalScore,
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

    private void validateRequest(RiskAssessmentRequest request) {

        if (request == null) {
            throw new IllegalArgumentException("Request cannot be null");
        }

        if (request.paymentId() == null
                || request.senderWalletId() == null
                || request.receiverWalletId() == null) {
            throw new IllegalArgumentException("Payment and wallet IDs are required");
        }

        if (request.senderWalletId().equals(request.receiverWalletId())) {
            throw new IllegalArgumentException("Sender and receiver cannot be the same");
        }

        if (request.amount() == null || request.amount().signum() <= 0) {
            throw new IllegalArgumentException("Amount must be positive");
        }

        if (request.currency() == null
                || !request.currency().matches("[A-Za-z]{3}")) {
            throw new IllegalArgumentException("Currency must be a valid 3-letter code");
        }

        if (request.recentTransactionCount() < 0 || request.failedAttempts() < 0) {
            throw new IllegalArgumentException("Transaction counts cannot be negative");
        }
    }
}

