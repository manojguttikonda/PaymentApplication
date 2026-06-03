import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Account, Payment, PaymentRequest, LoadAccountRequest } from '../models/banking.models';

@Injectable({
  providedIn: 'root'
})
export class BankingService {
  private baseUrl = 'http://localhost:8080/api';

  constructor(private http: HttpClient) {}

  getAccounts(): Observable<Account[]> {
    return this.http.get<Account[]>(`${this.baseUrl}/accounts`);
  }

  getAccount(accountNumber: string): Observable<Account> {
    return this.http.get<Account>(`${this.baseUrl}/accounts/${accountNumber}`);
  }

  loadAccount(request: LoadAccountRequest): Observable<Account> {
    return this.http.post<Account>(`${this.baseUrl}/accounts/load`, request);
  }

  submitPayment(request: PaymentRequest): Observable<Payment> {
    return this.http.post<Payment>(`${this.baseUrl}/payments`, request);
  }

  getPaymentHistory(): Observable<Payment[]> {
    return this.http.get<Payment[]>(`${this.baseUrl}/payments`);
  }
}
