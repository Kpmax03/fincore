package com.payment_service.client;

import com.payment_service.dto.ledger.requestdto.PostLedgerTransactionRequest;
import com.payment_service.dto.ledger.responsedto.LedgerAccountResponse;
import com.payment_service.dto.ledger.responsedto.LedgerTransactionStatusResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@FeignClient(name = "LEDGER-SERVICE")
public interface LedgerClient {

    @GetMapping("/api/v1/ledger/accounts/internal/accounts/wallet/{walletId}")
    LedgerAccountResponse getAccountByWalletId(
            @PathVariable UUID walletId,
            @RequestHeader("Authorization") String authorization,
            @RequestHeader("X-Internal-Service-Key") String serviceKey
    );

    @PostMapping("/api/v1/ledger/transactions")
    Object postTransaction(
            @RequestBody PostLedgerTransactionRequest request,
            @RequestHeader("Authorization") String authorization,
            @RequestHeader("X-Internal-Service-Key") String serviceKey
    );

    @GetMapping("/api/v1/ledger/transactions/{reference}")
    LedgerTransactionStatusResponse getTransactionByReference(
            @PathVariable String reference,
            @RequestHeader("Authorization") String authorization
    );
}