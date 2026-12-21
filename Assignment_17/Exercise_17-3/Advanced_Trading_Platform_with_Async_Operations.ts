// Advanced Trading Platform with Real-time Updates
interface StockPrice {
    symbol: string;
    price: number;
    timestamp: number;
    volume: number;
}

interface Order {
    id: string;
    symbol: string;
    quantity: number;
    orderType: 'market' | 'limit';
    side: 'buy' | 'sell';
    limitPrice?: number;
    status: 'pending' | 'filled' | 'cancelled' | 'rejected';
}

interface Position {
    symbol: string;
    quantity: number;
    averageCost: number;
    currentPrice: number;
    unrealizedPnL: number;
}

class AdvancedTradingPlatform {
    private balance: number;
    private positions: Map<string, Position>;
    private orders: Map<string, Order>;
    private priceCache: Map<string, StockPrice>;
    private priceUpdateCallbacks: Map<string, Set<Function>>;
    private priceStreams: Map<string, ReturnType<typeof setInterval>>;
    
    constructor(initialBalance: number) {
        this.balance = initialBalance;
        this.positions = new Map();
        this.orders = new Map();
        this.priceCache = new Map();
        this.priceUpdateCallbacks = new Map();
        this.priceStreams = new Map();
    }
    
    // Subscribe to real-time price updates
    subscribeToPrice(symbol: string, callback: (price: StockPrice) => void): () => void {
        if (!this.priceUpdateCallbacks.has(symbol)) {
            this.priceUpdateCallbacks.set(symbol, new Set());
            this.startPriceStream(symbol);
        }
        
        this.priceUpdateCallbacks.get(symbol)!.add(callback);
        
        // Return unsubscribe function
        return () => {
            const callbacks = this.priceUpdateCallbacks.get(symbol);
            if (callbacks) {
                callbacks.delete(callback);
                if (callbacks.size === 0) {
                    this.priceUpdateCallbacks.delete(symbol);
                    this.stopPriceStream(symbol);
                }
            }
        };
    }
    
    // Simulate real-time price stream
    private startPriceStream(symbol: string): void {
        // In real application, this would connect to WebSocket or similar
        const tick = () => {
            const basePrice = 100 + Math.random() * 50;
            const price: StockPrice = {
                symbol,
                price: parseFloat(basePrice.toFixed(2)),
                timestamp: Date.now(),
                volume: Math.floor(Math.random() * 1000000)
            };
            
            this.priceCache.set(symbol, price);
            this.notifyPriceUpdate(symbol, price);
            this.checkLimitOrders(symbol, price);
        };
        
        tick(); // Emit the first price immediately so market orders have data
        this.priceStreams.set(symbol, setInterval(tick, 1000));
    }
    
    private stopPriceStream(symbol: string): void {
        // Clean up price stream
        const intervalId = this.priceStreams.get(symbol);
        if (intervalId !== undefined) {
            clearInterval(intervalId);
            this.priceStreams.delete(symbol);
        }
        console.log(`Stopped price stream for ${symbol}`);
    }
    
    private notifyPriceUpdate(symbol: string, price: StockPrice): void {
        const callbacks = this.priceUpdateCallbacks.get(symbol);
        if (callbacks) {
            callbacks.forEach(callback => callback(price));
        }
    }
    
    // Place order
    async placeOrder(
        symbol: string,
        quantity: number,
        orderType: 'market' | 'limit',
        side: 'buy' | 'sell',
        limitPrice?: number
    ): Promise<Order> {
        const orderId = `ORD-${Date.now()}-${Math.random().toString(36).substring(2, 11)}`;
        
        const order: Order = {
            id: orderId,
            symbol,
            quantity,
            orderType,
            side,
            limitPrice,
            status: 'pending'
        };
        
        this.orders.set(orderId, order);
        
        if (orderType === 'market') {
            // Execute market order immediately
            await this.executeOrder(order);
        }
        
        return order;
    }
    
