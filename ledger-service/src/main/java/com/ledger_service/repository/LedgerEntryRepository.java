package com.ledger_service.repository;

import com.ledger_service.entity.LedgerEntry;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public interface LedgerEntryRepository
        extends JpaRepository<LedgerEntry, UUID> {

    List<LedgerEntry> findAllByTransactionId(UUID transactionId);

    @Query("""
            SELECT e
            FROM LedgerEntry e
            JOIN LedgerAccount a ON a.id = e.accountId
            WHERE e.transactionId = :transactionId
              AND a.userId = :userId
            ORDER BY e.createdAt DESC, e.id DESC
            """)
    List<LedgerEntry> findAllByTransactionIdAndUserId(
            @Param("transactionId") UUID transactionId,
            @Param("userId") UUID userId
    );

    List<LedgerEntry> findAllByAccountId(UUID accountId);

    @Query(value = """
        SELECT COALESCE(
            SUM(
                CASE
                    WHEN le.entry_type = 'CREDIT' THEN le.amount
                    WHEN le.entry_type = 'DEBIT' THEN -le.amount
                    ELSE 0
                END
            ),
            0
        )
        FROM ledger_entries le
        JOIN ledger_transactions lt
            ON lt.id = le.transaction_id
        WHERE le.account_id = :accountId
          AND lt.status IN ('POSTED', 'REVERSED')
        """, nativeQuery = true)
    BigDecimal calculateAccountBalance(
            @Param("accountId") UUID accountId
    );
    Page<LedgerEntry> findAllByAccountIdOrderByCreatedAtDescIdDesc(
            UUID accountId,
            Pageable pageable
    );
}
