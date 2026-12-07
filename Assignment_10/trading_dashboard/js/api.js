// js/api.js
// This file provides a simulated API for retrieving stock prices.

// Store the available stock symbols and their starting market data in an object.
const mockPrices = {
    // Apple stock: company name, current price, absolute change, and percentage change.
    'AAPL': { name: 'Apple Inc.', price: 228.72, change: 3.18, changePercent: 1.41 },
    // Alphabet stock: the negative change values indicate that the price decreased.
    'GOOGL': { name: 'Alphabet Inc.', price: 176.42, change: -1.56, changePercent: -0.88 },
    // Microsoft stock: the starting price and associated movement data.
    'MSFT': { name: 'Microsoft Corp.', price: 424.18, change: 5.30, changePercent: 1.27 },
    // Tesla stock: the negative change values represent a downward movement.
    'TSLA': { name: 'Tesla Inc.', price: 248.55, change: -4.15, changePercent: -1.64 },
    // Amazon stock: company name, current price, and daily movement values.
    'AMZN': { name: 'Amazon.com Inc.', price: 197.62, change: 1.88, changePercent: 0.96 },
    // NVIDIA stock: the absolute change and percentage change are both positive.
    'NVDA': { name: 'NVIDIA Corp.', price: 134.70, change: 2.82, changePercent: 2.14 },
    // Meta Platforms stock: includes the company's name and market movement data.
    'META': { name: 'Meta Platforms', price: 574.32, change: 8.24, changePercent: 1.46 },
    // Netflix stock: a negative daily change is shown by the minus signs.
    'NFLX': { name: 'Netflix Inc.', price: 686.19, change: -3.62, changePercent: -0.52 }
};

// Define an asynchronous function that retrieves data for one stock symbol.
async function fetchStockPrice(symbol) {
    // Wait 350 milliseconds to imitate the delay of a real network API request.
    await new Promise((resolve) => setTimeout(resolve, 350));

    // Convert the input to text, remove outside whitespace, and make it uppercase.
    const normalizedSymbol = String(symbol).trim().toUpperCase();
    // Look up the normalized symbol in the mock price object.
    const stock = mockPrices[normalizedSymbol];
    // If the symbol does not exist, stop and return an error containing the symbol.
    if (!stock) {
        throw new Error(`Stock ${normalizedSymbol} not found`);
    }

    // Calculate the previous closing price by subtracting the last change.
    const previousClose = stock.price - stock.change;
    // Generate a random percentage movement between -0.2% and +0.2%.
    const movement = stock.price * (Math.random() * 0.004 - 0.002);
    // Update the price, never allowing it to fall below $0.01.
    stock.price = Math.max(0.01, stock.price + movement);
    // Recalculate the absolute change from the previous closing price.
    stock.change = stock.price - previousClose;
    // Recalculate the percentage change from the absolute change.
    stock.changePercent = (stock.change / previousClose) * 100;

    // Return an object containing the requested symbol, stock data, and current timestamp.
    return {
        // Include the normalized ticker symbol as a property in the result.
        symbol: normalizedSymbol,
        // Copy all properties of the stock object, such as name and price.
        ...stock,
        // Record when this data was returned using the current time in milliseconds.
        timestamp: Date.now()
    };
}

// For production use, replace the mock implementation above with this real API pattern.
/*
// Make the function asynchronous because fetching data over the network takes time.
async function fetchStockPrice(symbol) {
    // Send an HTTP request to an example stock API using the given symbol.
    const response = await fetch(`https://api.example.com/stock/${symbol}`);
    // Check whether the HTTP request succeeded.
    if (!response.ok) {
        // Throw an error when the server returns an unsuccessful response.
        throw new Error('Failed to fetch stock price');
    }
    // Convert the response body from JSON and return the stock data.
    return await response.json();
}
*/