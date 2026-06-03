import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { BankingService } from '../../services/banking.service';
import { Account, Payment } from '../../models/banking.models';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './dashboard.component.html',
  styleUrls: []
})
export class DashboardComponent implements OnInit {
  accounts: Account[] = [];
  transactions: Payment[] = [];
  loadingAccounts = true;
  loadingTransactions = true;
  errorMessage = '';

  constructor(private bankingService: BankingService) {}

  ngOnInit(): void {
    this.fetchAccounts();
    this.fetchTransactions();
  }

  fetchAccounts(): void {
    this.bankingService.getAccounts().subscribe({
      next: (data) => {
        this.accounts = data;
        this.loadingAccounts = false;
      },
      error: (err) => {
        console.error(err);
        this.errorMessage = 'Failed to load accounts. Make sure the backend service is running.';
        this.loadingAccounts = false;
      }
    });
  }

  fetchTransactions(): void {
    this.bankingService.getPaymentHistory().subscribe({
      next: (data) => {
        this.transactions = data;
        this.loadingTransactions = false;
      },
      error: (err) => {
        console.error(err);
        this.loadingTransactions = false;
      }
    });
  }
}
