package com.banking.payment.controller;

import com.banking.payment.dto.PaymentRequestDto;
import com.banking.payment.dto.PaymentResponseDto;
import com.banking.payment.service.PaymentService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments")
@CrossOrigin(origins = "http://localhost:4200")
public class PaymentController {

    private static final Logger log = LoggerFactory.getLogger(PaymentController.class);

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping
    public ResponseEntity<PaymentResponseDto> submitPayment(@Valid @RequestBody PaymentRequestDto request) {
        log.info("Received POST /api/payments for requestId={}", request.requestId());
        PaymentResponseDto response = paymentService.submitPayment(request);
        return ResponseEntity.ok(response);
    }
}
