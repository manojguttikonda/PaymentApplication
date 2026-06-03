package com.banking.payment.controller;

import com.banking.payment.model.Account;
import com.banking.payment.model.LoadAccountRequest;
import com.banking.payment.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/accounts")
@CrossOrigin(origins = "*")
public class AccountController {

    private final PaymentService paymentService;

    public AccountController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @GetMapping
    public ResponseEntity<List<Account>> getAccounts() {
        return ResponseEntity.ok(paymentService.getAllAccounts());
    }

    @GetMapping("/{accountNumber}")
    public ResponseEntity<Account> getAccount(@PathVariable String accountNumber) {
        return ResponseEntity.ok(paymentService.getAccountByNumber(accountNumber));
    }

    @PostMapping("/load")
    public ResponseEntity<Account> loadAccount(@Valid @RequestBody LoadAccountRequest request) {
        Account updatedAccount = paymentService.loadBalance(request.accountNumber(), request.amount());
        return ResponseEntity.ok(updatedAccount);
    }
}
