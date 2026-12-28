
package com.wallet_service.service.impl;

import com.wallet_service.client.LedgerServiceClient;
import com.wallet_service.dto.requestdto.CreateLedgerAccountRequest;
import com.wallet_service.dto.requestdto.CreateWalletRequest;
import com.wallet_service.dto.responsedto.WalletResponse;
import com.wallet_service.entity.Wallet;
import com.wallet_service.enums.WalletStatus;
import com.wallet_service.exception.InvalidCurrencyException;
import com.wallet_service.exception.WalletNotFoundException;
import com.wallet_service.repository.WalletRepository;
import com.wallet_service.service.WalletService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Value;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class WalletServiceImpl implements WalletService {

    private final WalletRepository walletRepository;

    private final LedgerServiceClient ledgerServiceClient;

    private final String ledgerInternalServiceKey;

    public WalletServiceImpl(
            WalletRepository walletRepository,
            LedgerServiceClient ledgerServiceClient,
            @Value("${ledger.internal-service-key}") String ledgerInternalServiceKey
    ) {
        this.walletRepository = walletRepository;
        this.ledgerServiceClient = ledgerServiceClient;
        this.ledgerInternalServiceKey = ledgerInternalServiceKey;
    }

    @Override
    @Transactional
    public WalletResponse createWallet(
            UUID userId,
            CreateWalletRequest request,
            String authorization
    ) {

        String currencyCode = request.currency()
                .trim()
                .toUpperCase(Locale.ROOT);

        // Validate currency against supported ISO currency codes
        try {
            Currency.getInstance(currencyCode);
        } catch (IllegalArgumentException ex) {
            throw new InvalidCurrencyException(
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

        ledgerServiceClient.createLedgerAccount(
                new CreateLedgerAccountRequest(
                        savedWallet.getId(),
                        savedWallet.getCurrency()
                ),
                authorization,
                ledgerInternalServiceKey
        );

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
                        new WalletNotFoundException("Wallet not found")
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
    @Override
    @Transactional
    public WalletResponse freezeWallet(UUID userId, UUID walletId, String authorization) {

        Wallet wallet = getOwnedWallet(userId, walletId);

        if (wallet.getStatus() != WalletStatus.ACTIVE) {
            throw new IllegalStateException(
                    "Only active wallets can be frozen"
            );
        }

        wallet.setStatus(WalletStatus.FROZEN);
        Wallet saved = walletRepository.save(wallet);
        ledgerServiceClient.updateLedgerAccountStatus(walletId, "FROZEN", authorization, ledgerInternalServiceKey);
        return toWalletResponse(saved);
    }

    @Override
    @Transactional
    public WalletResponse unfreezeWallet(UUID userId, UUID walletId, String authorization) {

        Wallet wallet = getOwnedWallet(userId, walletId);

        if (wallet.getStatus() != WalletStatus.FROZEN) {
            throw new IllegalStateException(
                    "Only frozen wallets can be unfrozen"
            );
        }

        wallet.setStatus(WalletStatus.ACTIVE);
        Wallet saved = walletRepository.save(wallet);
        ledgerServiceClient.updateLedgerAccountStatus(walletId, "ACTIVE", authorization, ledgerInternalServiceKey);
        return toWalletResponse(saved);
    }

    @Override
    @Transactional
    public WalletResponse closeWallet(UUID userId, UUID walletId, String authorization) {

        Wallet wallet = getOwnedWallet(userId, walletId);

        if (wallet.getStatus() == WalletStatus.CLOSED) {
            throw new IllegalStateException("Wallet is already closed");
        }

        if (wallet.getBalance().compareTo(BigDecimal.ZERO) != 0) {
            throw new IllegalStateException(
                    "Wallet must have zero balance before closing"
            );
        }

        wallet.setStatus(WalletStatus.CLOSED);
        Wallet saved = walletRepository.save(wallet);
        ledgerServiceClient.updateLedgerAccountStatus(walletId, "CLOSED", authorization, ledgerInternalServiceKey);
        return toWalletResponse(saved);
    }

    private Wallet getOwnedWallet(UUID userId, UUID walletId) {

        return walletRepository.findByIdAndUserId(walletId, userId)
                .orElseThrow(() ->
                        new WalletNotFoundException("Wallet not found")
                );
    }

    private WalletResponse toWalletResponse(Wallet wallet) {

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
