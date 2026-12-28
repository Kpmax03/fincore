package com.ledger_service.repository;

import com.ledger_service.entity.LedgerTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface LedgerTransactionRepository
        extends JpaRepository<LedgerTransaction, UUID> {

    Optional<LedgerTransaction> findByReference(String reference);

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
