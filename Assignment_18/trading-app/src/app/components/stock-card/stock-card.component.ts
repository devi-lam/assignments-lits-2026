import { Component, Input } from '@angular/core';
import { CurrencyPipe, DecimalPipe } from '@angular/common';

@Component({
  selector: 'app-stock-card',
  standalone: true,
  imports: [CurrencyPipe, DecimalPipe],
  templateUrl: './stock-card.component.html',
  styleUrl: './stock-card.component.css',
})
export class StockCardComponent {
  // Data saham yang dikirim dari komponen induk
  @Input({ required: true }) symbol!: string;
  @Input({ required: true }) companyName!: string;
  @Input({ required: true }) currentPrice!: number;
  @Input({ required: true }) previousClose!: number;
  @Input() volume = 0;

  // Selisih harga = harga sekarang - harga penutupan sebelumnya
  get priceChange(): number {
    return this.currentPrice - this.previousClose;
  }

  // Persentase perubahan (dicegah agar tidak dibagi nol)
  get percentChange(): number {
    if (this.previousClose === 0) return 0;
    return (this.priceChange / this.previousClose) * 100;
  }

  get trend(): 'gain' | 'loss' | 'flat' {
    if (this.priceChange > 0) return 'gain';
    if (this.priceChange < 0) return 'loss';
    return 'flat';
  }

  get arrow(): string {
    return { gain: '▲', loss: '▼', flat: '■' }[this.trend];
  }

  get sign(): string {
    return this.priceChange > 0 ? '+' : '';
  }
}