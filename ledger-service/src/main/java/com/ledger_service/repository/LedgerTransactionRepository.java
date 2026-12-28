package com.ledger_service.repository;

import com.ledger_service.entity.LedgerTransaction;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface LedgerTransactionRepository
        extends JpaRepository<LedgerTransaction, UUID> {

    Optional<LedgerTransaction> findByReference(String reference);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM LedgerTransaction t WHERE t.reference = :reference")
    Optional<LedgerTransaction> findByReferenceForUpdate(
            @Param("reference") String reference
    );

    @Modifying
    @Query(value = """
            INSERT INTO ledger_transactions (
                id, reference, description, request_fingerprint,
                reversal_of_transaction_id, status, created_at
            )
            VALUES (
                :id, :reference, :description, :fingerprint,
                NULL, 'PENDING', CURRENT_TIMESTAMP
            )
            ON CONFLICT (reference) DO NOTHING
            """, nativeQuery = true)
    int insertPendingIfAbsent(
            @Param("id") UUID id,
            @Param("reference") String reference,
            @Param("description") String description,
            @Param("fingerprint") String fingerprint
    );

    boolean existsByReference(String reference);

    java.util.List<LedgerTransaction> findAllByReversalOfTransactionId(UUID transactionId);

    @Query("""
    SELECT DISTINCT t
    FROM LedgerTransaction t
    JOIN LedgerEntry e ON e.transactionId = t.id
    JOIN LedgerAccount a ON a.id = e.accountId
    WHERE t.reference = :reference
      AND a.userId = :userId
    """)
    Optional<LedgerTransaction> findByReferenceAndUserId(
            @Param("reference") String reference,
            @Param("userId") UUID userId
    );
}
