// Trading algorithm simulator boilerplate
// Requirements:
// 1. Start with $10,000 initial capital
// 2. Simulate 30 days of trading
// 3. Buy when price drops 2% below average
// 4. Sell when price rises 3% above average
// 5. Track daily portfolio value
// 6. Calculate final profit/loss

function simulateTradingAlgorithm() {
    const initialCapital = 10000;
    let capital = initialCapital;
    let shares = 0;
    let averagePrice = 0;
    let portfolioValues = [];

    // Generate prices for 30 days
    let prices = generateDailyPrices(30);

    for (let day = 0; day < prices.length; day++) {
        const price = prices[day];

        // Calculate average price
        averagePrice = prices
            .slice(0, day + 1)
            .reduce((sum, p) => sum + p, 0) / (day + 1);

        let action = "HOLD";

        // BUY
        if (shouldBuy(price, averagePrice) && shares === 0) {
            const sharesToBuy = Math.floor(capital / price);

            if (sharesToBuy > 0) {
                shares = sharesToBuy;
                capital -= shares * price;
                action = "BUY";
            }
        }

        // SELL
        else if (shouldSell(price, averagePrice) && shares > 0) {
            capital += shares * price;
            shares = 0;
            action = "SELL";
        }

        // Track daily portfolio value
        const portfolioValue = calculatePortfolioValue(
            capital,
            shares,
            price
        );

        portfolioValues.push({
            day: day + 1,
            price,
            averagePrice,
            action,
            capital,
            shares,
            portfolioValue
        });

        console.log(
            `Day ${day + 1}: Price ${price.toFixed(2)} | ` +
            `Average: ${averagePrice.toFixed(2)} | ` +
            `${action} | Portfolio: ${portfolioValue.toFixed(2)}`
        );
    }

    // Calculate final profit/loss
    const finalValue = calculatePortfolioValue(
        capital,
        shares,
        prices[prices.length - 1]
    );


    const profitLoss = finalValue - initialCapital;

    let result = "";

    if (profitLoss > 0) {
        result = `Profit: ${profitLoss.toFixed(2)}`;
    } else if (profitLoss < 0) {
        result = `Loss: ${Math.abs(profitLoss).toFixed(2)}`;
    } else {
        result = "Break Even: 0.00";
    }

    console.log("\nFINAL RESULT");
    console.log("Initial capital:", initialCapital);
    console.log("Final portfolio value:", finalValue.toFixed(2));
    console.log(result);

    return portfolioValues;
}

// Generate simulated prices
function generateDailyPrices(days) {
    const prices = [];
    let price = 100;

    for (let i = 0; i < days; i++) {
        const change = (Math.random() * 10) - 5;
        price = Math.max(1, price + change);
        prices.push(Number(price.toFixed(2)));
    }

    return prices;
}

// Decide whether to buy
function shouldBuy(price, averagePrice) {
    if (averagePrice === 0) return false;

    const targetPrice = averagePrice * 0.98;
    return price <= targetPrice;
}

// Decide whether to sell
function shouldSell(price, averagePrice) {
    if (averagePrice === 0) return false;

    const targetPrice = averagePrice * 1.03;
    return price >= targetPrice;
}

// Calculate portfolio value
function calculatePortfolioValue(capital, shares, price) {
    return capital + (shares * price);
}

// Run simulation
simulateTradingAlgorithm();
