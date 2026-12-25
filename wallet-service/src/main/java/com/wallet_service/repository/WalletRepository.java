
package com.wallet_service.repository;

import com.wallet_service.dto.responsedto.WalletResponse;
import com.wallet_service.entity.Wallet;
import com.wallet_service.enums.WalletStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WalletRepository extends JpaRepository<Wallet, UUID> {

    // Find all wallets belonging to a user
    List<Wallet> findAllByUserId(UUID userId);

    // Find a specific user's wallet in a particular currency
    Optional<Wallet> findByUserIdAndCurrency(
            UUID userId,
            String currency
    );

    // Check whether a user already has a wallet in this currency
    boolean existsByUserIdAndCurrency(
            UUID userId,
            String currency
    );

    // Find a wallet by its ID and owner
    Optional<Wallet> findByIdAndUserId(
            UUID walletId,
            UUID userId
    );

    // Find wallets by status
    List<Wallet> findAllByStatus(WalletStatus status);
}
