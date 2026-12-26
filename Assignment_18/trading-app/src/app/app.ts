import { Component } from '@angular/core';
import { TradingDashboardComponent } from './components/trading-dashboard/trading-dashboard.component';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [TradingDashboardComponent],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {}