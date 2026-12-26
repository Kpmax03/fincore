package com.ledger_service.controller;

import com.ledger_service.dto.requestdto.CreateLedgerAccountRequest;
import com.ledger_service.dto.responsedto.LedgerAccountBalanceResponse;
import com.ledger_service.dto.responsedto.LedgerAccountResponse;
import com.ledger_service.dto.responsedto.LedgerEntryResponse;
import com.ledger_service.service.LedgerAccountService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/ledger/accounts")
@RequiredArgsConstructor
public class LedgerAccountController {

    private final LedgerAccountService ledgerAccountService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LedgerAccountResponse createAccount(
            @AuthenticationPrincipal UUID userId,
            @Valid @RequestBody CreateLedgerAccountRequest request
    ) {
        return ledgerAccountService.createAccount(
                request.walletId(),
                userId,
                request.currency()
        );
    }

    @GetMapping
    public List<LedgerAccountResponse> getAccounts(
            @AuthenticationPrincipal UUID userId
    ) {
        return ledgerAccountService.getAccountsByUserId(userId);
    }
    @GetMapping("/{walletId}/balance")
    public LedgerAccountBalanceResponse getAccountBalance(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID walletId
    ) {
        return ledgerAccountService.getAccountBalance(
                walletId,
                userId
        );
    }
    @GetMapping("/{walletId}/transactions")
    public Page<LedgerEntryResponse> getAccountTransactionHistory(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID walletId,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC)
            Pageable pageable
    ) {
        return ledgerAccountService.getAccountTransactionHistory(
                walletId,
                userId,
                pageable
        );
    }
}