import {
  ChangeDetectionStrategy,
  ChangeDetectorRef,
  Component,
  OnDestroy,
  OnInit,
  inject,
} from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Subscription, interval } from 'rxjs';
import { Stock } from './stock.model';

@Component({
  selector: 'app-stock-watchlist',
  changeDetection: ChangeDetectionStrategy.Eager,
  imports: [FormsModule, DecimalPipe],
  templateUrl: './stock-watchlist.component.html',
  styleUrl: './stock-watchlist.component.css',
})
export class StockWatchlistComponent implements OnInit, OnDestroy {
  private readonly cdr = inject(ChangeDetectorRef);
  private priceSubscription?: Subscription;

  searchTerm = '';
  watchedOnly = false;
  selectedSymbol: string | null = null;
  isLive = false;

  stocks: Stock[] = [
    this.createStock('BBCA', 'Bank Central Asia', 8500),
    this.createStock('BBRI', 'Bank Rakyat Indonesia', 4200),
    this.createStock('TLKM', 'Telkom Indonesia', 3100),
    this.createStock('ASII', 'Astra International', 5200),
    this.createStock('ANTM', 'Aneka Tambang', 1800),
  ];

  get filteredStocks(): Stock[] {
    const term = this.searchTerm.trim().toLowerCase();
    return this.stocks.filter(
      (s) =>
        (!this.watchedOnly || s.watched) &&
        `${s.symbol} ${s.name}`.toLowerCase().includes(term),
    );
  }

  get watchedCount(): number {
    return this.stocks.filter((s) => s.watched).length;
  }

  ngOnInit(): void {
    this.startUpdates();
  }

  ngOnDestroy(): void {
    this.stopUpdates();
  }

  toggleLive(): void {
    if (this.isLive) {
      this.stopUpdates();
    } else {
      this.startUpdates();
    }
  }

  toggleWatch(stock: Stock): void {
    stock.watched = !stock.watched;
  }

  select(stock: Stock): void {
    this.selectedSymbol = this.selectedSymbol === stock.symbol ? null : stock.symbol;
  }

  changePercent(stock: Stock): number {
    return ((stock.price - stock.open) / stock.open) * 100;
  }

  // Panjang bar: besar perubahan, 5% = lebar penuh
  barWidth(stock: Stock): number {
    return Math.min(Math.abs(this.changePercent(stock)) * 20, 100);
  }

  private createStock(symbol: string, name: string, price: number): Stock {
    return { symbol, name, open: price, price, direction: 'flat', watched: false };
  }

  private startUpdates(): void {
    this.stopUpdates(); // cegah subscription ganda
    this.isLive = true;
    this.priceSubscription = interval(1500).subscribe(() => {
      this.updatePrices();
      this.cdr.markForCheck(); // diperlukan pada aplikasi zoneless
    });
  }

  private stopUpdates(): void {
    this.priceSubscription?.unsubscribe();
    this.priceSubscription = undefined;
    this.isLive = false;
  }

  private updatePrices(): void {
    this.stocks = this.stocks.map((stock) => {
      const raw = stock.price * (1 + (Math.random() - 0.5) * 0.02); // maks ±1%
      // Pembulatan sederhana ke kelipatan harga
      const step = stock.price >= 5000 ? 25 : stock.price >= 2000 ? 10 : 5;
      const price = Math.max(step, Math.round(raw / step) * step);
      const direction =
        price > stock.price ? 'up' : price < stock.price ? 'down' : 'flat';
      return { ...stock, price, direction };
    });
  }
}