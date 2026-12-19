INSERT INTO Portfolio(id, name) VALUES (1, 'growth');

INSERT INTO Holding(id, portfolio_id, symbol, quantity, purchasePrice) VALUES (1, 1, 'AAPL', 50, 172.40);
INSERT INTO Holding(id, portfolio_id, symbol, quantity, purchasePrice) VALUES (2, 1, 'MSFT', 20, 331.10);
INSERT INTO Holding(id, portfolio_id, symbol, quantity, purchasePrice) VALUES (3, 1, 'GOOG', 3, 170.50);
INSERT INTO Holding(id, portfolio_id, symbol, quantity, purchasePrice) VALUES (4, 1, 'AAPL', 10, 180.00);
INSERT INTO Holding(id, portfolio_id, symbol, quantity, purchasePrice) VALUES (5, 1, 'MSFT', 5, 340.00);

-- Geser sequence melewati id seed: max id (5) + 1 + allocation size (50).
UPDATE Holding_SEQ SET next_val = 56;
UPDATE Portfolio_SEQ SET next_val = 52;