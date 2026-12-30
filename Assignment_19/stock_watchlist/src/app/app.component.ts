import { Component } from '@angular/core';
import { StockWatchlistComponent } from './stock-watchlist/stock-watchlist.component';

@Component({
  selector: 'app-root',
  imports: [StockWatchlistComponent],
  template: `<app-stock-watchlist />`,
  styles: [`:host { display: block; }`],
})
export class App {}