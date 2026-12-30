package com.ledger_service.service;

import com.ledger_service.dto.requestdto.FundLedgerAccountRequest;
import com.ledger_service.dto.requestdto.PostLedgerTransactionRequest;
import com.ledger_service.dto.requestdto.ReverseLedgerTransactionRequest;
import com.ledger_service.dto.responsedto.LedgerTransactionResponse;

import java.util.UUID;

public interface LedgerTransactionService {

    LedgerTransactionResponse postTransaction(
            PostLedgerTransactionRequest request
    );
    LedgerTransactionResponse getTransactionByReference(
            String reference,
            UUID userId
    );
    LedgerTransactionResponse reverseTransaction(String originalReference, ReverseLedgerTransactionRequest request);
    LedgerTransactionResponse fundAccount(
            FundLedgerAccountRequest request
    );
}
