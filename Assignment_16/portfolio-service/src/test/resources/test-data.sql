MERGE INTO Portfolio (id, name, owner) KEY(id) VALUES (1, 'growth', 'trader1');
MERGE INTO Holding (id, portfolioName, portfolio_id, symbol, quantity, averagePrice, purchasePrice)
KEY(id) VALUES (1, 'growth', 1, 'AAPL', 50, 172.40, 172.40);
MERGE INTO Holding (id, portfolioName, portfolio_id, symbol, quantity, averagePrice, purchasePrice)
KEY(id) VALUES (2, 'growth', 1, 'MSFT', 20, 331.10, 331.10);
ALTER SEQUENCE Holding_SEQ RESTART WITH 53;
ALTER SEQUENCE Portfolio_SEQ RESTART WITH 52;
