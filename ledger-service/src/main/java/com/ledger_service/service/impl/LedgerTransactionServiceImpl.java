package com.ledger_service.service.impl;

import com.ledger_service.dto.requestdto.LedgerEntryRequest;
import com.ledger_service.dto.requestdto.PostLedgerTransactionRequest;
import com.ledger_service.dto.responsedto.LedgerEntryResponse;
import com.ledger_service.dto.responsedto.LedgerTransactionResponse;
import com.ledger_service.entity.LedgerAccount;
import com.ledger_service.entity.LedgerEntry;
import com.ledger_service.entity.LedgerTransaction;
import com.ledger_service.enums.EntryType;
import com.ledger_service.enums.LedgerTransactionStatus;
import com.ledger_service.exception.ResourceNotFoundException;
import com.ledger_service.repository.LedgerAccountRepository;
import com.ledger_service.repository.LedgerEntryRepository;
import com.ledger_service.repository.LedgerTransactionRepository;
import com.ledger_service.service.LedgerTransactionService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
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

        // 2. Check duplicate reference
        if (ledgerTransactionRepository.existsByReference(
                request.reference()
        )) {
            throw new IllegalStateException(
                    "Transaction reference already exists"
            );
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
        List<LedgerEntryResponse> entryResponses =
                savedEntries.stream()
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
                entryResponses
        );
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
                        .findAllByTransactionId(transaction.getId())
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
                entries
        );
    }
}