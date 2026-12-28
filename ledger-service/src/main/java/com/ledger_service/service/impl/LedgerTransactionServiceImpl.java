package com.ledger_service.service.impl;

import com.ledger_service.dto.requestdto.LedgerEntryRequest;
import com.ledger_service.dto.requestdto.PostLedgerTransactionRequest;
import com.ledger_service.dto.requestdto.ReverseLedgerTransactionRequest;
import com.ledger_service.dto.responsedto.LedgerEntryResponse;
import com.ledger_service.dto.responsedto.LedgerTransactionResponse;
import com.ledger_service.entity.LedgerAccount;
import com.ledger_service.entity.LedgerEntry;
import com.ledger_service.entity.LedgerTransaction;
import com.ledger_service.enums.EntryType;
import com.ledger_service.enums.LedgerTransactionStatus;
import com.ledger_service.enums.LedgerAccountStatus;
import com.ledger_service.exception.ResourceNotFoundException;
import com.ledger_service.repository.LedgerAccountRepository;
import com.ledger_service.repository.LedgerEntryRepository;
import com.ledger_service.repository.LedgerTransactionRepository;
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
                .toList();

        List<LedgerAccount> accounts =
                ledgerAccountRepository.findAllById(accountIds);

        if (accounts.size() != accountIds.size()) {
            throw new ResourceNotFoundException(
                    "One or more ledger accounts do not exist"
            );
        }

        Map<UUID, LedgerAccount> accountMap = accounts.stream()
                .collect(Collectors.toMap(
                        LedgerAccount::getId,
                        Function.identity()
                ));

        // 4. Validate currency consistency and calculate totals
        String currency = null;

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

        // 6. Create transaction in PENDING state
        LedgerTransaction transaction = new LedgerTransaction();
        transaction.setReference(request.reference());
        transaction.setDescription(request.description());
        transaction.setRequestFingerprint(fingerprint);
        transaction.setStatus(LedgerTransactionStatus.PENDING);

        transaction = ledgerTransactionRepository.save(transaction);
        UUID transactionId = transaction.getId();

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
        for (LedgerEntryRequest entry : request.entries()) {
            canonical.append(entry.accountId()).append('|')
                    .append(entry.entryType()).append('|')
                    .append(entry.amount().stripTrailingZeros().toPlainString()).append('\n');
        }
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
        LedgerTransaction original = ledgerTransactionRepository.findByReference(originalReference)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction not found: " + originalReference));
        LedgerTransaction priorReversal = ledgerTransactionRepository.findByReference(request.reference()).orElse(null);
        if (priorReversal != null && original.getId().equals(priorReversal.getReversalOfTransactionId())) {
            return toResponse(priorReversal, ledgerEntryRepository.findAllByTransactionId(priorReversal.getId()));
        }
        if (original.getStatus() != LedgerTransactionStatus.POSTED) {
            throw new IllegalStateException("Only posted transactions can be reversed");
        }
        List<LedgerEntry> originalEntries = ledgerEntryRepository.findAllByTransactionId(original.getId());
        if (originalEntries.isEmpty()) {
            throw new IllegalStateException("Transaction has no entries to reverse");
        }

        BigDecimal alreadyReversed = ledgerTransactionRepository
                .findAllByReversalOfTransactionId(original.getId()).stream()
                .flatMap(reversal -> ledgerEntryRepository.findAllByTransactionId(reversal.getId()).stream())
                .filter(entry -> entry.getEntryType() == EntryType.DEBIT)
                .map(LedgerEntry::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal originalDebitTotal = originalEntries.stream()
                .filter(entry -> entry.getEntryType() == EntryType.DEBIT)
                .map(LedgerEntry::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (alreadyReversed.compareTo(originalDebitTotal) >= 0) {
            throw new IllegalStateException("Transaction has already been fully reversed");
        }

        List<LedgerEntryRequest> reversalEntries;
        boolean fullReversal = request.amount() == null;
        if (fullReversal) {
            if (alreadyReversed.signum() > 0) {
                throw new IllegalStateException("A full reversal cannot follow a partial reversal; reverse only the remaining amount");
            }
            reversalEntries = originalEntries.stream()
                    .map(entry -> new LedgerEntryRequest(entry.getAccountId(),
                            entry.getEntryType() == EntryType.DEBIT ? EntryType.CREDIT : EntryType.DEBIT,
                            entry.getAmount()))
                    .toList();
        } else {
            if (originalEntries.size() != 2) {
                throw new IllegalArgumentException("Partial reversal requires an original transaction with one debit and one credit");
            }
            LedgerEntry debit = originalEntries.stream().filter(e -> e.getEntryType() == EntryType.DEBIT).findFirst()
                    .orElseThrow(() -> new IllegalStateException("Original transaction must have one debit and one credit"));
            LedgerEntry credit = originalEntries.stream().filter(e -> e.getEntryType() == EntryType.CREDIT).findFirst()
                    .orElseThrow(() -> new IllegalStateException("Original transaction must have one debit and one credit"));
            if (request.amount().compareTo(debit.getAmount()) > 0) {
                throw new IllegalArgumentException("Reversal amount cannot exceed the original transaction amount");
            }
            if (request.amount().add(alreadyReversed).compareTo(debit.getAmount()) > 0) {
                throw new IllegalArgumentException("Cumulative reversals cannot exceed the original transaction amount");
            }
            reversalEntries = List.of(
                    new LedgerEntryRequest(debit.getAccountId(), EntryType.CREDIT, request.amount()),
                    new LedgerEntryRequest(credit.getAccountId(), EntryType.DEBIT, request.amount())
            );
            fullReversal = request.amount().add(alreadyReversed).compareTo(debit.getAmount()) == 0;
        }

        LedgerTransactionResponse reversal = postTransaction(new PostLedgerTransactionRequest(
                request.reference(),
                request.description() == null ? "Reversal of " + originalReference : request.description(),
                reversalEntries
        ));
        LedgerTransaction reversalEntity = ledgerTransactionRepository.findById(reversal.id())
                .orElseThrow(() -> new ResourceNotFoundException("Reversal transaction not found"));
        reversalEntity.setReversalOfTransactionId(original.getId());
        ledgerTransactionRepository.save(reversalEntity);
        if (fullReversal) {
            original.setStatus(LedgerTransactionStatus.REVERSED);
            ledgerTransactionRepository.save(original);
        }
        return reversal;
    }
}
