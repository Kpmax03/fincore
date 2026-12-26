package com.ledger_service.service.impl;

import com.ledger_service.dto.responsedto.LedgerAccountBalanceResponse;
import com.ledger_service.dto.responsedto.LedgerAccountResponse;
import com.ledger_service.dto.responsedto.LedgerEntryResponse;
import com.ledger_service.entity.LedgerAccount;
import com.ledger_service.repository.LedgerAccountRepository;
import com.ledger_service.repository.LedgerEntryRepository;
import com.ledger_service.service.LedgerAccountService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class LedgerAccountServiceImpl implements LedgerAccountService {

    private final LedgerAccountRepository ledgerAccountRepository;

    private final LedgerEntryRepository ledgerEntryRepository;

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
    @Override
    @Transactional(readOnly = true)
    public LedgerAccountBalanceResponse getAccountBalance(
            UUID walletId,
            UUID userId
    ) {

        LedgerAccount account = ledgerAccountRepository
                .findByWalletIdAndUserId(walletId, userId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Ledger account not found"
                ));

        BigDecimal balance = ledgerEntryRepository
                .calculateAccountBalance(account.getId());

        return new LedgerAccountBalanceResponse(
                account.getId(),
                account.getWalletId(),
                account.getCurrency(),
                balance
        );
    }
    @Override
    @Transactional(readOnly = true)
    public Page<LedgerEntryResponse> getAccountTransactionHistory(
            UUID walletId,
            UUID userId,
            Pageable pageable
    ) {

        LedgerAccount account = ledgerAccountRepository
                .findByWalletIdAndUserId(walletId, userId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Ledger account not found"
                ));

        return ledgerEntryRepository
                .findAllByAccountIdOrderByCreatedAtDesc(
                        account.getId(),
                        pageable
                )
                .map(entry -> new LedgerEntryResponse(
                        entry.getId(),
                        entry.getAccountId(),
                        entry.getEntryType(),
                        entry.getAmount(),
                        entry.getCurrency(),
                        entry.getCreatedAt()
                ));
    }
}