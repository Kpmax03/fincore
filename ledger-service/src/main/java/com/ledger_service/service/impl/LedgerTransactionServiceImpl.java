package com.ledger_service.service.impl;

import com.ledger_service.dto.requestdto.FundLedgerAccountRequest;
import com.ledger_service.dto.requestdto.LedgerEntryRequest;
import com.ledger_service.dto.requestdto.PostLedgerTransactionRequest;
import com.ledger_service.dto.requestdto.ReverseLedgerTransactionRequest;
import com.ledger_service.dto.responsedto.LedgerAccountResponse;
import com.ledger_service.dto.responsedto.LedgerEntryResponse;
import com.ledger_service.dto.responsedto.LedgerTransactionResponse;
import com.ledger_service.entity.LedgerAccount;
import com.ledger_service.entity.LedgerEntry;
import com.ledger_service.entity.LedgerTransaction;
import com.ledger_service.enums.EntryType;
import com.ledger_service.enums.LedgerAccountType;
import com.ledger_service.enums.LedgerTransactionStatus;
import com.ledger_service.enums.LedgerAccountStatus;
import com.ledger_service.exception.ResourceNotFoundException;
import com.ledger_service.repository.LedgerAccountRepository;
import com.ledger_service.repository.LedgerEntryRepository;
import com.ledger_service.repository.LedgerTransactionRepository;
import com.ledger_service.service.LedgerAccountService;
import com.ledger_service.service.LedgerTransactionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class LedgerTransactionServiceImpl
        implements LedgerTransactionService {

    private final LedgerAccountRepository ledgerAccountRepository;
    private final LedgerTransactionRepository ledgerTransactionRepository;
    private final LedgerEntryRepository ledgerEntryRepository;
    private final LedgerAccountService ledgerAccountService;

    @Override
    @Transactional
    public LedgerTransactionResponse postTransaction(
            PostLedgerTransactionRequest request
    ) {

        // 1. Validate minimum number of entries
        if (request.entries().size() < 2) {
            throw new IllegalArgumentException(
                    "A ledger transaction must contain at least two entries"
            );
        }

        String fingerprint = fingerprint(request);
        var existing = ledgerTransactionRepository.findByReference(request.reference());
        if (existing.isPresent()) {
            LedgerTransaction prior = existing.get();
            if (fingerprint.equals(prior.getRequestFingerprint())) {
                return toResponse(prior, ledgerEntryRepository.findAllByTransactionId(prior.getId()));
            }
            throw new IllegalStateException("Transaction reference already exists with a different request");
        }

        // 3. Load all referenced ledger accounts in one query
        List<UUID> accountIds = request.entries()
                .stream()
                .map(LedgerEntryRequest::accountId)
                .distinct()
                .sorted()
                .toList();

        List<LedgerAccount> accounts =
                ledgerAccountRepository.findAllByIdForUpdate(accountIds);

        if (accounts.size() != accountIds.size()) {
            throw new ResourceNotFoundException(
                    "One or more ledger accounts do not exist"
            );
        }

// Recheck transaction reference after acquiring account locks.
        var existingAfterLock =
                ledgerTransactionRepository.findByReference(request.reference());

        if (existingAfterLock.isPresent()) {
            LedgerTransaction prior = existingAfterLock.get();

            if (fingerprint.equals(prior.getRequestFingerprint())) {
                return toResponse(
                        prior,
                        ledgerEntryRepository.findAllByTransactionId(prior.getId())
                );
            }

            throw new IllegalStateException(
                    "Transaction reference already exists with a different request"
            );
        }

        Map<UUID, LedgerAccount> accountMap = accounts.stream()
                .collect(Collectors.toMap(
                        LedgerAccount::getId,
                        Function.identity()
                ));

        // 4. Validate currency consistency and calculate totals
        String currency = null;

        // Check available balance for every account being debited.
        Map<UUID, BigDecimal> debitAmountsByAccount =
                request.entries()
                        .stream()
                        .filter(entry -> entry.entryType() == EntryType.DEBIT)
                        .collect(Collectors.groupingBy(
                                LedgerEntryRequest::accountId,
                                Collectors.reducing(
                                        BigDecimal.ZERO,
                                        LedgerEntryRequest::amount,
                                        BigDecimal::add
                                )
                        ));

        for (Map.Entry<UUID, BigDecimal> debit : debitAmountsByAccount.entrySet()) {

            LedgerAccount account = accountMap.get(debit.getKey());

            // System clearing accounts are allowed to have negative balances.
            // Customer accounts must always have sufficient funds.
            if (account.getAccountType() == LedgerAccountType.SYSTEM_CLEARING) {
                continue;
            }

            BigDecimal availableBalance =
                    ledgerEntryRepository.calculateAccountBalance(debit.getKey());

            if (availableBalance.compareTo(debit.getValue()) < 0) {
                throw new IllegalStateException(
                        "Insufficient funds. Available balance: "
                                + availableBalance
                                + ", requested debit: "
                                + debit.getValue()
                );
            }
        }

        BigDecimal totalDebit = BigDecimal.ZERO;
        BigDecimal totalCredit = BigDecimal.ZERO;

        for (LedgerEntryRequest entry : request.entries()) {

            LedgerAccount account = accountMap.get(entry.accountId());

            if (account.getStatus() != LedgerAccountStatus.ACTIVE) {
                throw new IllegalStateException("Ledger account is not active");
            }

            if (currency == null) {
                currency = account.getCurrency();
            } else if (!currency.equals(account.getCurrency())) {
                throw new IllegalArgumentException(
                        "All entries must use the same currency"
                );
            }

            if (entry.amount().signum() <= 0) {
                throw new IllegalArgumentException(
                        "Entry amount must be greater than zero"
                );
            }

            int fractionDigits = java.util.Currency.getInstance(account.getCurrency()).getDefaultFractionDigits();
            if (fractionDigits >= 0 && entry.amount().stripTrailingZeros().scale() > fractionDigits) {
                throw new IllegalArgumentException("Amount has too many decimal places for " + account.getCurrency());
            }
            try {
                entry.amount().setScale(4, RoundingMode.UNNECESSARY);
            } catch (ArithmeticException exception) {
                throw new IllegalArgumentException("Amount supports at most four decimal places");
            }

            if (entry.entryType() == EntryType.DEBIT) {
                totalDebit = totalDebit.add(entry.amount());
            } else if (entry.entryType() == EntryType.CREDIT) {
                totalCredit = totalCredit.add(entry.amount());
            }
        }

        // 5. Double-entry accounting validation
        if (totalDebit.compareTo(totalCredit) != 0) {
            throw new IllegalArgumentException(
                    "Total debit must equal total credit"
            );
        }

        // Insert atomically so concurrent requests with the same reference
        // take the same idempotency path instead of racing on a unique key.
        UUID transactionId = UUID.randomUUID();
        int inserted = ledgerTransactionRepository.insertPendingIfAbsent(
                transactionId,
                request.reference(),
                request.description(),
                fingerprint
        );
        if (inserted == 0) {
            LedgerTransaction prior = ledgerTransactionRepository
                    .findByReference(request.reference())
                    .orElseThrow(() -> new IllegalStateException(
                            "Transaction reference was claimed concurrently; retry the request"
                    ));
            if (fingerprint.equals(prior.getRequestFingerprint())) {
                return toResponse(
                        prior,
                        ledgerEntryRepository.findAllByTransactionId(prior.getId())
                );
            }
            throw new IllegalStateException(
                    "Transaction reference already exists with a different request"
            );
        }

        LedgerTransaction transaction = ledgerTransactionRepository.findById(transactionId)
                .orElseThrow(() -> new IllegalStateException("Could not load the newly created transaction"));

        // 7. Build ledger entries
        List<LedgerEntry> entries = request.entries()
                .stream()
                .map(entryRequest -> {

                    LedgerAccount account =
                            accountMap.get(entryRequest.accountId());

                    LedgerEntry entry = new LedgerEntry();

                    entry.setTransactionId(transactionId);
                    entry.setAccountId(account.getId());
                    entry.setEntryType(entryRequest.entryType());
                    entry.setAmount(entryRequest.amount());
                    entry.setCurrency(account.getCurrency());

                    return entry;
                })
                .toList();

        // 8. Persist all entries
        List<LedgerEntry> savedEntries =
                ledgerEntryRepository.saveAll(entries);

        // 9. Mark transaction as POSTED
        transaction.setStatus(LedgerTransactionStatus.POSTED);

        transaction = ledgerTransactionRepository.save(transaction);

        // 10. Return response
        return toResponse(transaction, savedEntries);
    }
    @Override
    @Transactional(readOnly = true)
    public LedgerTransactionResponse getTransactionByReference(
            String reference,
            UUID userId
    ) {
        LedgerTransaction transaction =
                ledgerTransactionRepository.findByReferenceAndUserId(reference, userId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Transaction not found: " + reference
                                )
                        );

        List<LedgerEntryResponse> entries =
                ledgerEntryRepository
                        .findAllByTransactionIdAndUserId(
                                transaction.getId(),
                                userId
                        )
                        .stream()
                        .map(entry -> new LedgerEntryResponse(
                                entry.getId(),
                                entry.getAccountId(),
                                entry.getEntryType(),
                                entry.getAmount(),
                                entry.getCurrency(),
                                entry.getCreatedAt()
                        ))
                        .toList();

        return new LedgerTransactionResponse(
                transaction.getId(),
                transaction.getReference(),
                transaction.getDescription(),
                transaction.getStatus(),
                transaction.getCreatedAt(),
                transaction.getReversalOfTransactionId(),
                entries
        );
    }

    private String fingerprint(PostLedgerTransactionRequest request) {
        StringBuilder canonical = new StringBuilder()
                .append(request.description() == null ? "" : request.description()).append('\n');
        request.entries().stream()
                .map(entry -> entry.accountId() + "|" + entry.entryType() + "|"
                        + entry.amount().stripTrailingZeros().toPlainString())
                .sorted()
                .forEach(value -> canonical.append(value).append('\n'));
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(canonical.toString().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }

    private LedgerTransactionResponse toResponse(LedgerTransaction transaction, List<LedgerEntry> entries) {
        List<LedgerEntryResponse> responseEntries = entries.stream()
                .map(entry -> new LedgerEntryResponse(entry.getId(), entry.getAccountId(),
                        entry.getEntryType(), entry.getAmount(), entry.getCurrency(), entry.getCreatedAt()))
                .toList();
        return new LedgerTransactionResponse(transaction.getId(), transaction.getReference(),
                transaction.getDescription(), transaction.getStatus(), transaction.getCreatedAt(),
                transaction.getReversalOfTransactionId(), responseEntries);
    }

    @Override
    @Transactional
    public LedgerTransactionResponse reverseTransaction(
            String originalReference,
            ReverseLedgerTransactionRequest request
    ) {
        LedgerTransaction original = ledgerTransactionRepository.findByReferenceForUpdate(originalReference)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction not found: " + originalReference));
        List<LedgerEntry> originalEntries = ledgerEntryRepository.findAllByTransactionId(original.getId());
        if (originalEntries.isEmpty()) {
            throw new IllegalStateException("Transaction has no entries to reverse");
        }

        BigDecimal originalDebitTotal = originalEntries.stream()
                .filter(entry -> entry.getEntryType() == EntryType.DEBIT)
                .map(LedgerEntry::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<LedgerEntryRequest> reversalEntries;
        LedgerEntry debit = null;
        if (request.amount() == null) {
            reversalEntries = originalEntries.stream()
                    .map(entry -> new LedgerEntryRequest(entry.getAccountId(),
                            entry.getEntryType() == EntryType.DEBIT ? EntryType.CREDIT : EntryType.DEBIT,
                            entry.getAmount()))
                    .toList();
        } else {
            if (originalEntries.size() != 2) {
                throw new IllegalArgumentException("Partial reversal requires an original transaction with one debit and one credit");
            }
            debit = originalEntries.stream().filter(e -> e.getEntryType() == EntryType.DEBIT).findFirst()
                    .orElseThrow(() -> new IllegalStateException("Original transaction must have one debit and one credit"));
            LedgerEntry credit = originalEntries.stream().filter(e -> e.getEntryType() == EntryType.CREDIT).findFirst()
                    .orElseThrow(() -> new IllegalStateException("Original transaction must have one debit and one credit"));
            if (request.amount().compareTo(debit.getAmount()) > 0) {
                throw new IllegalArgumentException("Reversal amount cannot exceed the original transaction amount");
            }
            reversalEntries = List.of(
                    new LedgerEntryRequest(debit.getAccountId(), EntryType.CREDIT, request.amount()),
                    new LedgerEntryRequest(credit.getAccountId(), EntryType.DEBIT, request.amount())
            );
        }

        String reversalDescription = request.description() == null
                ? "Reversal of " + originalReference
                : request.description();
        PostLedgerTransactionRequest reversalRequest = new PostLedgerTransactionRequest(
                request.reference(), reversalDescription, reversalEntries
        );
        LedgerTransaction priorReversal = ledgerTransactionRepository.findByReference(request.reference()).orElse(null);
        if (priorReversal != null) {
            if (original.getId().equals(priorReversal.getReversalOfTransactionId())
                    && fingerprint(reversalRequest).equals(priorReversal.getRequestFingerprint())) {
                return toResponse(priorReversal, ledgerEntryRepository.findAllByTransactionId(priorReversal.getId()));
            }
            throw new IllegalStateException("Transaction reference already exists with a different reversal request");
        }

        if (original.getStatus() != LedgerTransactionStatus.POSTED) {
            throw new IllegalStateException("Only posted transactions can be reversed");
        }

        BigDecimal alreadyReversed = ledgerTransactionRepository
                .findAllByReversalOfTransactionId(original.getId()).stream()
                .flatMap(reversal -> ledgerEntryRepository.findAllByTransactionId(reversal.getId()).stream())
                .filter(entry -> entry.getEntryType() == EntryType.DEBIT)
                .map(LedgerEntry::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (alreadyReversed.compareTo(originalDebitTotal) >= 0) {
            throw new IllegalStateException("Transaction has already been fully reversed");
        }

        boolean fullReversal = request.amount() == null;
        if (fullReversal) {
            if (alreadyReversed.signum() > 0) {
                throw new IllegalStateException("A full reversal cannot follow a partial reversal; reverse only the remaining amount");
            }
        } else {
            if (request.amount().add(alreadyReversed).compareTo(debit.getAmount()) > 0) {
                throw new IllegalArgumentException("Cumulative reversals cannot exceed the original transaction amount");
            }
            fullReversal = request.amount().add(alreadyReversed).compareTo(debit.getAmount()) == 0;
        }

        LedgerTransactionResponse reversal = postTransaction(reversalRequest);
        LedgerTransaction reversalEntity = ledgerTransactionRepository.findById(reversal.id())
                .orElseThrow(() -> new ResourceNotFoundException("Reversal transaction not found"));
        if (reversalEntity.getReversalOfTransactionId() != null
                && !original.getId().equals(reversalEntity.getReversalOfTransactionId())) {
            throw new IllegalStateException("Transaction reference already belongs to another reversal");
        }
        reversalEntity.setReversalOfTransactionId(original.getId());
        reversalEntity = ledgerTransactionRepository.save(reversalEntity);
        if (fullReversal) {
            original.setStatus(LedgerTransactionStatus.REVERSED);
            ledgerTransactionRepository.save(original);
        }
        return toResponse(
                reversalEntity,
                ledgerEntryRepository.findAllByTransactionId(reversalEntity.getId())
        );
    }
    @Override
    @Transactional
    public LedgerTransactionResponse fundAccount(
            FundLedgerAccountRequest request
    ) {

        String currency = request.currency().toUpperCase();

        LedgerAccountResponse customerAccountResponse =
                ledgerAccountService.getCustomerAccountByWalletIdAndUserId(
                        request.walletId(),
                        request.userId()
                );

        if (!customerAccountResponse.currency().equals(currency)) {
            throw new IllegalArgumentException(
                    "Funding currency must match wallet currency"
            );
        }

        if (customerAccountResponse.status() != LedgerAccountStatus.ACTIVE) {
            throw new IllegalStateException(
                    "Cannot fund an inactive ledger account"
            );
        }

        LedgerAccountResponse clearingAccountResponse =
                ledgerAccountService.getOrCreateSystemClearingAccount(currency);

        if (clearingAccountResponse.status() != LedgerAccountStatus.ACTIVE) {
            throw new IllegalStateException(
                    "System clearing account is not active"
            );
        }

        PostLedgerTransactionRequest transactionRequest =
                new PostLedgerTransactionRequest(
                        request.reference(),
                        "Simulated wallet funding",
                        List.of(
                                new LedgerEntryRequest(
                                        clearingAccountResponse.id(),
                                        EntryType.DEBIT,
                                        request.amount()
                                ),
                                new LedgerEntryRequest(
                                        customerAccountResponse.id(),
                                        EntryType.CREDIT,
                                        request.amount()
                                )
                        )
                );

        return postTransaction(transactionRequest);
    }
}
