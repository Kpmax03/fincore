package com.payment_service.dto.ledger.requestdto;

import com.payment_service.dto.ledger.EntryType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

public record LedgerEntryRequest(

        @NotNull
        UUID accountId,

        @NotNull
        EntryType entryType,

        @NotNull
        @DecimalMin("0.0001")
        @Digits(integer = 15, fraction = 4)
        BigDecimal amount

) {
}
