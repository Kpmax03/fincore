package com.ledger_service.service.impl;

import com.ledger_service.dto.responsedto.LedgerAccountResponse;
import com.ledger_service.entity.LedgerAccount;
import com.ledger_service.repository.LedgerAccountRepository;
import com.ledger_service.service.LedgerAccountService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Currency;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class LedgerAccountServiceImpl implements LedgerAccountService {

    private final LedgerAccountRepository ledgerAccountRepository;

    @Override
    @Transactional
    public LedgerAccountResponse createAccount(
            UUID walletId,
            UUID userId,
            String currency
    ) {

        if (ledgerAccountRepository.existsByWalletId(walletId)) {
            throw new IllegalStateException(
                    "Ledger account already exists for this wallet"
            );
        }

        String normalizedCurrency = currency.toUpperCase();

        try {
            Currency.getInstance(normalizedCurrency);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(
                    "Unsupported currency: " + normalizedCurrency
            );
        }

        LedgerAccount account = new LedgerAccount();
        account.setWalletId(walletId);
        account.setUserId(userId);
        account.setCurrency(normalizedCurrency);

        LedgerAccount savedAccount =
                ledgerAccountRepository.save(account);

        return toResponse(savedAccount);
    }

    @Override
    @Transactional(readOnly = true)
    public List<LedgerAccountResponse> getAccountsByUserId(UUID userId) {

        return ledgerAccountRepository.findAllByUserId(userId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public LedgerAccountResponse getAccountByWalletId(UUID walletId) {

        LedgerAccount account = ledgerAccountRepository
                .findByWalletId(walletId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Ledger account not found"
                ));

        return toResponse(account);
    }

    private LedgerAccountResponse toResponse(LedgerAccount account) {

        return new LedgerAccountResponse(
                account.getId(),
                account.getWalletId(),
                account.getUserId(),
                account.getCurrency(),
                account.getCreatedAt()
        );
    }
}