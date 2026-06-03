package com.banking.payment.service;

import com.banking.payment.exception.AccountNotFoundException;
import com.banking.payment.exception.IdempotencyConflictException;
import com.banking.payment.exception.InsufficientFundsException;
import com.banking.payment.exception.InvalidPaymentException;
import com.banking.payment.model.Account;
import com.banking.payment.model.Payment;
import com.banking.payment.model.PaymentRequest;
import com.banking.payment.repository.AccountRepository;
import com.banking.payment.repository.PaymentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final AccountRepository accountRepository;
    private final PaymentRepository paymentRepository;
    private final AwsService awsService;

    public PaymentService(AccountRepository accountRepository, PaymentRepository paymentRepository, AwsService awsService) {
        this.accountRepository = accountRepository;
        this.paymentRepository = paymentRepository;
        this.awsService = awsService;
    }

    public List<Account> getAllAccounts() {
        return accountRepository.findAll();
    }

    public Account getAccountByNumber(String accountNumber) {
        return accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new AccountNotFoundException("Account " + accountNumber + " not found."));
    }

    @Transactional
    public Account loadBalance(String accountNumber, BigDecimal amount) {
        log.info("Loading balance of {} into account {}", amount, accountNumber);
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Load amount must be greater than zero.");
        }
        Account account = accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new AccountNotFoundException("Account " + accountNumber + " not found."));
        
        account.setBalance(account.getBalance().add(amount));
        return accountRepository.save(account);
    }

    @Transactional(noRollbackFor = {InsufficientFundsException.class, InvalidPaymentException.class})
    public Payment processPayment(PaymentRequest request) {
        log.info("Processing payment request. Idempotency Key: {}, Amount: {}", request.idempotencyKey(), request.amount());

        // 1. Idempotency Check
        Optional<Payment> existingPaymentOpt = paymentRepository.findByIdempotencyKey(request.idempotencyKey());
        if (existingPaymentOpt.isPresent()) {
            Payment existingPayment = existingPaymentOpt.get();
            // Verify transaction details match
            if (!existingPayment.getSourceAccountNumber().equals(request.sourceAccountNumber()) ||
                !existingPayment.getDestinationAccountNumber().equals(request.destinationAccountNumber()) ||
                existingPayment.getAmount().compareTo(request.amount()) != 0) {
                log.warn("Idempotency conflict for key: {}", request.idempotencyKey());
                throw new IdempotencyConflictException("Conflict: Idempotency key already used for a different payment request.");
            }
            log.info("Returning cached payment for idempotency key: {}", request.idempotencyKey());
            return existingPayment;
        }

        // Create a new Payment record in PENDING state
        String paymentId = UUID.randomUUID().toString();
        Payment payment = new Payment(
                paymentId,
                request.sourceAccountNumber(),
                request.destinationAccountNumber(),
                request.amount(),
                Payment.Status.PENDING,
                request.idempotencyKey()
        );

        // 2. Business Validations
        if (request.sourceAccountNumber().equals(request.destinationAccountNumber())) {
            payment.setStatus(Payment.Status.FAILED);
            payment.setFailureReason("Source and destination accounts cannot be the same.");
            paymentRepository.save(payment);
            awsService.publishPaymentEvent(paymentId, request.sourceAccountNumber(), request.destinationAccountNumber(), request.amount(), "FAILED");
            throw new InvalidPaymentException("Source and destination accounts cannot be the same.");
        }

        Account sourceAccount = accountRepository.findByAccountNumber(request.sourceAccountNumber())
                .orElseThrow(() -> new AccountNotFoundException("Source account " + request.sourceAccountNumber() + " not found."));

        Account destinationAccount = accountRepository.findByAccountNumber(request.destinationAccountNumber())
                .orElseThrow(() -> new AccountNotFoundException("Destination account " + request.destinationAccountNumber() + " not found."));

        if (sourceAccount.getBalance().compareTo(request.amount()) < 0) {
            payment.setStatus(Payment.Status.FAILED);
            payment.setFailureReason("Insufficient funds.");
            paymentRepository.save(payment);
            awsService.publishPaymentEvent(paymentId, request.sourceAccountNumber(), request.destinationAccountNumber(), request.amount(), "FAILED");
            throw new InsufficientFundsException("Insufficient balance in source account.");
        }

        // 3. Execute Transfer
        sourceAccount.setBalance(sourceAccount.getBalance().subtract(request.amount()));
        destinationAccount.setBalance(destinationAccount.getBalance().add(request.amount()));

        accountRepository.save(sourceAccount);
        accountRepository.save(destinationAccount);

        payment.setStatus(Payment.Status.SUCCESS);
        Payment savedPayment = paymentRepository.save(payment);

        log.info("Payment completed successfully. ID: {}", paymentId);

        // 4. AWS LocalStack notifications/exports
        awsService.publishPaymentEvent(paymentId, request.sourceAccountNumber(), request.destinationAccountNumber(), request.amount(), "SUCCESS");
        
        String receiptContent = String.format(
                "=== DIGITAL BANKING PAYMENT RECEIPT ===\n" +
                "Payment ID: %s\n" +
                "Status: SUCCESS\n" +
                "Source Account: %s\n" +
                "Destination Account: %s\n" +
                "Amount: $%s\n" +
                "Date: %s\n" +
                "Idempotency Key: %s\n" +
                "======================================",
                paymentId,
                request.sourceAccountNumber(),
                request.destinationAccountNumber(),
                request.amount().toString(),
                savedPayment.getPaymentDate().toString(),
                request.idempotencyKey()
        );
        awsService.uploadPaymentReceipt(paymentId, receiptContent);

        return savedPayment;
    }

    public List<Payment> getPaymentHistory() {
        return paymentRepository.findAllByOrderByPaymentDateDesc();
    }
}
