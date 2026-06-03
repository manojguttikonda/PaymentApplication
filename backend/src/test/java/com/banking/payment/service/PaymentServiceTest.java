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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class PaymentServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private PaymentRepository paymentRepository;

    private FakeAwsService fakeAwsService;
    private PaymentService paymentService;

    private Account sourceAccount;
    private Account destAccount;

    // A fake implementation to avoid byte-buddy issues on JDK 25+
    private static class FakeAwsService extends AwsService {
        boolean eventPublished = false;
        boolean receiptUploaded = false;
        String lastStatus = null;

        public FakeAwsService() {
            super(null, null);
        }

        @Override
        public void init() {
            // No-op
        }

        @Override
        public void publishPaymentEvent(String paymentId, String source, String dest, BigDecimal amount, String status) {
            this.eventPublished = true;
            this.lastStatus = status;
        }

        @Override
        public void uploadPaymentReceipt(String paymentId, String content) {
            this.receiptUploaded = true;
        }
    }

    @BeforeEach
    void setUp() {
        fakeAwsService = new FakeAwsService();
        paymentService = new PaymentService(accountRepository, paymentRepository, fakeAwsService);
        sourceAccount = new Account("acc-1", "111111", "John Doe", new BigDecimal("100.00"));
        destAccount = new Account("acc-2", "222222", "Jane Smith", new BigDecimal("50.00"));
    }

    @Test
    void processPayment_Success() {
        // Arrange
        PaymentRequest request = new PaymentRequest("111111", "222222", new BigDecimal("20.00"), "key-123");
        when(paymentRepository.findByIdempotencyKey("key-123")).thenReturn(Optional.empty());
        when(accountRepository.findByAccountNumber("111111")).thenReturn(Optional.of(sourceAccount));
        when(accountRepository.findByAccountNumber("222222")).thenReturn(Optional.of(destAccount));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        Payment result = paymentService.processPayment(request);

        // Assert
        assertNotNull(result);
        assertEquals(Payment.Status.SUCCESS, result.getStatus());
        assertEquals(new BigDecimal("80.00"), sourceAccount.getBalance());
        assertEquals(new BigDecimal("70.00"), destAccount.getBalance());
        assertEquals("key-123", result.getIdempotencyKey());

        verify(accountRepository, times(1)).save(sourceAccount);
        verify(accountRepository, times(1)).save(destAccount);
        assertTrue(fakeAwsService.eventPublished);
        assertEquals("SUCCESS", fakeAwsService.lastStatus);
        assertTrue(fakeAwsService.receiptUploaded);
    }

    @Test
    void processPayment_InsufficientFunds_ThrowsException() {
        // Arrange
        PaymentRequest request = new PaymentRequest("111111", "222222", new BigDecimal("150.00"), "key-124");
        when(paymentRepository.findByIdempotencyKey("key-124")).thenReturn(Optional.empty());
        when(accountRepository.findByAccountNumber("111111")).thenReturn(Optional.of(sourceAccount));
        when(accountRepository.findByAccountNumber("222222")).thenReturn(Optional.of(destAccount));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act & Assert
        assertThrows(InsufficientFundsException.class, () -> paymentService.processPayment(request));

        // Balances should not change
        assertEquals(new BigDecimal("100.00"), sourceAccount.getBalance());
        assertEquals(new BigDecimal("50.00"), destAccount.getBalance());

        // A failed payment record should be written
        verify(paymentRepository, times(1)).save(argThat(payment -> payment.getStatus() == Payment.Status.FAILED));
        assertTrue(fakeAwsService.eventPublished);
        assertEquals("FAILED", fakeAwsService.lastStatus);
    }

    @Test
    void processPayment_SameAccounts_ThrowsException() {
        // Arrange
        PaymentRequest request = new PaymentRequest("111111", "111111", new BigDecimal("10.00"), "key-125");
        when(paymentRepository.findByIdempotencyKey("key-125")).thenReturn(Optional.empty());
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act & Assert
        assertThrows(InvalidPaymentException.class, () -> paymentService.processPayment(request));
        verify(paymentRepository, times(1)).save(argThat(payment -> payment.getStatus() == Payment.Status.FAILED));
        assertTrue(fakeAwsService.eventPublished);
        assertEquals("FAILED", fakeAwsService.lastStatus);
    }

    @Test
    void processPayment_IdempotencyKeyMatch_ReturnsCached() {
        // Arrange
        PaymentRequest request = new PaymentRequest("111111", "222222", new BigDecimal("20.00"), "key-123");
        Payment existingPayment = new Payment("id-123", "111111", "222222", new BigDecimal("20.00"), Payment.Status.SUCCESS, "key-123");
        when(paymentRepository.findByIdempotencyKey("key-123")).thenReturn(Optional.of(existingPayment));

        // Act
        Payment result = paymentService.processPayment(request);

        // Assert
        assertEquals(existingPayment, result);
        verify(accountRepository, never()).findByAccountNumber(any());
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void processPayment_IdempotencyConflict_ThrowsException() {
        // Arrange
        PaymentRequest request = new PaymentRequest("111111", "222222", new BigDecimal("30.00"), "key-123"); // Amount differs
        Payment existingPayment = new Payment("id-123", "111111", "222222", new BigDecimal("20.00"), Payment.Status.SUCCESS, "key-123");
        when(paymentRepository.findByIdempotencyKey("key-123")).thenReturn(Optional.of(existingPayment));

        // Act & Assert
        assertThrows(IdempotencyConflictException.class, () -> paymentService.processPayment(request));
    }

    @Test
    void loadBalance_Success() {
        // Arrange
        when(accountRepository.findByAccountNumber("111111")).thenReturn(Optional.of(sourceAccount));
        when(accountRepository.save(any(Account.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        Account result = paymentService.loadBalance("111111", new BigDecimal("50.00"));

        // Assert
        assertNotNull(result);
        assertEquals(new BigDecimal("150.00"), result.getBalance());
        verify(accountRepository, times(1)).save(sourceAccount);
    }

    @Test
    void loadBalance_AccountNotFound_ThrowsException() {
        // Arrange
        when(accountRepository.findByAccountNumber("999999")).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(AccountNotFoundException.class, () -> paymentService.loadBalance("999999", new BigDecimal("50.00")));
    }
}
