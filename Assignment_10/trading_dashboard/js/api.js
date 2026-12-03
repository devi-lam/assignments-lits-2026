// js/api.js
// Simulated API for fetching stock prices
const mockPrices = {
    'AAPL': { name: 'Apple Inc.', price: 228.72, change: 3.18, changePercent: 1.41 },
    'GOOGL': { name: 'Alphabet Inc.', price: 176.42, change: -1.56, changePercent: -0.88 },
    'MSFT': { name: 'Microsoft Corp.', price: 424.18, change: 5.30, changePercent: 1.27 },
    'TSLA': { name: 'Tesla Inc.', price: 248.55, change: -4.15, changePercent: -1.64 },
    'AMZN': { name: 'Amazon.com Inc.', price: 197.62, change: 1.88, changePercent: 0.96 },
    'NVDA': { name: 'NVIDIA Corp.', price: 134.70, change: 2.82, changePercent: 2.14 },
    'META': { name: 'Meta Platforms', price: 574.32, change: 8.24, changePercent: 1.46 },
    'NFLX': { name: 'Netflix Inc.', price: 686.19, change: -3.62, changePercent: -0.52 }
};

async function fetchStockPrice(symbol) {
    await new Promise((resolve) => setTimeout(resolve, 350));

    const normalizedSymbol = String(symbol).trim().toUpperCase();
    const stock = mockPrices[normalizedSymbol];
    if (!stock) {
        throw new Error(`Stock ${normalizedSymbol} not found`);
    }

    const previousClose = stock.price - stock.change;
    const movement = stock.price * (Math.random() * 0.004 - 0.002);
    stock.price = Math.max(0.01, stock.price + movement);
    stock.change = stock.price - previousClose;
    stock.changePercent = (stock.change / previousClose) * 100;

    return {
        symbol: normalizedSymbol,
        ...stock,
        timestamp: Date.now()
    };
}

// For production, replace with real API:
/*
async function fetchStockPrice(symbol) {
    const response = await fetch(`https://api.example.com/stock/${symbol}`);
    if (!response.ok) {
        throw new Error('Failed to fetch stock price');
    }
    return await response.json();
}
*/