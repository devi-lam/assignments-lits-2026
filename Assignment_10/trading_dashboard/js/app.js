// js/app.js
// This class controls the trading dashboard's data, events, and rendered interface.
class TradingDashboard {
    // Run once when a new dashboard instance is created.
    constructor() {
        // Store the stock objects currently shown in the watchlist.
        this.watchlist = [];
        // Store the text entered into the stock search field.
        this.searchQuery = '';
        // Hold the timer used for automatic stock refreshing.
        this.refreshInterval = null;
        // Track whether a price refresh is already in progress.
        this.isRefreshing = false;
        // Start the dashboard initialization process.
        this.init();
    }

    // Initialize the dashboard by loading data and starting background updates.
    async init() {
        // Load saved stocks or create the default watchlist.
        this.loadWatchlist();
        // Connect buttons and input fields to their event handlers.
        this.attachEventListeners();
        // Fetch the latest mock prices before displaying the dashboard.
        await this.refreshPrices();
        // Refresh prices automatically every 30 seconds.
        this.startAutoRefresh();
    }

    // Attach event listeners to interactive elements in the HTML.
    attachEventListeners() {
        // Listen for text entered in the search field.
        document.getElementById('stock-search').addEventListener('input', (event) => {
            // Normalize the search text and remove outside whitespace.
            this.searchQuery = event.target.value.trim().toLowerCase();
            // Re-render the watchlist so only matching stocks remain visible.
            this.renderWatchlist();
        });

        // Use one click listener on the stock container for remove buttons.
        document.getElementById('stock-container').addEventListener('click', (event) => {
            // Find the closest remove button if a child element inside it was clicked.
            const button = event.target.closest('.remove-stock');
            // Remove the stock whose symbol is stored on the button.
            if (button) this.removeFromWatchlist(button.dataset.symbol);
        });

        // Refresh all prices when the refresh button is clicked.
        document.getElementById('refresh-button').addEventListener('click', () => {
            this.refreshPrices();
        });
    }

    // Remove one stock from the watchlist using its ticker symbol.
    removeFromWatchlist(symbol) {
        // Keep only stocks whose symbols do not match the requested symbol.
        this.watchlist = this.watchlist.filter((stock) => stock.symbol !== symbol);
        // Persist the updated watchlist in browser storage.
        this.saveWatchlist();
        // Update the visible stock list.
        this.renderWatchlist();
    }

    // Request and apply the latest price for every stock in the watchlist.
    async refreshPrices() {
        // Do nothing to prices if the list is empty or refresh is already running.
        if (this.watchlist.length === 0 || this.isRefreshing) {
            this.renderWatchlist();
            return;
        }

        // Prevent multiple refresh requests from running at the same time.
        this.isRefreshing = true;
        // Get the refresh button so its loading animation can be controlled.
        const refreshButton = document.getElementById('refresh-button');
        // Add the spinning class while prices are being fetched.
        refreshButton.classList.add('spinning');
        // Copy the current stocks so array positions remain stable during requests.
        const stocks = [...this.watchlist];
        try {
            // Fetch every stock concurrently and continue even if individual requests fail.
            const results = await Promise.allSettled(
                stocks.map((stock) => fetchStockPrice(stock.symbol))
            );
            // Store symbols that could not be refreshed.
            const failedSymbols = [];

            // Process each API result in the same order as the copied stock list.
            results.forEach((result, index) => {
                // Find the stock's current position because it may have changed.
                const currentIndex = this.watchlist.findIndex(
                    (stock) => stock.symbol === stocks[index].symbol
                );
                // Skip this result if the stock was removed while refreshing.
                if (currentIndex === -1) return;

                if (result.status === 'fulfilled') {
                    // Replace old stock data with the successfully fetched result.
                    this.watchlist[currentIndex] = result.value;
                } else {
                    // Record the symbol when its request rejects.
                    failedSymbols.push(stocks[index].symbol);
                }
            });

            // Save successful changes to local storage.
            this.saveWatchlist();
            // Refresh the displayed stock rows.
            this.renderWatchlist();
            // Inform the user if one or more symbols could not be updated.
            if (failedSymbols.length > 0) {
                this.showNotice(`Unable to refresh: ${failedSymbols.join(', ')}.`);
            }
        } finally {
            // Allow another refresh to start.
            this.isRefreshing = false;
            // Remove the loading animation from the button.
            refreshButton.classList.remove('spinning');
        }
    }

