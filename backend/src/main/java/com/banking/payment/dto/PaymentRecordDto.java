package com.banking.payment.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaymentRecordDto(
    Long paymentId,
    String requestId,
    Long sourceAccountId,
    Long destinationAccountId,
    BigDecimal amount,
    String currencyCode,
    String status,
    String errorMessage,
    LocalDateTime createdTs
) {}
