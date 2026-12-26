package com.ledger_service.service;

import com.ledger_service.dto.requestdto.PostLedgerTransactionRequest;
import com.ledger_service.dto.responsedto.LedgerTransactionResponse;

public interface LedgerTransactionService {

    LedgerTransactionResponse postTransaction(
            PostLedgerTransactionRequest request
    );
    LedgerTransactionResponse getTransactionByReference(String reference);
}