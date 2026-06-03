package com.banking.payment.controller;

import com.banking.payment.dto.AccountDto;
import com.banking.payment.dto.PaymentRecordDto;
import com.banking.payment.exception.ResourceNotFoundException;
import com.banking.payment.model.Account;
import com.banking.payment.model.PaymentRecord;
import com.banking.payment.repository.AccountRepository;
import com.banking.payment.repository.PaymentRecordRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/accounts")
@CrossOrigin(origins = "http://localhost:4200")
public class AccountController {

    private static final Logger log = LoggerFactory.getLogger(AccountController.class);

    private final AccountRepository accountRepository;
    private final PaymentRecordRepository paymentRecordRepository;

    public AccountController(AccountRepository accountRepository,
                             PaymentRecordRepository paymentRecordRepository) {
        this.accountRepository = accountRepository;
        this.paymentRecordRepository = paymentRecordRepository;
    }

    @GetMapping("/{accountId}")
    public ResponseEntity<AccountDto> getAccount(@PathVariable Long accountId) {
        log.info("Fetching account id={}", accountId);
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found: " + accountId));
        return ResponseEntity.ok(toDto(account));
    }

    @GetMapping("/{accountId}/payments")
    public ResponseEntity<List<PaymentRecordDto>> getPaymentHistory(@PathVariable Long accountId) {
        log.info("Fetching payment history for account id={}", accountId);
        // Verify account exists first
        accountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found: " + accountId));

        List<PaymentRecord> records = paymentRecordRepository
                .findBySourceAccountIdOrDestinationAccountIdOrderByCreatedTsDesc(accountId, accountId);

        List<PaymentRecordDto> dtos = records.stream().map(this::toDto).toList();
        return ResponseEntity.ok(dtos);
    }

    private AccountDto toDto(Account a) {
        return new AccountDto(a.getAccountId(), a.getAccountName(), a.getCurrencyCode(), a.getAvailableBalance());
    }

    private PaymentRecordDto toDto(PaymentRecord r) {
        return new PaymentRecordDto(
                r.getPaymentId(), r.getRequestId(),
                r.getSourceAccountId(), r.getDestinationAccountId(),
                r.getAmount(), r.getCurrencyCode(),
                r.getStatus().name(), r.getErrorMessage(), r.getCreatedTs()
        );
    }
}
