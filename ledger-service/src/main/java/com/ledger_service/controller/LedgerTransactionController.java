package com.ledger_service.controller;

import com.ledger_service.dto.requestdto.PostLedgerTransactionRequest;
import com.ledger_service.dto.responsedto.LedgerTransactionResponse;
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

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LedgerTransactionResponse postTransaction(
            @Valid @RequestBody PostLedgerTransactionRequest request
    ) {
        return ledgerTransactionService.postTransaction(request);
    }

    @GetMapping("/{reference}")
    public LedgerTransactionResponse getTransaction(
            @PathVariable String reference,
            @AuthenticationPrincipal UUID userId
    ) {
        return ledgerTransactionService.getTransactionByReference(reference, userId);
    }
}