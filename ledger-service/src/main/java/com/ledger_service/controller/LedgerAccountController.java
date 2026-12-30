package com.ledger_service.controller;

import com.ledger_service.dto.requestdto.CreateLedgerAccountRequest;
import com.ledger_service.dto.responsedto.LedgerAccountBalanceResponse;
import com.ledger_service.dto.responsedto.LedgerAccountResponse;
import com.ledger_service.dto.responsedto.LedgerEntryResponse;
import com.ledger_service.exception.TrustedServiceRequiredException;
import com.ledger_service.enums.LedgerAccountStatus;
import com.ledger_service.security.InternalServiceKeyValidator;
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
    private final InternalServiceKeyValidator internalServiceKeyValidator;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LedgerAccountResponse createAccount(
            @AuthenticationPrincipal UUID userId,
            @RequestHeader(value = "X-Internal-Service-Key", required = false)
            String serviceKey,
            @Valid @RequestBody CreateLedgerAccountRequest request
    ) {
        if (!internalServiceKeyValidator.isValid(serviceKey)) {
            throw new TrustedServiceRequiredException(
                    "Trusted service credentials are required"
            );
        }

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

    @PatchMapping("/{walletId}/status")
    public LedgerAccountResponse updateAccountStatus(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID walletId,
            @RequestHeader(value = "X-Internal-Service-Key", required = false) String serviceKey,
            @RequestBody LedgerAccountStatus status
    ) {
        if (!internalServiceKeyValidator.isValid(serviceKey)) {
            throw new TrustedServiceRequiredException("Trusted service credentials are required");
        }
        return ledgerAccountService.updateAccountStatus(walletId, userId, status);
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
            @PageableDefault(size = 20, sort = {"createdAt", "id"}, direction = Sort.Direction.DESC)
            Pageable pageable
    ) {
        return ledgerAccountService.getAccountTransactionHistory(
                walletId,
                userId,
                pageable
        );
    }
    @GetMapping("/internal/accounts/wallet/{walletId}")
    public LedgerAccountResponse getAccountByWalletId(
            @PathVariable UUID walletId,
            @RequestHeader(value = "X-Internal-Service-Key", required = false)
            String serviceKey
    ) {
        if (!internalServiceKeyValidator.isValid(serviceKey)) {
            throw new TrustedServiceRequiredException(
                    "Trusted service credentials are required"
            );
        }

        return ledgerAccountService.getAccountByWalletId(walletId);
    }
}
