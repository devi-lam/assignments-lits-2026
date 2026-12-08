// TODO: Complete trading portfolio calculator
// Requirements:
// 1. Store multiple stocks with their data
// 2. Calculate total portfolio value
// 3. Calculate profit/loss for each stock
// 4. Calculate overall portfolio performance
// 5. Display formatted report

let portfolio = [
    { symbol: "AAPL", shares: 100, buyPrice: 140.00, currentPrice: 150.25 },
    { symbol: "GOOGL", shares: 50, buyPrice: 2800.00, currentPrice: 2850.00 },
    { symbol: "MSFT", shares: 200, buyPrice: 300.00, currentPrice: 310.50 }
];

function portfolioValue (portfolio) {
    let totalValue = 0;

    portfolio.forEach(stock => {
        totalValue += stock.shares * stock.currentPrice;
    });

    return totalValue;
}

function stockProfitLoss (portfolio) {

    const investment = portfolio.shares * portfolio.buyPrice;
    const currentInvestment = portfolio.shares * portfolio.currentPrice;

    const profitLoss = currentInvestment - investment;
    const percentage = (profitLoss/investment) * 100;

    let status;

    if (profitLoss > 0) {
        status = "Profit";
    } else if (profitLoss < 0) {
        status = "Loss";
    } else {
        status = "Break Even";
    }

    return {
        investment,
        currentInvestment,
        profitLoss,
        percentage,
        status
    };
}

function portfolioPerformance(portfolio) {
    let totalInvestment =  0;
    let totalCurrentValue = 0;

    portfolio.forEach(stock => {
        totalInvestment += stock.shares * stock.buyPrice;
        totalCurrentValue += stock.shares * stock.currentPrice;
    });

    const totalProfitLoss = totalCurrentValue - totalInvestment;
    const percentage = (totalProfitLoss / totalInvestment) * 100;

    let status;

    if (totalProfitLoss > 0) {
        status = "Profit";
    } else if (totalProfitLoss < 0) {
        status = "Loss";
    } else {
        status = "Break Even";
    }

    return {
        totalInvestment,
        totalCurrentValue,
        totalProfitLoss,
        percentage,
        status
    };
}

function displayReport(portfolio) {
    console.log("TRADING PORTFOLIO REPORT");

    portfolio.forEach(stock => {
        const result = stockProfitLoss(stock);

        console.log(`\nStock: ${stock.symbol}`);
        console.log(`Quantity: ${stock.shares}`);
        console.log(`Buy Price: ${stock.buyPrice}`);
        console.log(`Current Price: ${stock.currentPrice}`);
        console.log(`Investment: ${result.investment.toFixed(2)}`);
        console.log(`Current Value: ${result.currentInvestment.toFixed(2)}`);
        console.log(`${result.status}: ${Math.abs(result.profitLoss).toFixed(2)}`);
        console.log(`Return: ${Math.abs(result.percentage).toFixed(2)}%`);

    });

        const investmentPerformance = portfolioPerformance(portfolio);

        console.log("\nOVERALL PERFORMANCE");
        
        console.log(`Total Investment: ${investmentPerformance.totalInvestment.toFixed(2)}`);
        console.log(`Portfolio Value: ${investmentPerformance.totalCurrentValue.toFixed(2)}`);


        console.log(`${investmentPerformance.status}: ${Math.abs(investmentPerformance.totalProfitLoss).toFixed(2)}`);
        console.log(`Return: ${Math.abs(investmentPerformance.percentage).toFixed(2)}%`);

        console.log(`Overall Return: ${investmentPerformance.percentage.toFixed(2)}%`);
    }


displayReport(portfolio);