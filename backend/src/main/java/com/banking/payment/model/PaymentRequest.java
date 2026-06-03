package com.banking.payment.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "PAYMENT_REQUESTS")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentRequest {

    @Id
    @Column(name = "REQUEST_ID", length = 36)
    private String requestId;

    @Column(name = "SOURCE_ACCOUNT_ID", nullable = false)
    private Long sourceAccountId;

    @Column(name = "DEST_ACCOUNT_ID", nullable = false)
    private Long destinationAccountId;

    @Column(name = "AMOUNT", precision = 19, scale = 2, nullable = false)
    private BigDecimal amount;

    @Column(name = "CURRENCY_CODE", length = 3, nullable = false)
    private String currencyCode;

    @Column(name = "SUBMITTED_AT", nullable = false)
    private LocalDateTime submittedAt;
}
