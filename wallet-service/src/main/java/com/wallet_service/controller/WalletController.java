
package com.wallet_service.controller;

import com.wallet_service.dto.requestdto.CreateWalletRequest;
import com.wallet_service.dto.requestdto.FundWalletRequest;
import com.wallet_service.dto.responsedto.WalletFundingResponse;
import com.wallet_service.dto.responsedto.WalletResponse;
import com.wallet_service.service.WalletService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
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
            @RequestHeader("Authorization") String authorization,
            @Valid @RequestBody CreateWalletRequest request
    ) {
        return walletService.createWallet(
                userId,
                request,
                authorization
        );
    }

    @GetMapping
    public ResponseEntity<List<WalletResponse>> getAllWallets(
            @AuthenticationPrincipal UUID userId
    ) {
        return ResponseEntity.ok(
                walletService.getAllWallets(userId)
        );
    }
    @GetMapping("/{walletId}")
    public ResponseEntity<WalletResponse> getWallet(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID walletId
    ) {
        return ResponseEntity.ok(
                walletService.getWallet(userId, walletId)
        );
    }
    @PatchMapping("/{walletId}/freeze")
    public ResponseEntity<WalletResponse> freezeWallet(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID walletId,
            @RequestHeader("Authorization") String authorization
    ) {
        return ResponseEntity.ok(
                walletService.freezeWallet(userId, walletId, authorization)
        );
    }

    @PatchMapping("/{walletId}/unfreeze")
    public ResponseEntity<WalletResponse> unfreezeWallet(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID walletId,
            @RequestHeader("Authorization") String authorization
    ) {
        return ResponseEntity.ok(
                walletService.unfreezeWallet(userId, walletId, authorization)
        );
    }

    @DeleteMapping("/{walletId}")
    public ResponseEntity<WalletResponse> closeWallet(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID walletId,
            @RequestHeader("Authorization") String authorization
    ) {
        return ResponseEntity.ok(
                walletService.closeWallet(userId, walletId, authorization)
        );
    }
    @PostMapping("/{walletId}/fund")
    @ResponseStatus(HttpStatus.CREATED)
    public WalletFundingResponse fundWallet(
            @AuthenticationPrincipal UUID userId,

            @PathVariable UUID walletId,

            @RequestHeader("Authorization") String authorization,

            @RequestHeader("Idempotency-Key") String idempotencyKey,

            @Valid @RequestBody FundWalletRequest request
    ) {

        return walletService.fundWallet(
                userId,
                walletId,
                idempotencyKey,
                request,
                authorization
        );
    }
}
