package com.ledger_service.repository;

import com.ledger_service.entity.LedgerAccount;
import org.springframework.data.jpa.repository.JpaRepository;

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

    List<LedgerAccount> findAllByUserId(UUID userId);

    boolean existsByWalletId(UUID walletId);
}