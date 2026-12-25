package com.ledger_service.dto.requestdto;

import com.ledger_service.enums.EntryType;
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
        @DecimalMin(value = "0.0001")
        @Digits(integer = 15, fraction = 4)
        BigDecimal amount

) {
}