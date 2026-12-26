import { Component } from '@angular/core';
import { CurrencyPipe, DecimalPipe, NgFor, NgIf } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { StockCardComponent } from '../stock-card/stock-card.component';

export interface Stock {
  symbol: string;
  companyName: string;
  currentPrice: number;
  previousClose: number;
  volume: number;
  quantity: number; // jumlah lembar yang dimiliki
  buyPrice: number; // harga beli per lembar
}

@Component({
  selector: 'app-portfolio-viewer',
  standalone: true,
  imports: [NgFor, NgIf, FormsModule, CurrencyPipe, DecimalPipe, StockCardComponent],
  templateUrl: './portfolio-viewer.component.html',
  styleUrl: './portfolio-viewer.component.css',
})
export class PortfolioViewerComponent {
  // Data contoh (bukan harga pasar asli)
  stocks: Stock[] = [
    { symbol: 'BBCA', companyName: 'Bank Central Asia Tbk', currentPrice: 9850, previousClose: 9700, volume: 52340000, quantity: 500, buyPrice: 9200 },
    { symbol: 'TLKM', companyName: 'Telkom Indonesia Tbk', currentPrice: 2710, previousClose: 2780, volume: 81200000, quantity: 1000, buyPrice: 3100 },
  ];

  newStock = this.emptyStock();
  error = '';

  get totalValue(): number {
    return this.stocks.reduce((sum, s) => sum + s.currentPrice * s.quantity, 0);
  }

  get totalCost(): number {
    return this.stocks.reduce((sum, s) => sum + s.buyPrice * s.quantity, 0);
  }

  get totalProfitLoss(): number {
    return this.totalValue - this.totalCost;
  }

  get profitLossPercent(): number {
    return this.totalCost === 0 ? 0 : (this.totalProfitLoss / this.totalCost) * 100;
  }

  addStock(): void {
    const s = this.newStock;
    const symbol = s.symbol.trim().toUpperCase();
    const companyName = s.companyName.trim();
    const positive = [s.currentPrice, s.previousClose, s.quantity, s.buyPrice];

    if (!symbol || !companyName || positive.some((n) => !n || n <= 0) || s.volume == null || s.volume < 0) {
      this.error = 'Isi semua kolom. Harga dan jumlah harus lebih dari 0.';
      return;
    }
    if (this.stocks.some((item) => item.symbol === symbol)) {
      this.error = `Saham ${symbol} sudah ada di portofolio.`;
      return;
    }

    this.stocks = [...this.stocks, { ...s, symbol, companyName }];
    this.newStock = this.emptyStock();
    this.error = '';
  }

  removeStock(symbol: string): void {
    this.stocks = this.stocks.filter((s) => s.symbol !== symbol);
  }

  private emptyStock(): Stock {
    return { symbol: '', companyName: '', currentPrice: 0, previousClose: 0, volume: 0, quantity: 0, buyPrice: 0 };
  }
}