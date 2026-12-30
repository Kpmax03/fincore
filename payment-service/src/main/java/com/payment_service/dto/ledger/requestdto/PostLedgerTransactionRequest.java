package com.payment_service.dto.ledger.requestdto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public record PostLedgerTransactionRequest(

        @NotBlank
        @Size(max = 100)
        String reference,

        @Size(max = 500)
        String description,

        @NotEmpty
        List<@Valid LedgerEntryRequest> entries

) {
}
