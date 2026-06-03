package com.banking.payment.model;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record PaymentRequest(
    @NotBlank(message = "Source account number is required")
    String sourceAccountNumber,

    @NotBlank(message = "Destination account number is required")
    String destinationAccountNumber,

    @NotNull(message = "Payment amount is required")
    @DecimalMin(value = "0.01", message = "Amount must be greater than or equal to 0.01")
    BigDecimal amount,

    @NotBlank(message = "Idempotency key is required")
    String idempotencyKey
) {}
