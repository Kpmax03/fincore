package com.payment_service.client;

import com.payment_service.dto.responsedto.WalletResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;

import java.util.UUID;

@FeignClient(name = "WALLET-SERVICE")
public interface WalletClient {

    @GetMapping("/api/v1/wallets/{walletId}")
    WalletResponse getWallet(
            @PathVariable UUID walletId,
            @RequestHeader("Authorization") String authorization
    );
}
