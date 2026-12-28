package com.ledger_service.dto.requestdto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ReverseLedgerTransactionRequest(
        @NotBlank @Size(max = 100) String reference,
        @Size(max = 500) String description,
        @DecimalMin(value = "0.0001") BigDecimal amount
) {
}
