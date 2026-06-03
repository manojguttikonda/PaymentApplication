import { Routes } from '@angular/router';
import { DashboardComponent } from './components/dashboard/dashboard.component';
import { LoadAccountComponent } from './components/load-account/load-account.component';
import { TransferComponent } from './components/transfer/transfer.component';

export const routes: Routes = [
  { path: '', redirectTo: 'dashboard', pathMatch: 'full' },
  { path: 'dashboard', component: DashboardComponent },
  { path: 'load', component: LoadAccountComponent },
  { path: 'transfer', component: TransferComponent },
  { path: '**', redirectTo: 'dashboard' }
];
