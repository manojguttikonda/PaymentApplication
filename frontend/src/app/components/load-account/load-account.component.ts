import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router, RouterLink } from '@angular/router';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { BankingService } from '../../services/banking.service';
import { Account } from '../../models/banking.models';

@Component({
  selector: 'app-load-account',
  standalone: true,
  imports: [CommonModule, RouterLink, ReactiveFormsModule],
  templateUrl: './load-account.component.html',
  styleUrls: []
})
export class LoadAccountComponent implements OnInit {
  loadForm: FormGroup;
  accounts: Account[] = [];
  submitting = false;
  successMessage = '';
  errorMessage = '';

  constructor(
    private fb: FormBuilder,
    private bankingService: BankingService,
    private router: Router
  ) {
    this.loadForm = this.fb.group({
      accountNumber: ['', Validators.required],
      amount: [100.00, [Validators.required, Validators.min(0.01)]]
    });
  }

  ngOnInit(): void {
    this.bankingService.getAccounts().subscribe({
      next: (data) => {
        this.accounts = data;
        if (data.length > 0) {
          this.loadForm.patchValue({ accountNumber: data[0].accountNumber });
        }
      },
      error: (err) => {
        console.error(err);
        this.errorMessage = 'Failed to load accounts for selection.';
      }
    });
  }

  onSubmit(): void {
    if (this.loadForm.invalid) {
      return;
    }

    this.submitting = true;
    this.errorMessage = '';
    this.successMessage = '';

    const payload = this.loadForm.value;
    this.bankingService.loadAccount(payload).subscribe({
      next: (updatedAccount) => {
        this.submitting = false;
        this.successMessage = `Successfully deposited funds. New balance for Account ${updatedAccount.accountNumber} is $${updatedAccount.balance.toFixed(2)}`;
        setTimeout(() => {
          this.router.navigate(['/dashboard']);
        }, 2000);
      },
      error: (err) => {
        console.error(err);
        this.submitting = false;
        this.errorMessage = err.error?.message || 'Failed to complete fund deposit. Please try again.';
      }
    });
  }
}
