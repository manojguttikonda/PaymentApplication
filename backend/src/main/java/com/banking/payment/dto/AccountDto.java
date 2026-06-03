package com.banking.payment.dto;

import java.math.BigDecimal;

public record AccountDto(
    Long accountId,
    String accountName,
    String currencyCode,
    BigDecimal availableBalance
) {}
