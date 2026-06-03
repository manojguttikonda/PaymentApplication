package com.banking.payment.dto;

public record PaymentResponseDto(
    Long paymentId,
    String requestId,
    String status,
    String errorMessage
) {}