    // Execute order
    private async executeOrder(order: Order): Promise<void> {
        // Simulate order execution delay
        await new Promise(resolve => setTimeout(resolve, 100));
        
        const currentPrice = this.priceCache.get(order.symbol);
        if (!currentPrice) {
            order.status = 'rejected';
            console.log(`Order ${order.id} rejected: No price data`);
            return;
        }
        
        const totalCost = order.quantity * currentPrice.price;
        
        if (order.side === 'buy') {
            if (totalCost > this.balance) {
                order.status = 'rejected';
                console.log(`Order ${order.id} rejected: Insufficient funds`);
                return;
            }
            
            this.balance -= totalCost;
            this.updatePosition(order.symbol, order.quantity, currentPrice.price);
        } else {
            const position = this.positions.get(order.symbol);
            if (!position || position.quantity < order.quantity) {
                order.status = 'rejected';
                console.log(`Order ${order.id} rejected: Insufficient shares`);
                return;
            }
            
            this.balance += totalCost;
            this.updatePosition(order.symbol, -order.quantity, currentPrice.price);
        }
        
        order.status = 'filled';
        console.log(`Order ${order.id} filled at ${currentPrice.price}`);
    }
    
    // Check and execute limit orders
    private async checkLimitOrders(symbol: string, price: StockPrice): Promise<void> {
        const limitOrders = Array.from(this.orders.values()).filter(
            order => 
                order.symbol === symbol &&
                order.status === 'pending' &&
                order.orderType === 'limit'
        );
        
        for (const order of limitOrders) {
            const shouldExecute = 
                (order.side === 'buy' && price.price <= (order.limitPrice || 0)) ||
                (order.side === 'sell' && price.price >= (order.limitPrice || 0));
            
            if (shouldExecute) {
                await this.executeOrder(order);
            }
        }
    }
    
    // Update position
    private updatePosition(symbol: string, quantityChange: number, price: number): void {
        const existing = this.positions.get(symbol);
        
        if (!existing) {
            this.positions.set(symbol, {
                symbol,
                quantity: quantityChange,
                averageCost: price,
                currentPrice: price,
                unrealizedPnL: 0
            });
        } else {
            const newQuantity = existing.quantity + quantityChange;
            
            if (newQuantity === 0) {
                this.positions.delete(symbol);
            } else {
                const newAverageCost = quantityChange > 0
                    ? (existing.averageCost * existing.quantity + price * quantityChange) / newQuantity
                    : existing.averageCost;
                
                this.positions.set(symbol, {
                    symbol,
                    quantity: newQuantity,
                    averageCost: newAverageCost,
                    currentPrice: price,
                    unrealizedPnL: (price - newAverageCost) * newQuantity
                });
            }
        }
    }
    
    // Get portfolio performance
    async getPortfolioPerformance(): Promise<{
        balance: number;
        positionsValue: number;
        totalValue: number;
        totalPnL: number;
        positions: Position[];
    }> {
        // Update current prices
        for (const [symbol, position] of this.positions) {
            const currentPrice = this.priceCache.get(symbol);
            if (currentPrice) {
                position.currentPrice = currentPrice.price;
                position.unrealizedPnL = (currentPrice.price - position.averageCost) * position.quantity;
            }
        }
        
        const positions = Array.from(this.positions.values());
        const positionsValue = positions.reduce((sum, pos) => sum + pos.currentPrice * pos.quantity, 0);
        const totalPnL = positions.reduce((sum, pos) => sum + pos.unrealizedPnL, 0);
        
        return {
            balance: this.balance,
            positionsValue,
            totalValue: this.balance + positionsValue,
            totalPnL,
            positions
        };
    }
    
    // Cancel pending order
    cancelOrder(orderId: string): boolean {
        const order = this.orders.get(orderId);
        if (order && order.status === 'pending') {
            order.status = 'cancelled';
            console.log(`Order ${orderId} cancelled`);
            return true;
        }
        return false;
    }
}

// Usage Example
async function runTradingExample() {
    const platform = new AdvancedTradingPlatform(100000);
    
    // Subscribe to Apple stock prices
    const unsubscribe = platform.subscribeToPrice('AAPL', (price) => {
        console.log(`AAPL Update: $${price.price} at ${new Date(price.timestamp).toISOString()}`);
    });
    
    // Place market order
    await platform.placeOrder('AAPL', 100, 'market', 'buy');
    
    // Place limit order
    await platform.placeOrder('AAPL', 50, 'limit', 'sell', 155.00);
    
    // Wait for some price updates
    await new Promise(resolve => setTimeout(resolve, 5000));
    
    // Get portfolio performance
    const performance = await platform.getPortfolioPerformance();
    console.log('Portfolio Performance:', performance);
    
    // Unsubscribe from price updates
    unsubscribe();
}

// Run the example
runTradingExample().catch(console.error);