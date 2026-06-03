package com.banking.payment.service;

import com.banking.payment.dto.PaymentRequestDto;
import com.banking.payment.dto.PaymentResponseDto;
import com.banking.payment.model.Account;
import com.banking.payment.model.PaymentRecord;
import com.banking.payment.model.PaymentRecord.Status;
import com.banking.payment.model.PaymentRequest;
import com.banking.payment.repository.AccountRepository;
import com.banking.payment.repository.PaymentRecordRepository;
import com.banking.payment.repository.PaymentRequestRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final AccountRepository accountRepository;
    private final PaymentRequestRepository paymentRequestRepository;
    private final PaymentRecordRepository paymentRecordRepository;

    public PaymentService(AccountRepository accountRepository,
                          PaymentRequestRepository paymentRequestRepository,
                          PaymentRecordRepository paymentRecordRepository) {
        this.accountRepository = accountRepository;
        this.paymentRequestRepository = paymentRequestRepository;
        this.paymentRecordRepository = paymentRecordRepository;
    }

    @Transactional
    public PaymentResponseDto submitPayment(PaymentRequestDto dto) {
        log.info("Processing payment request id={} from account={} to account={} amount={} {}",
                dto.requestId(), dto.sourceAccountId(), dto.destinationAccountId(),
                dto.amount(), dto.currencyCode());

        // Rule 6 — Idempotency: return existing record if requestId already processed
        Optional<PaymentRecord> existingRecord = paymentRecordRepository.findByRequestId(dto.requestId());
        if (existingRecord.isPresent()) {
            log.info("Duplicate requestId={} detected — returning cached result", dto.requestId());
            PaymentRecord record = existingRecord.get();
            return new PaymentResponseDto(
                    record.getPaymentId(),
                    record.getRequestId(),
                    record.getStatus().name(),
                    record.getErrorMessage()
            );
        }

        // Rule 3 — Amount validation
        if (dto.amount() == null || dto.amount().signum() <= 0) {
            log.warn("Rejected payment {}: amount must be positive", dto.requestId());
            return persistAndReturn(dto, Status.REJECTED, "Amount must be greater than zero");
        }

        // Rule 4 — Same account check
        if (dto.sourceAccountId().equals(dto.destinationAccountId())) {
            log.warn("Rejected payment {}: same source and destination", dto.requestId());
            return persistAndReturn(dto, Status.REJECTED, "Source and destination accounts cannot be the same");
        }

        // Rule 1 — Source account must exist
        Optional<Account> sourceOpt = accountRepository.findById(dto.sourceAccountId());
        if (sourceOpt.isEmpty()) {
            log.warn("Rejected payment {}: source account {} not found", dto.requestId(), dto.sourceAccountId());
            return persistAndReturn(dto, Status.REJECTED, "Source account not found");
        }

        // Rule 2 — Destination account must exist
        Optional<Account> destOpt = accountRepository.findById(dto.destinationAccountId());
        if (destOpt.isEmpty()) {
            log.warn("Rejected payment {}: destination account {} not found", dto.requestId(), dto.destinationAccountId());
            return persistAndReturn(dto, Status.REJECTED, "Destination account not found");
        }

        Account source = sourceOpt.get();
        Account destination = destOpt.get();

        // Rule 7 — Currency code must match source account currency
        if (!source.getCurrencyCode().trim().equalsIgnoreCase(dto.currencyCode().trim())) {
            log.warn("Rejected payment {}: currency mismatch (account={} vs request={})",
                    dto.requestId(), source.getCurrencyCode(), dto.currencyCode());
            return persistAndReturn(dto, Status.REJECTED, "Currency mismatch");
        }

        // Rule 5 — Insufficient funds
        if (source.getAvailableBalance().compareTo(dto.amount()) < 0) {
            log.warn("Rejected payment {}: insufficient funds (balance={} < amount={})",
                    dto.requestId(), source.getAvailableBalance(), dto.amount());
            return persistAndReturn(dto, Status.REJECTED, "Insufficient funds");
        }

        // All rules passed — execute the transfer
        source.setAvailableBalance(source.getAvailableBalance().subtract(dto.amount()));
        destination.setAvailableBalance(destination.getAvailableBalance().add(dto.amount()));
        accountRepository.save(source);
        accountRepository.save(destination);

        // Persist idempotency record
        PaymentRequest paymentRequest = PaymentRequest.builder()
                .requestId(dto.requestId())
                .sourceAccountId(dto.sourceAccountId())
                .destinationAccountId(dto.destinationAccountId())
                .amount(dto.amount())
                .currencyCode(dto.currencyCode())
                .submittedAt(LocalDateTime.now())
                .build();
        paymentRequestRepository.save(paymentRequest);

        PaymentRecord record = persistRecord(dto, Status.SUCCESS, null);
        log.info("Payment {} completed successfully — paymentId={}", dto.requestId(), record.getPaymentId());
        return new PaymentResponseDto(record.getPaymentId(), record.getRequestId(), record.getStatus().name(), null);
    }

    // Persists a rejected/failed PaymentRecord and returns the DTO — does NOT alter account balances
    private PaymentResponseDto persistAndReturn(PaymentRequestDto dto, Status status, String errorMessage) {
        PaymentRecord record = persistRecord(dto, status, errorMessage);
        return new PaymentResponseDto(record.getPaymentId(), record.getRequestId(), status.name(), errorMessage);
    }

    private PaymentRecord persistRecord(PaymentRequestDto dto, Status status, String errorMessage) {
        PaymentRecord record = PaymentRecord.builder()
                .requestId(dto.requestId())
                .sourceAccountId(dto.sourceAccountId())
                .destinationAccountId(dto.destinationAccountId())
                .amount(dto.amount())
                .currencyCode(dto.currencyCode())
                .status(status)
                .errorMessage(errorMessage)
                .build();
        return paymentRecordRepository.save(record);
    }
}
