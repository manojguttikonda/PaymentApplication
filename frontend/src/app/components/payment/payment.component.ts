import { Component, OnInit } from '@angular/core';
import { FormBuilder, FormGroup, Validators, ReactiveFormsModule, FormsModule } from '@angular/forms';
import { CommonModule } from '@angular/common';
import { AccountService } from '../../services/account.service';
import { PaymentService } from '../../services/payment.service';
import { Account, PaymentRecord, PaymentRequestDto } from '../../models/banking.models';

@Component({
  selector: 'app-payment',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, FormsModule],
  templateUrl: './payment.component.html',
  styleUrls: []
})
export class PaymentComponent implements OnInit {
  // Section 1: Account Lookup
  lookupAccountId: number | null = null;
  lookedUpAccount: Account | null = null;
  lookupLoading = false;
  lookupError = '';

  // Section 2: Submit Payment
  paymentForm!: FormGroup;
  paymentLoading = false;
  
  // Alerts / Banners
  successMessage = '';
  warningMessage = '';
  errorMessage = '';

  // Section 3: Payment History
  historyAccountId: number | null = null;
  paymentHistory: PaymentRecord[] = [];
  historyLoading = false;
  historyError = '';

  constructor(
    private fb: FormBuilder,
    private accountService: AccountService,
    private paymentService: PaymentService
  ) {}

  ngOnInit(): void {
    this.initForm();
    this.regenerateRequestId();
  }

  // Initialize Reactive Form
  initForm(): void {
    this.paymentForm = this.fb.group({
      requestId: ['', [Validators.required]],
      sourceAccountId: ['', [Validators.required, Validators.min(1)]],
      destinationAccountId: ['', [Validators.required, Validators.min(1)]],
      amount: ['', [Validators.required, Validators.min(0.01)]],
      currencyCode: ['', [Validators.required, Validators.minLength(3), Validators.maxLength(3)]]
    });

    // Enforce uppercase on currencyCode
    this.paymentForm.get('currencyCode')?.valueChanges.subscribe(val => {
      if (val) {
        this.paymentForm.get('currencyCode')?.setValue(val.toUpperCase(), { emitEvent: false });
      }
    });
  }

  // Generate UUID for Request ID
  generateUuid(): string {
    return 'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g, (c) => {
      const r = Math.random() * 16 | 0;
      const v = c === 'x' ? r : (r & 0x3 | 0x8);
      return v.toString(16);
    });
  }

  regenerateRequestId(): void {
    this.paymentForm.patchValue({
      requestId: this.generateUuid()
    });
  }

  // Section 1: Look Up Account
  lookupAccount(): void {
    if (!this.lookupAccountId) {
      this.lookupError = 'Please enter a valid Account ID';
      return;
    }

    this.lookupLoading = true;
    this.lookupError = '';
    this.lookedUpAccount = null;

    this.accountService.getAccount(this.lookupAccountId).subscribe({
      next: (account) => {
        this.lookedUpAccount = account;
        this.lookupLoading = false;
        
        // Auto-fill source account field in the payment form to help the user
        this.paymentForm.patchValue({
          sourceAccountId: account.accountId,
          currencyCode: account.currencyCode
        });

        // Auto-load history for this account
        this.historyAccountId = account.accountId;
        this.loadHistory();
      },
      error: (err) => {
        console.error(err);
        this.lookupLoading = false;
        if (err.status === 404) {
          this.lookupError = `Account with ID ${this.lookupAccountId} not found.`;
        } else {
          this.lookupError = 'An error occurred while fetching the account. Make sure the backend is running.';
        }
      }
    });
  }

  // Section 2: Submit Payment
  submitPayment(): void {
    if (this.paymentForm.invalid) {
      this.markFormTouched();
      return;
    }

    this.paymentLoading = true;
    this.clearAlerts();

    const dto: PaymentRequestDto = this.paymentForm.value;

    this.paymentService.submitPayment(dto).subscribe({
      next: (res) => {
        this.paymentLoading = false;
        
        if (res.status === 'SUCCESS') {
          this.successMessage = `Payment processed successfully! Payment ID: ${res.paymentId || 'N/A'}`;
          // Generate new request ID for next transaction to prevent accidental duplicate clicks
          this.regenerateRequestId();
        } else if (res.status === 'REJECTED') {
          this.warningMessage = `Payment REJECTED: ${res.errorMessage || 'Unknown reason'}`;
        } else if (res.status === 'DUPLICATE') {
          this.warningMessage = `Duplicate Payment Detected: ${res.errorMessage || 'This request ID was already processed.'}`;
        } else {
          this.warningMessage = `Payment finished with status ${res.status}: ${res.errorMessage}`;
        }

        // Refresh looked-up account details if the looked-up account was involved
        if (this.lookedUpAccount && (
          this.lookedUpAccount.accountId === dto.sourceAccountId || 
          this.lookedUpAccount.accountId === dto.destinationAccountId
        )) {
          this.refreshLookedUpAccount(this.lookedUpAccount.accountId);
        }

        // Refresh history for the source account or current active history account
        const accountToRefresh = this.historyAccountId || dto.sourceAccountId;
        this.historyAccountId = accountToRefresh;
        this.loadHistory();
      },
      error: (err) => {
        console.error(err);
        this.paymentLoading = false;
        if (err.error && err.error.message) {
          this.errorMessage = `HTTP ${err.status}: ${err.error.message}`;
        } else {
          this.errorMessage = `An unexpected HTTP error occurred. Code: ${err.status}.`;
        }
      }
    });
  }

  // Section 3: Load History
  loadHistory(): void {
    if (!this.historyAccountId) {
      this.historyError = 'Please enter an Account ID to load history';
      return;
    }

    this.historyLoading = true;
    this.historyError = '';
    this.paymentHistory = [];

    this.paymentService.getPaymentHistory(this.historyAccountId).subscribe({
      next: (history) => {
        this.paymentHistory = history;
        this.historyLoading = false;
      },
      error: (err) => {
        console.error(err);
        this.historyLoading = false;
        if (err.status === 404) {
          this.historyError = `Account ${this.historyAccountId} not found.`;
        } else {
          this.historyError = 'Failed to load payment history.';
        }
      }
    });
  }

  private refreshLookedUpAccount(accountId: number): void {
    this.accountService.getAccount(accountId).subscribe({
      next: (account) => {
        this.lookedUpAccount = account;
      },
      error: (err) => console.error('Failed to auto-refresh account balance', err)
    });
  }

  private markFormTouched(): void {
    Object.values(this.paymentForm.controls).forEach(control => {
      control.markAsTouched();
    });
  }

  private clearAlerts(): void {
    this.successMessage = '';
    this.warningMessage = '';
    this.errorMessage = '';
  }
}
