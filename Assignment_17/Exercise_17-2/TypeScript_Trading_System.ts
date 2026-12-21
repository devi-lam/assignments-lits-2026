// TypeScript interfaces
interface Trade {
    id: number;
    symbol: string;
    quantity: number;
    price: number;
    type: 'buy' | 'sell';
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

// TypeScript Trading Calculator
class TypeScriptTradingCalculator {
    private balance: number;
    private trades: Trade[];
    private portfolio: Map<string, number>;
    
    constructor(initialBalance: number = 0) {
        this.balance = initialBalance;
        this.trades = [];
        this.portfolio = new Map();
    }
    
    executeTrade(
        symbol: string, 
        quantity: number, 
        price: number, 
        type: 'buy' | 'sell' = 'buy'
    ): Trade {
        const totalCost = quantity * price;
        
        if (type === 'buy' && this.balance < totalCost) {
            throw new Error('Insufficient balance');
        }
        
        if (type === 'sell' && (this.portfolio.get(symbol) || 0) < quantity) {
            throw new Error('Insufficient shares');
        }
        
        this.balance += type === 'buy' ? -totalCost : totalCost;
        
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
    
    private updatePortfolio(symbol: string, quantity: number, type: 'buy' | 'sell'): void {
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
    
    calculatePortfolioValue(currentPrices: Record<string, number>): number {
        let totalValue = this.balance;
        
        for (const [symbol, quantity] of this.portfolio) {
            const currentPrice = currentPrices[symbol] || 0;
            totalValue += quantity * currentPrice;
        }
        
        return totalValue;
    }
    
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