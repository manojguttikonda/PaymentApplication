package com.banking.payment.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "PAYMENTS")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentRecord {

    public enum Status {
        SUCCESS,
        FAILED,
        DUPLICATE,
        REJECTED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "payments_seq_gen")
    @SequenceGenerator(name = "payments_seq_gen", sequenceName = "PAYMENTS_SEQ", allocationSize = 1)
    @Column(name = "PAYMENT_ID")
    private Long paymentId;

    @Column(name = "REQUEST_ID", length = 36, nullable = false, unique = true)
    private String requestId;

    @Column(name = "SOURCE_ACCOUNT_ID", nullable = false)
    private Long sourceAccountId;

    @Column(name = "DEST_ACCOUNT_ID", nullable = false)
    private Long destinationAccountId;

    @Column(name = "AMOUNT", precision = 19, scale = 2, nullable = false)
    private BigDecimal amount;

    @Column(name = "CURRENCY_CODE", length = 3, nullable = false)
    private String currencyCode;

    @Column(name = "STATUS", length = 20, nullable = false)
    @Enumerated(EnumType.STRING)
    private Status status;

    @Column(name = "ERROR_MESSAGE", length = 500)
    private String errorMessage;

    @Column(name = "CREATED_TS", nullable = false)
    private LocalDateTime createdTs;

    @PrePersist
    protected void onCreate() {
        this.createdTs = LocalDateTime.now();
    }
}
