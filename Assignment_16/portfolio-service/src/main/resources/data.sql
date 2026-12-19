-- Session 13: holdings of the growth portfolio
INSERT INTO Holding(id, portfolioName, symbol, quantity, averagePrice) VALUES (1, 'growth', 'AAPL', 50, 172.40);
INSERT INTO Holding(id, portfolioName, symbol, quantity, averagePrice) VALUES (2, 'growth', 'MSFT', 20, 331.10);
-- MySQL has no sequences: Hibernate keeps the next id in the Holding_SEQ table.
-- Move it past the seed ids: max id + 1 + allocation size (50).
UPDATE Holding_SEQ SET next_val = 53;

-- Session 16: portfolio 1 is the growth portfolio, owned by trader1
INSERT INTO Portfolio(id, name, owner) VALUES (1, 'growth', 'trader1');
UPDATE Portfolio_SEQ SET next_val = 52;