import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { PaymentRequestDto, PaymentResponseDto, PaymentRecord } from '../models/banking.models';
import { environment } from '../../environments/environment';

@Injectable({
  providedIn: 'root'
})
export class PaymentService {
  private baseApiUrl = environment.apiUrl;

  constructor(private http: HttpClient) {}

  submitPayment(dto: PaymentRequestDto): Observable<PaymentResponseDto> {
    return this.http.post<PaymentResponseDto>(`${this.baseApiUrl}/payments`, dto);
  }

  getPaymentHistory(accountId: number): Observable<PaymentRecord[]> {
    return this.http.get<PaymentRecord[]>(`${this.baseApiUrl}/accounts/${accountId}/payments`);
  }
}
