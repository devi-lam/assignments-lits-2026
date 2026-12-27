import { Component } from '@angular/core';
import { TradingDashboardComponent } from './components/trading-dashboard/trading-dashboard.component';
import { PortfolioViewerComponent } from './components/portfolio-viewer/portfolio-viewer.component';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [TradingDashboardComponent, PortfolioViewerComponent],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {}