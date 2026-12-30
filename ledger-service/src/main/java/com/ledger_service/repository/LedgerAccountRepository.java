package com.ledger_service.repository;

import com.ledger_service.entity.LedgerAccount;
import com.ledger_service.enums.LedgerAccountType;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LedgerAccountRepository
        extends JpaRepository<LedgerAccount, UUID> {

    Optional<LedgerAccount> findByWalletId(UUID walletId);

    Optional<LedgerAccount> findByWalletIdAndUserId(
            UUID walletId,
            UUID userId
    );

    List<LedgerAccount> findAllByUserIdAndAccountType(
            UUID userId,
            LedgerAccountType accountType
    );

    boolean existsByWalletId(UUID walletId);

    Optional<LedgerAccount> findBySystemAccountKey(String systemAccountKey);

    Optional<LedgerAccount> findByCurrencyAndAccountType(
            String currency,
            LedgerAccountType accountType
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT a
        FROM LedgerAccount a
        WHERE a.id IN :accountIds
        ORDER BY a.id
        """)
    List<LedgerAccount> findAllByIdForUpdate(
            @Param("accountIds") List<UUID> accountIds
    );
}