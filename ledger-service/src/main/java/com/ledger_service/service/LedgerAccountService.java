package com.ledger_service.service;

import com.ledger_service.dto.responsedto.LedgerAccountResponse;
import com.ledger_service.dto.responsedto.LedgerTransactionResponse;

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

}