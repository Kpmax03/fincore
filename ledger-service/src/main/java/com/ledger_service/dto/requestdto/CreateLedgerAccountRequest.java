package com.ledger_service.dto.requestdto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.util.UUID;

public record CreateLedgerAccountRequest(

        @NotNull
        UUID walletId,

        @NotNull
        @Pattern(regexp = "^[A-Z]{3}$")
        String currency

) {
}