// js/app.js
class TradingDashboard {
    constructor() {
        this.watchlist = [];
        this.searchQuery = '';
        this.refreshInterval = null;
        this.isRefreshing = false;
        this.init();
    }

    async init() {
        this.loadWatchlist();
        this.attachEventListeners();
        await this.refreshPrices();
        this.startAutoRefresh();
    }

    attachEventListeners() {
        document.getElementById('stock-search').addEventListener('input', (event) => {
            this.searchQuery = event.target.value.trim().toLowerCase();
            this.renderWatchlist();
        });

        document.getElementById('stock-container').addEventListener('click', (event) => {
            const button = event.target.closest('.remove-stock');
            if (button) this.removeFromWatchlist(button.dataset.symbol);
        });

        document.getElementById('refresh-button').addEventListener('click', () => {
            this.refreshPrices();
        });
    }

    removeFromWatchlist(symbol) {
        this.watchlist = this.watchlist.filter((stock) => stock.symbol !== symbol);
        this.saveWatchlist();
        this.renderWatchlist();
    }

    async refreshPrices() {
        if (this.watchlist.length === 0 || this.isRefreshing) {
            this.renderWatchlist();
            return;
        }

        this.isRefreshing = true;
        const refreshButton = document.getElementById('refresh-button');
        refreshButton.classList.add('spinning');
        const stocks = [...this.watchlist];
        try {
            const results = await Promise.allSettled(
                stocks.map((stock) => fetchStockPrice(stock.symbol))
            );
            const failedSymbols = [];

            results.forEach((result, index) => {
                const currentIndex = this.watchlist.findIndex(
                    (stock) => stock.symbol === stocks[index].symbol
                );
                if (currentIndex === -1) return;

                if (result.status === 'fulfilled') {
                    this.watchlist[currentIndex] = result.value;
                } else {
                    failedSymbols.push(stocks[index].symbol);
                }
            });

            this.saveWatchlist();
            this.renderWatchlist();
            if (failedSymbols.length > 0) {
                this.showNotice(`Unable to refresh: ${failedSymbols.join(', ')}.`);
            }
        } finally {
            this.isRefreshing = false;
            refreshButton.classList.remove('spinning');
        }
    }

    escapeHtml(value) {
        return String(value)
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;')
            .replace(/'/g, '&#039;');
    }

    renderSparkline(changePercent) {
        const positive = changePercent >= 0;
        const color = positive ? '#21c58a' : '#f06a75';
        const points = positive
            ? '2,29 16,25 29,27 42,18 56,21 70,12 84,15 98,6'
            : '2,8 16,12 29,10 42,19 56,16 70,25 84,22 98,31';
        return `<svg class="sparkline" viewBox="0 0 100 36" aria-label="${positive ? 'Up' : 'Down'} trend">
            <polyline points="${points}" fill="none" stroke="${color}" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"/>
        </svg>`;
    }

    renderWatchlist() {
        const container = document.getElementById('stock-container');

        if (this.watchlist.length === 0) {
            container.innerHTML = `
                <div class="empty-state">
                    <div class="empty-icon">↗</div>
                    <strong>Your watchlist is empty</strong>
                    <span>Add a symbol above to start tracking.</span>
                </div>`;
            return;
        }

        const visibleStocks = this.watchlist.filter((stock) =>
            `${stock.symbol} ${stock.name || ''}`.toLowerCase().includes(this.searchQuery)
        );
        if (visibleStocks.length === 0) {
            container.innerHTML = `
                <div class="empty-state">
                    <strong>No matching stocks</strong>
                    <span>Try a different symbol or company name.</span>
                </div>`;
            return;
        }

        container.innerHTML = visibleStocks.map((stock) => {
            const positive = stock.change >= 0;
            const direction = positive ? 'positive' : 'negative';
            const symbol = this.escapeHtml(stock.symbol);
            const time = new Date(stock.timestamp).toLocaleTimeString([], {
                hour: '2-digit',
                minute: '2-digit'
            });
            return `
                <div class="stock-row" role="row">
                    <div class="asset" role="cell">
                        <span class="asset-logo">${symbol.slice(0, 1)}</span>
                        <div><strong>${symbol}</strong><small>${this.escapeHtml(stock.name || 'US EQUITY')} · ${time}</small></div>
                    </div>
                    <strong class="asset-price" role="cell">$${Number(stock.price).toFixed(2)}</strong>
                    <div class="asset-change ${direction}" role="cell">
                        <strong>${positive ? '+' : ''}${Number(stock.change).toFixed(2)}</strong>
                        <small>${positive ? '+' : ''}${Number(stock.changePercent).toFixed(2)}%</small>
                    </div>
                    <div role="cell">${this.renderSparkline(stock.changePercent)}</div>
                    <button class="remove-stock" type="button" data-symbol="${symbol}" aria-label="Remove ${symbol}">
                        <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M12 5v14M5 12h14"/></svg>
                    </button>
                </div>`;
        }).join('');
    }

    showNotice(message) {
        const oldNotice = document.querySelector('.notice');
        if (oldNotice) oldNotice.remove();
        const notice = document.createElement('div');
        notice.className = 'notice';
        notice.textContent = message;
        document.body.appendChild(notice);
        setTimeout(() => notice.remove(), 3200);
    }

    loadWatchlist() {
        try {
            const saved = localStorage.getItem('tradingWatchlist');
            if (saved === null) {
                this.watchlist = [
                    { symbol: 'AAPL', name: 'Apple Inc.', price: 228.72, change: 3.18, changePercent: 1.41, timestamp: Date.now() },
                    { symbol: 'MSFT', name: 'Microsoft Corp.', price: 424.18, change: 5.30, changePercent: 1.27, timestamp: Date.now() },
                    { symbol: 'TSLA', name: 'Tesla Inc.', price: 248.55, change: -4.15, changePercent: -1.64, timestamp: Date.now() }
                ];
                this.saveWatchlist();
                return;
            }

            const watchlist = JSON.parse(saved);
            const isValidWatchlist = Array.isArray(watchlist) && watchlist.every((stock) =>
                stock &&
                typeof stock.symbol === 'string' &&
                /^[A-Z][A-Z0-9.-]{0,4}$/.test(stock.symbol) &&
                typeof stock.price === 'number' &&
                Number.isFinite(stock.price) &&
                typeof stock.change === 'number' &&
                Number.isFinite(stock.change) &&
                typeof stock.changePercent === 'number' &&
                Number.isFinite(stock.changePercent) &&
                Number.isFinite(stock.timestamp)
            );
            if (!isValidWatchlist) {
                throw new Error('Saved watchlist has an invalid format.');
            }

            this.watchlist = watchlist;
        } catch (error) {
            console.error('Unable to load watchlist:', error);
            this.watchlist = [];
            this.showNotice('Unable to load saved watchlist.');
        }
    }

    saveWatchlist() {
        try {
            localStorage.setItem('tradingWatchlist', JSON.stringify(this.watchlist));
        } catch (error) {
            console.error('Unable to save watchlist:', error);
        }
    }

    startAutoRefresh() {
        this.refreshInterval = setInterval(() => this.refreshPrices(), 30000);
    }
}

document.addEventListener('DOMContentLoaded', () => {
    new TradingDashboard();
});