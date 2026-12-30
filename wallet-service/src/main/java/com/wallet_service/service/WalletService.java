
package com.wallet_service.service;

import com.wallet_service.dto.requestdto.CreateWalletRequest;
import com.wallet_service.dto.requestdto.FundWalletRequest;
import com.wallet_service.dto.responsedto.WalletFundingResponse;
import com.wallet_service.dto.responsedto.WalletResponse;

import java.util.List;
import java.util.UUID;

public interface WalletService {

    WalletResponse createWallet(
            UUID userId,
            CreateWalletRequest request,
            String authorization
    );
    List<WalletResponse> getAllWallets(UUID userId);

    WalletResponse getWallet(UUID userId, UUID walletId);

    WalletResponse freezeWallet(UUID userId, UUID walletId, String authorization);

    WalletResponse unfreezeWallet(UUID userId, UUID walletId, String authorization);

    WalletResponse closeWallet(UUID userId, UUID walletId, String authorization);

    WalletFundingResponse fundWallet(
            UUID userId,
            UUID walletId,
            String idempotencyKey,
            FundWalletRequest request,
            String authorization
    );
}
