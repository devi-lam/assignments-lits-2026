INSERT INTO Portfolio(id, name) VALUES (1, 'growth');

INSERT INTO Holding(id, symbol, quantity, purchasePrice, portfolio_id) VALUES
  (1, 'AAPL', 10, 150.00, 1),
  (2, 'MSFT', 5, 300.00, 1),
  (3, 'GOOG', 8, 120.00, 1),
  (4, 'TSLA', 3, 200.00, 1);