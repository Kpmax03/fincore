package com.ledger_service.controller;

import com.ledger_service.dto.requestdto.FundLedgerAccountRequest;
import com.ledger_service.dto.requestdto.PostLedgerTransactionRequest;
import com.ledger_service.dto.requestdto.ReverseLedgerTransactionRequest;
import com.ledger_service.dto.responsedto.LedgerTransactionResponse;
import com.ledger_service.exception.TrustedServiceRequiredException;
import com.ledger_service.security.InternalServiceKeyValidator;
import com.ledger_service.service.LedgerTransactionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/ledger/transactions")
@RequiredArgsConstructor
public class LedgerTransactionController {

    private final LedgerTransactionService ledgerTransactionService;
    private final InternalServiceKeyValidator internalServiceKeyValidator;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LedgerTransactionResponse postTransaction(
            @RequestHeader(value = "X-Internal-Service-Key", required = false)
            String serviceKey,
            @Valid @RequestBody PostLedgerTransactionRequest request
    ) {
        if (!internalServiceKeyValidator.isValid(serviceKey)) {
            throw new TrustedServiceRequiredException(
                    "Trusted service credentials are required"
            );
        }

        return ledgerTransactionService.postTransaction(request);
    }

    @PostMapping("/{reference}/reversals")
    @ResponseStatus(HttpStatus.CREATED)
    public LedgerTransactionResponse reverseTransaction(
            @PathVariable String reference,
            @RequestHeader(value = "X-Internal-Service-Key", required = false) String serviceKey,
            @Valid @RequestBody ReverseLedgerTransactionRequest request
    ) {
        if (!internalServiceKeyValidator.isValid(serviceKey)) {
            throw new TrustedServiceRequiredException("Trusted service credentials are required");
        }
        return ledgerTransactionService.reverseTransaction(reference, request);
    }

    @GetMapping("/{reference}")
    public LedgerTransactionResponse getTransaction(
            @PathVariable String reference,
            @AuthenticationPrincipal UUID userId
    ) {
        return ledgerTransactionService.getTransactionByReference(reference, userId);
    }

    @PostMapping("/internal/funding")
    @ResponseStatus(HttpStatus.CREATED)
    public LedgerTransactionResponse fundAccount(
            @RequestHeader(
                    value = "X-Internal-Service-Key",
                    required = false
            )
            String serviceKey,

            @Valid @RequestBody FundLedgerAccountRequest request
    ) {

        if (!internalServiceKeyValidator.isValid(serviceKey)) {
            throw new TrustedServiceRequiredException(
                    "Trusted service credentials are required"
            );
        }

        return ledgerTransactionService.fundAccount(request);
    }
}
