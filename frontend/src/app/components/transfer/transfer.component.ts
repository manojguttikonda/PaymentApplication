import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router, RouterLink } from '@angular/router';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { BankingService } from '../../services/banking.service';
import { Account, Payment } from '../../models/banking.models';

@Component({
  selector: 'app-transfer',
  standalone: true,
  imports: [CommonModule, RouterLink, ReactiveFormsModule],
  templateUrl: './transfer.component.html',
  styleUrls: []
})
export class TransferComponent implements OnInit {
  transferForm: FormGroup;
  accounts: Account[] = [];
  submitting = false;
  successMessage = '';
  errorMessage = '';
  lastPaymentResult: Payment | null = null;
  lastRequestPayload: any = null;

  constructor(
    private fb: FormBuilder,
    private bankingService: BankingService,
    private router: Router
  ) {
    this.transferForm = this.fb.group({
      sourceAccountNumber: ['', Validators.required],
      destinationAccountNumber: ['', Validators.required],
      amount: [50.00, [Validators.required, Validators.min(0.01)]],
      idempotencyKey: ['', Validators.required]
    });
  }

  ngOnInit(): void {
    this.generateNewIdempotencyKey();
    this.bankingService.getAccounts().subscribe({
      next: (data) => {
        this.accounts = data;
        if (data.length > 0) {
          this.transferForm.patchValue({ sourceAccountNumber: data[0].accountNumber });
        }
      },
      error: (err) => {
        console.error(err);
        this.errorMessage = 'Failed to load source accounts.';
      }
    });
  }

  generateNewIdempotencyKey(): void {
    const key = 'idem-' + Math.random().toString(36).substring(2, 15) + '-' + Date.now();
    this.transferForm.patchValue({ idempotencyKey: key });
    this.lastPaymentResult = null;
  }

  onSubmit(): void {
    if (this.transferForm.invalid) {
      return;
    }

    this.executePayment(this.transferForm.value);
  }

  executePayment(payload: any): void {
    this.submitting = true;
    this.errorMessage = '';
    this.successMessage = '';
    this.lastRequestPayload = payload;

    this.bankingService.submitPayment(payload).subscribe({
      next: (res) => {
        this.submitting = false;
        this.lastPaymentResult = res;
        if (res.status === 'SUCCESS') {
          this.successMessage = `Payment succeeded! Transaction ID: ${res.id}`;
        } else {
          this.errorMessage = `Payment failed: ${res.failureReason}`;
        }
      },
      error: (err) => {
        console.error(err);
        this.submitting = false;
        this.errorMessage = err.error?.message || 'An error occurred during payment processing.';
      }
    });
  }

  retryWithSameKey(): void {
    if (!this.lastRequestPayload) {
      return;
    }
    this.executePayment(this.lastRequestPayload);
  }
}
