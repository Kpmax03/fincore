package com.ledger_service.service.impl;

import com.ledger_service.dto.responsedto.LedgerAccountBalanceResponse;
import com.ledger_service.dto.responsedto.LedgerAccountResponse;
import com.ledger_service.dto.responsedto.LedgerEntryResponse;
import com.ledger_service.entity.LedgerAccount;
import com.ledger_service.enums.LedgerAccountStatus;
import com.ledger_service.enums.LedgerAccountType;
import com.ledger_service.exception.DuplicateLedgerAccountException;
import com.ledger_service.exception.ResourceNotFoundException;
import com.ledger_service.repository.LedgerAccountRepository;
import com.ledger_service.repository.LedgerEntryRepository;
import com.ledger_service.service.LedgerAccountService;
import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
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
            throw new DuplicateLedgerAccountException(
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
        account.setAccountType(LedgerAccountType.CUSTOMER);

        LedgerAccount savedAccount;
        try {
            // Flush here so a concurrent request that won the unique
            // wallet_id constraint is reported as the same domain conflict.
            savedAccount = ledgerAccountRepository.saveAndFlush(account);
        } catch (DataIntegrityViolationException exception) {
            if (isWalletUniqueConstraintViolation(exception)) {
                throw new DuplicateLedgerAccountException(
                        "Ledger account already exists for this wallet",
                        exception
                );
            }
            throw exception;
        }

        return toResponse(savedAccount);
    }

    private boolean isWalletUniqueConstraintViolation(Throwable exception) {
        Throwable current = exception;
        while (current != null) {
            if (current instanceof ConstraintViolationException constraintViolation) {
                return "uk_ledger_wallet".equalsIgnoreCase(
                        constraintViolation.getConstraintName()
                );
            }
            current = current.getCause();
        }
        return false;
    }

    @Override
    @Transactional(readOnly = true)
    public List<LedgerAccountResponse> getAccountsByUserId(UUID userId) {

        return ledgerAccountRepository
                .findAllByUserIdAndAccountType(
                        userId,
                        LedgerAccountType.CUSTOMER
                )
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public LedgerAccountResponse getAccountByWalletId(UUID walletId) {

        LedgerAccount account = ledgerAccountRepository
                .findByWalletId(walletId)
                .orElseThrow(() -> new ResourceNotFoundException("Ledger account not found"));

        return toResponse(account);
    }

    @Override
    @Transactional
    public LedgerAccountResponse updateAccountStatus(UUID walletId, UUID userId, LedgerAccountStatus status) {
        LedgerAccount account = ledgerAccountRepository.findByWalletIdAndUserId(walletId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Ledger account not found"));
        if (account.getStatus() == LedgerAccountStatus.CLOSED && status != LedgerAccountStatus.CLOSED) {
            throw new IllegalStateException("A closed ledger account cannot be reopened");
        }
        if (status == LedgerAccountStatus.CLOSED
                && ledgerEntryRepository.calculateAccountBalance(account.getId()).compareTo(BigDecimal.ZERO) != 0) {
            throw new IllegalStateException("Ledger account must have a zero balance before closing");
        }
        account.setStatus(status);
        return toResponse(ledgerAccountRepository.save(account));
    }
    @Override
    @Transactional
    public LedgerAccountResponse getOrCreateSystemClearingAccount(
            String currency
    ) {

        String normalizedCurrency = currency.toUpperCase();

        try {
            Currency.getInstance(normalizedCurrency);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(
                    "Unsupported currency: " + normalizedCurrency
            );
        }

        String accountKey = "EXTERNAL_FUNDING:" + normalizedCurrency;

        return ledgerAccountRepository
                .findBySystemAccountKey(accountKey)
                .map(this::toResponse)
                .orElseGet(() -> {

                    LedgerAccount account = new LedgerAccount();

                    account.setCurrency(normalizedCurrency);
                    account.setAccountType(
                            LedgerAccountType.SYSTEM_CLEARING
                    );
                    account.setSystemAccountKey(accountKey);
                    account.setStatus(LedgerAccountStatus.ACTIVE);

                    try {
                        LedgerAccount saved =
                                ledgerAccountRepository.saveAndFlush(account);

                        return toResponse(saved);

                    } catch (DataIntegrityViolationException exception) {

                        // Another concurrent request may have created it.
                        return ledgerAccountRepository
                                .findBySystemAccountKey(accountKey)
                                .map(this::toResponse)
                                .orElseThrow(() -> exception);
                    }
                });
    }


    @Override
    @Transactional(readOnly = true)
    public LedgerAccountBalanceResponse getAccountBalance(
            UUID walletId,
            UUID userId
    ) {

        LedgerAccount account = ledgerAccountRepository
                .findByWalletIdAndUserId(walletId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Ledger account not found"));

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
                .orElseThrow(() -> new ResourceNotFoundException("Ledger account not found"));

        return ledgerEntryRepository
                .findAllByAccountIdOrderByCreatedAtDescIdDesc(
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
    @Override
    @Transactional(readOnly = true)
    public LedgerAccountResponse getCustomerAccountByWalletIdAndUserId(
            UUID walletId,
            UUID userId
    ) {

        LedgerAccount account = ledgerAccountRepository
                .findByWalletIdAndUserId(walletId, userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Customer ledger account not found"
                        )
                );

        if (account.getAccountType() != LedgerAccountType.CUSTOMER) {
            throw new IllegalStateException(
                    "Funding is only supported for customer ledger accounts"
            );
        }

        return toResponse(account);
    }
    private LedgerAccountResponse toResponse(LedgerAccount account) {

        return new LedgerAccountResponse(
                account.getId(),
                account.getWalletId(),
                account.getUserId(),
                account.getCurrency(),
                account.getCreatedAt(),
                account.getStatus(),
                account.getAccountType()
        );
    }
}
