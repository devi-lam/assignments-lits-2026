import { ChangeDetectorRef, Component, OnDestroy, OnInit, inject } from '@angular/core';
import { CurrencyPipe, NgFor } from '@angular/common';

interface Holding {
  symbol: string;
  shares: number;
  buyPrice: number;
  price: number;
  previousPrice: number;
}

@Component({
  selector: 'app-trading-dashboard',
  standalone: true,
  imports: [NgFor, CurrencyPipe],
  templateUrl: './trading-dashboard.component.html',
  styleUrl: './trading-dashboard.component.css',
})
export class TradingDashboardComponent implements OnInit, OnDestroy {
  private cdr = inject(ChangeDetectorRef);
  private timerId?: ReturnType<typeof setInterval>;

  // Harga contoh, bukan harga pasar asli
  stocks: Holding[] = [
    { symbol: 'AAPL', shares: 10, buyPrice: 180, price: 190, previousPrice: 190 },
    { symbol: 'GOOGL', shares: 8, buyPrice: 150, price: 145, previousPrice: 145 },
    { symbol: 'MSFT', shares: 5, buyPrice: 390, price: 410, previousPrice: 410 },
    { symbol: 'TSLA', shares: 6, buyPrice: 260, price: 250, previousPrice: 250 },
  ];

  ngOnInit(): void {
    this.timerId = setInterval(() => this.updatePrices(), 3000);
  }

  ngOnDestroy(): void {
    clearInterval(this.timerId); // hentikan timer saat komponen ditutup
  }

  updatePrices(): void {
    this.stocks = this.stocks.map((s) => {
      const change = (Math.random() - 0.5) * 0.02; // antara -1% dan +1%
      const price = Math.round(s.price * (1 + change) * 100) / 100;
      return { ...s, previousPrice: s.price, price };
    });
    this.cdr.markForCheck(); // agar tampilan diperbarui, juga pada mode zoneless
  }

  getTotalValue(): number {
    return this.stocks.reduce((sum, s) => sum + s.price * s.shares, 0);
  }

  getTotalInvestment(): number {
    return this.stocks.reduce((sum, s) => sum + s.buyPrice * s.shares, 0);
  }

  getTotalProfitLoss(): number {
    return this.getTotalValue() - this.getTotalInvestment();
  }

  getProfitLoss(s: Holding): number {
    return (s.price - s.buyPrice) * s.shares;
  }
}