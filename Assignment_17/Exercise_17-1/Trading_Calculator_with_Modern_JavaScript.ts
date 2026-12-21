type TradeType = 'buy' | 'sell';

interface Trade {
    id: number;
    symbol: string;
    quantity: number;
    price: number;
    type: TradeType;
    timestamp: Date;
    totalCost: number;
}

interface PortfolioHolding {
    quantity: number;
    currentPrice: number;
    value: number;
}

interface PortfolioSummary {
    balance: number;
    holdings: Record<string, PortfolioHolding>;
    totalValue: number;
    totalTrades: number;
}

// Trading Calculator Class
class TradingCalculator {
    balance: number;
    trades: Trade[];
    portfolio: Map<string, number>;

    constructor(initialBalance: number = 0) {
        if (!Number.isFinite(initialBalance) || initialBalance < 0) {
            throw new Error('Initial balance must be a non-negative number');
        }

        this.balance = initialBalance;
        this.trades = [];
        this.portfolio = new Map();
    }

    // Execute a trade
    executeTrade(
        symbol: string,
        quantity: number,
        price: number,
        type: TradeType = 'buy'
    ): Trade {
        if (typeof symbol !== 'string' || symbol.trim() === '') {
            throw new Error('Symbol is required');
        }
        if (!Number.isFinite(quantity) || quantity <= 0) {
            throw new Error('Quantity must be a positive number');
        }
        if (!Number.isFinite(price) || price <= 0) {
            throw new Error('Price must be a positive number');
        }
        if (type !== 'buy' && type !== 'sell') {
            throw new Error("Trade type must be 'buy' or 'sell'");
        }

        const totalCost = quantity * price;

        if (type === 'buy') {
            if (this.balance < totalCost) {
                throw new Error('Insufficient balance');
            }
            this.balance -= totalCost;
        } else {
            const ownedQuantity = this.portfolio.get(symbol) || 0;
            if (ownedQuantity < quantity) {
                throw new Error('Insufficient shares');
            }
            this.balance += totalCost;
        }

        const trade: Trade = {
            id: Date.now(),
            symbol,
            quantity: type === 'buy' ? quantity : -quantity,
            price,
            type,
            timestamp: new Date(),
            totalCost
        };

        this.trades.push(trade);
        this.updatePortfolio(symbol, quantity, type);

        return trade;
    }

    // Update portfolio holdings
    updatePortfolio(symbol: string, quantity: number, type: TradeType): void {
        const currentQuantity = this.portfolio.get(symbol) || 0;
        const newQuantity = type === 'buy'
            ? currentQuantity + quantity
            : currentQuantity - quantity;

        if (newQuantity <= 0) {
            this.portfolio.delete(symbol);
        } else {
            this.portfolio.set(symbol, newQuantity);
        }
    }

    // Calculate portfolio value
    calculatePortfolioValue(currentPrices: Record<string, number>): number {
        let totalValue = this.balance;

        for (const [symbol, quantity] of this.portfolio) {
            const currentPrice = currentPrices[symbol] || 0;
            totalValue += quantity * currentPrice;
        }

        return totalValue;
    }

    // Get portfolio summary
    getPortfolioSummary(currentPrices: Record<string, number>): PortfolioSummary {
        const summary: PortfolioSummary = {
            balance: this.balance,
            holdings: {},
            totalValue: 0,
            totalTrades: this.trades.length
        };

        for (const [symbol, quantity] of this.portfolio) {
            const currentPrice = currentPrices[symbol] || 0;
            const value = quantity * currentPrice;

            summary.holdings[symbol] = {
                quantity,
                currentPrice,
                value
            };

            summary.totalValue += value;
        }

        summary.totalValue += this.balance;
        return summary;
    }
}

// Usage example
const calculator = new TradingCalculator(20000);

// Execute some trades
calculator.executeTrade('AAPL', 10, 150, 'buy');
calculator.executeTrade('GOOGL', 5, 2800, 'buy');
calculator.executeTrade('AAPL', 5, 160, 'sell');

// Get portfolio summary
const currentPrices = { AAPL: 155, GOOGL: 2850 };
const summary = calculator.getPortfolioSummary(currentPrices);
console.log(summary);