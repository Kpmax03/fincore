
package com.wallet_service.service.impl;

import com.wallet_service.dto.requestdto.CreateWalletRequest;
import com.wallet_service.dto.responsedto.WalletResponse;
import com.wallet_service.entity.Wallet;
import com.wallet_service.repository.WalletRepository;
import com.wallet_service.service.WalletService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Currency;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class WalletServiceImpl implements WalletService {

    private final WalletRepository walletRepository;

    public WalletServiceImpl(WalletRepository walletRepository) {
        this.walletRepository = walletRepository;
    }

    @Override
    @Transactional
    public WalletResponse createWallet(
            UUID userId,
            CreateWalletRequest request
    ) {

        String currencyCode = request.currency()
                .trim()
                .toUpperCase(Locale.ROOT);

        // Validate currency against supported ISO currency codes
        try {
            Currency.getInstance(currencyCode);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException(
                    "Unsupported currency: " + currencyCode
            );
        }

        // Check for an existing wallet
        if (walletRepository.existsByUserIdAndCurrency(
                userId, currencyCode)) {

            throw new IllegalStateException(
                    "Wallet already exists for this currency"
            );
        }

        Wallet wallet = new Wallet();
        wallet.setUserId(userId);
        wallet.setCurrency(currencyCode);

        Wallet savedWallet = walletRepository.save(wallet);

        return new WalletResponse(
                savedWallet.getId(),
                savedWallet.getUserId(),
                savedWallet.getCurrency(),
                savedWallet.getBalance(),
                savedWallet.getStatus(),
                savedWallet.getCreatedAt()
        );
    }
    @Override
    @Transactional(readOnly = true)
    public List<WalletResponse> getAllWallets(UUID userId) {

        List<Wallet> wallets = walletRepository.findAllByUserId(userId);

        return wallets.stream()
                .map(wallet -> new WalletResponse(
                        wallet.getId(),
                        wallet.getUserId(),
                        wallet.getCurrency(),
                        wallet.getBalance(),
                        wallet.getStatus(),
                        wallet.getCreatedAt()
                ))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public WalletResponse getWallet(UUID userId, UUID walletId) {

        Wallet wallet = walletRepository
                .findByIdAndUserId(walletId, userId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Wallet not found"
                        )
                );

        return new WalletResponse(
                wallet.getId(),
                wallet.getUserId(),
                wallet.getCurrency(),
                wallet.getBalance(),
                wallet.getStatus(),
                wallet.getCreatedAt()
        );
    }
}