    // Convert special HTML characters to text-safe entities.
    escapeHtml(value) {
        return String(value)
            // Replace the ampersand character.
            .replace(/&/g, '&amp;')
            // Replace the less-than character.
            .replace(/</g, '&lt;')
            // Replace the greater-than character.
            .replace(/>/g, '&gt;')
            // Replace double quotes.
            .replace(/"/g, '&quot;')
            // Replace apostrophes.
            .replace(/'/g, '&#039;');
    }

    // Generate an SVG sparkline that represents a positive or negative trend.
    renderSparkline(changePercent) {
        // Determine whether the stock movement is positive.
        const positive = changePercent >= 0;
        // Use green for positive movements and red for negative movements.
        const color = positive ? '#21c58a' : '#f06a75';
        // Choose upward or downward SVG point coordinates.
        const points = positive
            ? '2,29 16,25 29,27 42,18 56,21 70,12 84,15 98,6'
            : '2,8 16,12 29,10 42,19 56,16 70,25 84,22 98,31';
        // Return an accessible SVG line chart with the selected style and points.
        return `<svg class="sparkline" viewBox="0 0 100 36" aria-label="${positive ? 'Up' : 'Down'} trend">
            <polyline points="${points}" fill="none" stroke="${color}" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"/>
        </svg>`;
    }

    // Render the watchlist, empty states, and search results in the stock container.
    renderWatchlist() {
        // Get the HTML element that contains all stock rows.
        const container = document.getElementById('stock-container');

        // Display an empty-state message when no stocks exist.
        if (this.watchlist.length === 0) {
            container.innerHTML = `
                <div class="empty-state">
                    <div class="empty-icon">↗</div>
                    <strong>Your watchlist is empty</strong>
                    <span>Add a symbol above to start tracking.</span>
                </div>`;
            return;
        }

        // Filter stocks by symbol or company name using the normalized search query.
        const visibleStocks = this.watchlist.filter((stock) =>
            `${stock.symbol} ${stock.name || ''}`.toLowerCase().includes(this.searchQuery)
        );
        // Display a different message when the search does not match any stock.
        if (visibleStocks.length === 0) {
            container.innerHTML = `
                <div class="empty-state">
                    <strong>No matching stocks</strong>
                    <span>Try a different symbol or company name.</span>
                </div>`;
            return;
        }

        // Convert each visible stock object into an HTML table-style row.
        container.innerHTML = visibleStocks.map((stock) => {
            // Determine whether the stock's change is positive.
            const positive = stock.change >= 0;
            // Select the CSS class used to color the change value.
            const direction = positive ? 'positive' : 'negative';
            // Escape the symbol before inserting it into HTML.
            const symbol = this.escapeHtml(stock.symbol);
            // Format the stock's timestamp as a locale-specific short time.
            const time = new Date(stock.timestamp).toLocaleTimeString([], {
                hour: '2-digit',
                minute: '2-digit'
            });
            // Return the HTML for one stock row.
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

    // Show a temporary notification near the top of the document.
    showNotice(message) {
        // Remove an existing notice before creating another one.
        const oldNotice = document.querySelector('.notice');
        if (oldNotice) oldNotice.remove();
        // Create a new notice element.
        const notice = document.createElement('div');
        // Apply the notice CSS class.
        notice.className = 'notice';
        // Insert the text safely into the notice element.
        notice.textContent = message;
        // Attach the notice to the page.
        document.body.appendChild(notice);
        // Remove the notice automatically after 3.2 seconds.
        setTimeout(() => notice.remove(), 3200);
    }

    // Load saved watchlist data from browser local storage.
    loadWatchlist() {
        try {
                // Read the watchlist JSON string from local storage.
            const saved = localStorage.getItem('tradingWatchlist');
                // Create and save default stocks if no saved data exists.
            if (saved === null) {
                this.watchlist = [
                    { symbol: 'AAPL', name: 'Apple Inc.', price: 228.72, change: 3.18, changePercent: 1.41, timestamp: Date.now() },
                    { symbol: 'MSFT', name: 'Microsoft Corp.', price: 424.18, change: 5.30, changePercent: 1.27, timestamp: Date.now() },
                    { symbol: 'TSLA', name: 'Tesla Inc.', price: 248.55, change: -4.15, changePercent: -1.64, timestamp: Date.now() }
                ];
                this.saveWatchlist();
                return;
            }

            // Parse the JSON text into a JavaScript array.
            const watchlist = JSON.parse(saved);
            // Validate the array and required fields before using it.
            const isValidWatchlist = Array.isArray(watchlist) && watchlist.every((stock) =>
                stock &&
                typeof stock.symbol === 'string' &&
                // Restrict symbols to one to five letters, digits, dots, or hyphens.
                /^[A-Z][A-Z0-9.-]{0,4}$/.test(stock.symbol) &&
                // Validate the stored price.
                typeof stock.price === 'number' &&
                Number.isFinite(stock.price) &&
                // Validate the absolute change.
                typeof stock.change === 'number' &&
                Number.isFinite(stock.change) &&
                // Validate the percentage change.
                typeof stock.changePercent === 'number' &&
                Number.isFinite(stock.changePercent) &&
                // Validate the update timestamp.
                Number.isFinite(stock.timestamp)
            );
            // Reject malformed saved data.
            if (!isValidWatchlist) {
                throw new Error('Saved watchlist has an invalid format.');
            }

            // Assign the validated array to the dashboard state.
            this.watchlist = watchlist;
        } catch (error) {
            // Log loading failures for debugging.
            console.error('Unable to load watchlist:', error);
            // Clear the watchlist after invalid or unreadable data is detected.
            this.watchlist = [];
            // Notify the user that the saved watchlist could not be loaded.
            this.showNotice('Unable to load saved watchlist.');
        }
    }

    // Save the current watchlist to browser local storage.
    saveWatchlist() {
        try {
            // Convert the stock array to JSON and store it under one key.
            localStorage.setItem('tradingWatchlist', JSON.stringify(this.watchlist));
        } catch (error) {
            // Log storage failures without stopping the dashboard.
            console.error('Unable to save watchlist:', error);
        }
    }

    // Start a repeated timer that refreshes prices every 30 seconds.
    startAutoRefresh() {
        this.refreshInterval = setInterval(() => this.refreshPrices(), 30000);
    }
}

// Wait until the HTML document is fully loaded.
document.addEventListener('DOMContentLoaded', () => {
    // Create and start one dashboard instance.
    new TradingDashboard();
});