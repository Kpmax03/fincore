package com.wallet_service.client;

import com.wallet_service.config.FeignClientConfig;
import com.wallet_service.dto.requestdto.CreateLedgerAccountRequest;
import com.wallet_service.dto.requestdto.FundLedgerAccountRequest;
import com.wallet_service.dto.responsedto.LedgerTransactionResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(
        name = "ledger-service"
)
public interface LedgerServiceClient {

    @PostMapping("/api/v1/ledger/accounts")
    void createLedgerAccount(
            @RequestBody CreateLedgerAccountRequest request,
            @RequestHeader("Authorization") String authorization,
            @RequestHeader("X-Internal-Service-Key") String serviceKey
    );

    @PatchMapping("/api/v1/ledger/accounts/{walletId}/status")
    void updateLedgerAccountStatus(
            @PathVariable("walletId") java.util.UUID walletId,
            @RequestBody String status,
            @RequestHeader("Authorization") String authorization,
            @RequestHeader("X-Internal-Service-Key") String serviceKey
    );
    @PostMapping("/api/v1/ledger/transactions/internal/funding")
    LedgerTransactionResponse fundLedgerAccount(
            @RequestBody FundLedgerAccountRequest request,
            @RequestHeader("Authorization") String authorization,
            @RequestHeader("X-Internal-Service-Key") String serviceKey
    );
}
