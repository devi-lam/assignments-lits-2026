// TODO: Complete trading portfolio manager
// Requirements:
// 1. Add stocks to portfolio
// 2. Remove stocks from portfolio
// 3. Calculate total portfolio value
// 4. Calculate profit/loss for each stock
// 5. Calculate overall portfolio performance
// 6. Generate portfolio report

// Example structure:
class PortfolioManager {
    constructor() {
        this.stocks = [
            { symbol: "AAPL", shares: 20, buyPrice: 120, currentPrice: 135 },
            { symbol: "NVDA", shares: 10, buyPrice: 900, currentPrice: 950 },
            { symbol: "MSFT", shares: 5, buyPrice: 400, currentPrice: 420 }
        ];
        this.initialInvestment = 0;
    }
    
    // 1. Add stocks to portfolio
    addStock(symbol, shares, buyPrice, currentPrice) {
        const normalizedSymbol = symbol.trim().toUpperCase();
        const existingStock = this.stocks.find(stock => stock.symbol === normalizedSymbol);
        

        if (existingStock) {
            console.log(`${normalizedSymbol} already exists in portfolio`);
            return;
        }

        if (shares <= 0 || buyPrice <= 0 || currentPrice <= 0) {
            console.log("Shares and prices must be greater than zero");
        }

        this.stocks.push({
            symbol: normalizedSymbol,
            shares: shares,
            buyPrice: buyPrice,
            currentPrice: currentPrice
        });

        console.log(`${symbol} successfully added.`)

    }

    // 2. Remove stocks from portfolio
    removeStock(symbol) {
        const stockIndex = this.stocks.findIndex (stocks => stocks.symbol === symbol); 

        if (stockIndex === -1) {
            console.log(`${symbol} not found in portfolio`);
            return;
        }

        this.stocks.splice(stockIndex, 1);
        console.log(`${symbol} successfully removed`);
    }

    // 3. Calculate total portfolio value

    calculatePortfolioValue(){
        let totalValue = 0;

        this.stocks.forEach(stocks => {totalValue += stocks.shares * stocks.currentPrice;

        });

        return totalValue;
    }


    // 4. Calculate profit/loss for each stock
    calculateProfitLoss(stocks) {
        const investment = stocks.shares * stocks.buyPrice;
        const currentValue = stocks.shares * stocks.currentPrice;
        const profitLoss = currentValue - investment;
        const percentage = investment > 0 ? (profitLoss / investment ) * 100 : 0;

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
                currentValue,
                profitLoss,
                percentage,
                status
            };
        }

    // 5. Calculate overall portfolio performance
    calculatePortfolioPerformance() {
        let totalInvestment = 0;

        this.stocks.forEach(stock => { totalInvestment += stock.shares * stock.buyPrice; 

        });

        const totalCurrentValue = this.calculatePortfolioValue();
        const totalProfitLoss = totalCurrentValue - totalInvestment;
        const percentage = totalInvestment > 0 ? (totalProfitLoss / totalInvestment) * 100 : 0;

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

    // 6. Generate portfolio report
    generatePortfolioReport() {

        console.log("\nTRADING PORTFOLIO REPORT");
        if (this.stocks.length === 0) {
            console.log("Your portfolio is empty")
            return;
        }

        this.stocks.forEach(stock => {
                const result = this.calculateProfitLoss(stock);

                console.log(`\nStock: ${stock.symbol}`);
                console.log(`Shares: ${stock.shares}`);
                console.log(`Buy Price: ${stock.buyPrice.toFixed(2)}`);
                console.log(`Current Price: ${stock.currentPrice.toFixed(2)}`);
                console.log(`Investment: ${result.investment.toFixed(2)}`);
                console.log(`Current Value: ${result.currentValue.toFixed(2)}`);
                console.log(`${result.status}: ${result.profitLoss.toFixed(2)}`);
                console.log(`Return: ${result.percentage.toFixed(2)}%`);
            });

            const performance = this.calculatePortfolioPerformance();

            console.log("\nOVERALL PERFORMANCE");
            console.log(`Total Investment: ${performance.totalInvestment.toFixed(2)}`);
            console.log(`Portfolio Value: ${performance.totalCurrentValue.toFixed(2)}`);
            console.log(`Total ${performance.status}: $${performance.totalProfitLoss.toFixed(2)}`);
            console.log(`Overall Return: ${performance.percentage.toFixed(2)}%`);
            
        }
    }

// Usage example
let portfolio = new PortfolioManager();

portfolio.addStock("TSLA", 20, 250, 265);
portfolio.removeStock("AAPL");

portfolio.generatePortfolioReport();


