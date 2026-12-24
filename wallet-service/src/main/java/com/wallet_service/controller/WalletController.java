
package com.wallet_service.controller;

import com.wallet_service.dto.requestdto.CreateWalletRequest;
import com.wallet_service.dto.responsedto.WalletResponse;
import com.wallet_service.service.WalletService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/wallets")
public class WalletController {

    private final WalletService walletService;

    public WalletController(WalletService walletService) {
        this.walletService = walletService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public WalletResponse createWallet(
            @AuthenticationPrincipal UUID userId,
            @Valid @RequestBody CreateWalletRequest request
    ) {

        return walletService.createWallet(userId, request);
    }
}
