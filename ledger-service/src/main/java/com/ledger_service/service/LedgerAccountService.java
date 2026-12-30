package com.ledger_service.service;

import com.ledger_service.dto.responsedto.LedgerAccountBalanceResponse;
import com.ledger_service.dto.responsedto.LedgerAccountResponse;
import com.ledger_service.dto.responsedto.LedgerEntryResponse;
import com.ledger_service.dto.responsedto.LedgerTransactionResponse;
import com.ledger_service.enums.LedgerAccountStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.UUID;

public interface LedgerAccountService {

    LedgerAccountResponse createAccount(
            UUID walletId,
            UUID userId,
            String currency
    );

    List<LedgerAccountResponse> getAccountsByUserId(UUID userId);

    LedgerAccountResponse getAccountByWalletId(UUID walletId);

    LedgerAccountResponse updateAccountStatus(UUID walletId, UUID userId, LedgerAccountStatus status);

    LedgerAccountBalanceResponse getAccountBalance(
            UUID walletId,
            UUID userId
    );

    Page<LedgerEntryResponse> getAccountTransactionHistory(
            UUID walletId,
            UUID userId,
            Pageable pageable
    );

    LedgerAccountResponse getOrCreateSystemClearingAccount(String currency);

    LedgerAccountResponse getCustomerAccountByWalletIdAndUserId(
            UUID walletId,
            UUID userId
    );
}
