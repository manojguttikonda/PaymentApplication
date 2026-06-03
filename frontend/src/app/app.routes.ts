import { Routes } from '@angular/router';
import { PaymentComponent } from './components/payment/payment.component';

export const routes: Routes = [
  { path: '', redirectTo: 'dashboard', pathMatch: 'full' },
  { path: 'dashboard', component: PaymentComponent },
  { path: '**', redirectTo: 'dashboard' }
];
