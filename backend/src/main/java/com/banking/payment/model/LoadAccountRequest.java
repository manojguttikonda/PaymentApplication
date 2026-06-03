package com.banking.payment.model;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record LoadAccountRequest(
    @NotBlank(message = "Account number is required")
    String accountNumber,

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.01", message = "Load amount must be greater than or equal to 0.01")
    BigDecimal amount
) {}
