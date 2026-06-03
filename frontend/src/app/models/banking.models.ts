export interface Account {
  accountId: number;
  accountName: string;
  currencyCode: string;
  availableBalance: number;
}

export interface PaymentRequestDto {
  requestId: string;
  sourceAccountId: number;
  destinationAccountId: number;
  amount: number;
  currencyCode: string;
}

export interface PaymentResponseDto {
  paymentId?: number;
  requestId: string;
  status: 'SUCCESS' | 'FAILED' | 'DUPLICATE' | 'REJECTED';
  errorMessage?: string;
}

export interface PaymentRecord {
  paymentId: number;
  requestId: string;
  sourceAccountId: number;
  destinationAccountId: number;
  amount: number;
  currencyCode: string;
  status: 'SUCCESS' | 'FAILED' | 'DUPLICATE' | 'REJECTED';
  errorMessage?: string;
  createdTs: string;
}
