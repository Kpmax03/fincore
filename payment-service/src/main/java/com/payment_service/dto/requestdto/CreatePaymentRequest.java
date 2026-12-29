package com.payment_service.dto.requestdto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.UUID;

public record CreatePaymentRequest(

        @NotNull
        UUID senderWalletId,

        @NotNull
        UUID receiverWalletId,

        @NotNull
        @DecimalMin(value = "0.0001")
        @Digits(integer = 15, fraction = 4)
        BigDecimal amount,

        @NotBlank
        @Size(min = 3, max = 3)
        String currency

) {}
