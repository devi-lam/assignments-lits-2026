class StockPriceFetcher {
    constructor() {
        this.cache = {};
        this.observers = [];
        
        
        this.intervalId = setInterval(() => {
            this.updatePrices();
        }, 5000);
    }

    // 1. fetchPrice(symbol) - returns a Promise
    async fetchPrice(symbol) {
        return new Promise((resolve, reject) => {
            setTimeout(() => {
                // Simulate API error (10% chance)
                if (Math.random() < 0.1) {
                    reject(new Error(`Failed to fetch ${symbol}`));
                    return;
                }

                // Generate random stock price
                const price = Number((100 + Math.random() * 900).toFixed(2));

                const stockData = {
                    symbol: symbol,
                    price: price,
                    timestamp: new Date()
                };

                // Save price to cache
                this.cache[symbol] = stockData;

                // Notify all observers
                this.notifyObservers(stockData);

                resolve(stockData);
            }, 1000);
        });
    }

    // 2. fetchMultiplePrices(symbols) - uses Promise.all
    async fetchMultiplePrices(symbols) {
        try {
            const prices = await Promise.all(
                symbols.map(symbol => this.fetchPrice(symbol))
            );

            return prices;
        } catch (error) {
            console.error("Error fetching stock prices:", error.message);
            throw error;
        }
    }

    // 3. subscribe(observer) - callback when prices update
    subscribe(observer) {
        this.observers.push(observer);

        // Return unsubscribe function
        return () => {
            this.observers = this.observers.filter(
                callback => callback !== observer
            );
        };
    }

    // Notify all observers
    notifyObservers(stockData) {
        this.observers.forEach(observer => {
            observer(stockData);
        });
    }

    // 4. Start periodic updates using setInterval
    async updatePrices() {
        const symbols = Object.keys(this.cache);

        if (symbols.length === 0) return;

        try {
            await this.fetchMultiplePrices(symbols);
            console.log("Stock prices updated!");
        } catch (error) {
            console.error(error.message);
        }
    }

    // Stop periodic updates
    stopUpdates() {
        clearInterval(this.intervalId);
        console.log("Periodic updates stopped.");
    }
}


const stockFetcher = new StockPriceFetcher();

// Subscribe to stock price updates
const unsubscribe = stockFetcher.subscribe(stockData => {
    console.log(
        `${stockData.symbol}: $${stockData.price}`
    );
});

// Fetch multiple stocks
stockFetcher.fetchMultiplePrices(["AAPL", "GOOGL", "TSLA"])
    .then(prices => {
        console.log("\nInitial Stock Prices:");
        console.log(prices);
    })
    .catch(error => {
        console.error(error.message);
    });

// Stop updates after 30 seconds
setTimeout(() => {
    stockFetcher.stopUpdates();
}, 30000);
