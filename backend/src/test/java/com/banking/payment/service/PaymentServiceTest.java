package com.banking.payment.service;

import com.banking.payment.dto.PaymentRequestDto;
import com.banking.payment.dto.PaymentResponseDto;
import com.banking.payment.model.Account;
import com.banking.payment.model.PaymentRecord;
import com.banking.payment.model.PaymentRecord.Status;
import com.banking.payment.repository.AccountRepository;
import com.banking.payment.repository.PaymentRecordRepository;
import com.banking.payment.repository.PaymentRequestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock private AccountRepository accountRepository;
    @Mock private PaymentRequestRepository paymentRequestRepository;
    @Mock private PaymentRecordRepository paymentRecordRepository;

    @InjectMocks private PaymentService paymentService;

    private Account alice;
    private Account bob;

    @BeforeEach
    void setUp() {
        alice = Account.builder()
                .accountId(1001L)
                .accountName("Alice Savings")
                .currencyCode("CAD")
                .availableBalance(new BigDecimal("5000.00"))
                .build();

        bob = Account.builder()
                .accountId(1002L)
                .accountName("Bob Chequing")
                .currencyCode("CAD")
                .availableBalance(new BigDecimal("2000.00"))
                .build();

        // Default: no duplicate request exists
        lenient().when(paymentRecordRepository.findByRequestId(any())).thenReturn(Optional.empty());

        // Default: save returns an object with a generated ID
        lenient().when(paymentRecordRepository.save(any())).thenAnswer(inv -> {
            PaymentRecord r = inv.getArgument(0);
            PaymentRecord saved = PaymentRecord.builder()
                    .paymentId(99L)
                    .requestId(r.getRequestId())
                    .sourceAccountId(r.getSourceAccountId())
                    .destinationAccountId(r.getDestinationAccountId())
                    .amount(r.getAmount())
                    .currencyCode(r.getCurrencyCode())
                    .status(r.getStatus())
                    .errorMessage(r.getErrorMessage())
                    .createdTs(LocalDateTime.now())
                    .build();
            return saved;
        });
    }

    @Test
    void submitPayment_shouldReturnRejected_whenSourceAccountNotFound() {
        when(accountRepository.findById(1001L)).thenReturn(Optional.empty());
        PaymentRequestDto dto = validRequest();

        PaymentResponseDto result = paymentService.submitPayment(dto);

        assertThat(result.status()).isEqualTo("REJECTED");
        assertThat(result.errorMessage()).isEqualTo("Source account not found");
        verify(accountRepository, never()).save(any());
    }

    @Test
    void submitPayment_shouldReturnRejected_whenDestinationAccountNotFound() {
        when(accountRepository.findById(1001L)).thenReturn(Optional.of(alice));
        when(accountRepository.findById(1002L)).thenReturn(Optional.empty());
        PaymentRequestDto dto = validRequest();

        PaymentResponseDto result = paymentService.submitPayment(dto);

        assertThat(result.status()).isEqualTo("REJECTED");
        assertThat(result.errorMessage()).isEqualTo("Destination account not found");
        verify(accountRepository, never()).save(any());
    }

    @Test
    void submitPayment_shouldReturnRejected_whenAmountIsZero() {
        PaymentRequestDto dto = new PaymentRequestDto(
                "req-zero", 1001L, 1002L, BigDecimal.ZERO, "CAD");

        PaymentResponseDto result = paymentService.submitPayment(dto);

        assertThat(result.status()).isEqualTo("REJECTED");
        assertThat(result.errorMessage()).isEqualTo("Amount must be greater than zero");
        verify(accountRepository, never()).findById(any());
    }

    @Test
    void submitPayment_shouldReturnRejected_whenAmountIsNegative() {
        PaymentRequestDto dto = new PaymentRequestDto(
                "req-neg", 1001L, 1002L, new BigDecimal("-50.00"), "CAD");

        PaymentResponseDto result = paymentService.submitPayment(dto);

        assertThat(result.status()).isEqualTo("REJECTED");
        assertThat(result.errorMessage()).isEqualTo("Amount must be greater than zero");
        verify(accountRepository, never()).findById(any());
    }

    @Test
    void submitPayment_shouldReturnRejected_whenSameSourceAndDestination() {
        PaymentRequestDto dto = new PaymentRequestDto(
                "req-same", 1001L, 1001L, new BigDecimal("100.00"), "CAD");

        PaymentResponseDto result = paymentService.submitPayment(dto);

        assertThat(result.status()).isEqualTo("REJECTED");
        assertThat(result.errorMessage()).isEqualTo("Source and destination accounts cannot be the same");
        verify(accountRepository, never()).findById(any());
    }

    @Test
    void submitPayment_shouldReturnRejected_whenInsufficientFunds() {
        when(accountRepository.findById(1001L)).thenReturn(Optional.of(alice));
        when(accountRepository.findById(1002L)).thenReturn(Optional.of(bob));
        PaymentRequestDto dto = new PaymentRequestDto(
                "req-insuf", 1001L, 1002L, new BigDecimal("9999.00"), "CAD");

        PaymentResponseDto result = paymentService.submitPayment(dto);

        assertThat(result.status()).isEqualTo("REJECTED");
        assertThat(result.errorMessage()).isEqualTo("Insufficient funds");
        verify(accountRepository, never()).save(any());
    }

    @Test
    void submitPayment_shouldReturnRejected_whenCurrencyMismatch() {
        when(accountRepository.findById(1001L)).thenReturn(Optional.of(alice)); // CAD account
        when(accountRepository.findById(1002L)).thenReturn(Optional.of(bob));
        PaymentRequestDto dto = new PaymentRequestDto(
                "req-cur", 1001L, 1002L, new BigDecimal("100.00"), "USD"); // USD request

        PaymentResponseDto result = paymentService.submitPayment(dto);

        assertThat(result.status()).isEqualTo("REJECTED");
        assertThat(result.errorMessage()).isEqualTo("Currency mismatch");
        verify(accountRepository, never()).save(any());
    }

    @Test
    void submitPayment_shouldReturnDuplicate_whenRequestIdAlreadyExists() {
        PaymentRecord existing = PaymentRecord.builder()
                .paymentId(77L)
                .requestId("req-dup")
                .sourceAccountId(1001L)
                .destinationAccountId(1002L)
                .amount(new BigDecimal("100.00"))
                .currencyCode("CAD")
                .status(Status.SUCCESS)
                .createdTs(LocalDateTime.now())
                .build();
        when(paymentRecordRepository.findByRequestId("req-dup")).thenReturn(Optional.of(existing));

        PaymentRequestDto dto = new PaymentRequestDto(
                "req-dup", 1001L, 1002L, new BigDecimal("100.00"), "CAD");

        PaymentResponseDto result = paymentService.submitPayment(dto);

        assertThat(result.paymentId()).isEqualTo(77L);
        assertThat(result.status()).isEqualTo("SUCCESS");
        // No account mutations should occur
        verify(accountRepository, never()).findById(any());
        verify(accountRepository, never()).save(any());
    }

    @Test
    void submitPayment_shouldSucceed_andDeductBalanceFromSource() {
        when(accountRepository.findById(1001L)).thenReturn(Optional.of(alice));
        when(accountRepository.findById(1002L)).thenReturn(Optional.of(bob));
        when(accountRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(paymentRequestRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        PaymentRequestDto dto = validRequest(); // 100.00 CAD

        PaymentResponseDto result = paymentService.submitPayment(dto);

        assertThat(result.status()).isEqualTo("SUCCESS");
        assertThat(result.errorMessage()).isNull();

        // Verify balance was deducted from Alice and added to Bob
        ArgumentCaptor<Account> captor = ArgumentCaptor.forClass(Account.class);
        verify(accountRepository, times(2)).save(captor.capture());

        Account savedSource = captor.getAllValues().get(0);
        Account savedDest   = captor.getAllValues().get(1);
        assertThat(savedSource.getAvailableBalance()).isEqualByComparingTo("4900.00");
        assertThat(savedDest.getAvailableBalance()).isEqualByComparingTo("2100.00");
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private PaymentRequestDto validRequest() {
        return new PaymentRequestDto("req-ok", 1001L, 1002L, new BigDecimal("100.00"), "CAD");
    }
}
