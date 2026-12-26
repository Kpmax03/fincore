package com.wallet_service.client;

import com.wallet_service.config.FeignClientConfig;
import com.wallet_service.dto.requestdto.CreateLedgerAccountRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(
        name = "ledger-service",
        configuration = FeignClientConfig.class
)
public interface LedgerServiceClient {

    @PostMapping("/api/v1/ledger/accounts")
    void createLedgerAccount(
            @RequestBody CreateLedgerAccountRequest request,
            @RequestHeader("Authorization") String authorization
    );
}