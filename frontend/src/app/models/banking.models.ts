export interface Account {
  id: string;
  accountNumber: string;
  ownerName: string;
  balance: number;
  createdAt: string;
  updatedAt: string;
}

export interface Payment {
  id: string;
  sourceAccountNumber: string;
  destinationAccountNumber: string;
  amount: number;
  status: 'SUCCESS' | 'FAILED' | 'PENDING';
  idempotencyKey: string;
  paymentDate: string;
  failureReason?: string;
}

export interface PaymentRequest {
  sourceAccountNumber: string;
  destinationAccountNumber: string;
  amount: number;
  idempotencyKey: string;
}

export interface LoadAccountRequest {
  accountNumber: string;
  amount: number;
}
