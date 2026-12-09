package Trading_System_with_Hibernate;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.hibernate.query.Query;
import java.math.BigDecimal;
import java.util.List;

public class TradingDAO {
    private final SessionFactory sessionFactory;

    public TradingDAO(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    // ====================
    // CREATE Operations
    // ====================

    /**
     * Save a new trading account
     */
    public Long createAccount(TradingAccount account) {
        Session session = sessionFactory.openSession();
        Transaction transaction = null;

        try {
            transaction = session.beginTransaction();

            // save() returns the generated ID
            Long id = (Long) session.save(account);

            transaction.commit();
            System.out.println("✓ Account created with ID: " + id);
            return id;

        } catch (Exception e) {
            if (transaction != null) {
                transaction.rollback();
            }
            System.err.println("✗ Failed to create account: " + e.getMessage());
            throw new RuntimeException("Account creation failed", e);
        } finally {
            session.close();
        }
    }

    /**
     * Persist a new stock
     */
    public void createStock(Stock stock) {
        Session session = sessionFactory.openSession();
        Transaction transaction = null;

        try {
            transaction = session.beginTransaction();

            session.merge(stock);   // sebelumnya: session.persist(stock)

            transaction.commit();
            System.out.println("✓ Stock saved: " + stock.getSymbol());

        } catch (Exception e) {
            if (transaction != null) {
                transaction.rollback();
            }
            System.err.println("✗ Failed to create stock: " + e.getMessage());
            throw new RuntimeException("Stock creation failed", e);
        } finally {
            session.close();
        }
    }

    /**
     * Execute a trade (create trade and update position)
     */
    public Long executeTrade(Trade trade) {
        Session session = sessionFactory.openSession();
        Transaction transaction = null;

        try {
            transaction = session.beginTransaction();

            // Muat ulang account dan stock di dalam session ini
            TradingAccount account = session.get(TradingAccount.class, trade.getAccount().getId());
            Stock stock = session.get(Stock.class, trade.getSymbol());

            if (account == null) throw new IllegalArgumentException("Account not found");
            if (stock == null) throw new IllegalArgumentException("Stock not found: " + trade.getSymbol());

            trade.setAccount(account);
            trade.setStock(stock);

            BigDecimal total = trade.getPrice().multiply(BigDecimal.valueOf(trade.getQuantity()));

            // Cari posisi yang sudah ada
            Portfolio portfolio = account.getPortfolio();
            Position position = null;
            if (portfolio != null) {
                position = session.createQuery(
                                "FROM Position p WHERE p.portfolio = :portfolio AND p.stock = :stock",
                                Position.class)
                        .setParameter("portfolio", portfolio)
                        .setParameter("stock", stock)
                        .uniqueResult();
            }

            if (trade.getTradeType() == TradeType.BUY) {
                if (account.getBalance().compareTo(total) < 0) {
                    throw new IllegalStateException("Insufficient funds: balance "
                            + account.getBalance() + ", required " + total);
                }
                account.setBalance(account.getBalance().subtract(total));

                if (portfolio != null) {
                    if (position == null) {
                        position = new Position(stock, trade.getQuantity(), trade.getPrice());
                        position.setPortfolio(portfolio);
                        session.save(position);
                    } else {
                        position.updateAfterBuy(trade.getQuantity(), trade.getPrice());
                    }
                }
            } else {
                if (position == null) {
                    throw new IllegalStateException("No position in " + trade.getSymbol() + " to sell");
                }
                position.updateAfterSell(trade.getQuantity());
                account.setBalance(account.getBalance().add(total));
            }

            Long tradeId = (Long) session.save(trade);

            transaction.commit();
            System.out.println("✓ Trade executed successfully: " + tradeId);
            return tradeId;

        } catch (Exception e) {
            if (transaction != null) {
                transaction.rollback();
            }
            System.err.println("✗ Trade execution failed: " + e.getMessage());
            throw new RuntimeException("Trade execution failed", e);
        } finally {
            session.close();
        }
    }

    // ====================
    // READ Operations
    // ====================

    /**
     * Get account by ID
     */
    public TradingAccount getAccount(Long id) {
        Session session = sessionFactory.openSession();
        try {
            // get() returns null if not found
            return session.get(TradingAccount.class, id);
        } finally {
            session.close();
        }
    }

    /**
     * Load account by ID (throws exception if not found)
     */
    public TradingAccount loadAccount(Long id) {
        Session session = sessionFactory.openSession();
        try {
            // load() throws ObjectNotFoundException if not found
            // Returns proxy that loads data on first access (lazy)
            return session.load(TradingAccount.class, id);
        } finally {
            session.close();
        }
    }

    /**
     * Get stock by symbol
     */
    public Stock getStock(String symbol) {
        Session session = sessionFactory.openSession();
        try {
            return session.get(Stock.class, symbol.toUpperCase());
        } finally {
            session.close();
        }
    }

    /**
     * Get all active accounts
     */
    public List<TradingAccount> getAllActiveAccounts() {
        Session session = sessionFactory.openSession();
        try {
            Query<TradingAccount> query = session.createQuery(
                    "FROM TradingAccount WHERE isActive = true ORDER BY accountName",
                    TradingAccount.class
            );
            return query.list();
        } finally {
            session.close();
        }
    }

    /**
     * Get account with all trades (join fetch to avoid N+1)
     */
    public TradingAccount getAccountWithTrades(Long id) {
        Session session = sessionFactory.openSession();
        try {
            Query<TradingAccount> query = session.createQuery(
                    "SELECT DISTINCT a FROM TradingAccount a " +
                            "LEFT JOIN FETCH a.trades " +
                            "WHERE a.id = :id",
                    TradingAccount.class
            );
            query.setParameter("id", id);
            return query.uniqueResult();
        } finally {
            session.close();
        }
    }

    /**
     * Get portfolio with all positions and stocks
     */
    public Portfolio getPortfolioWithPositions(Long id) {
        Session session = sessionFactory.openSession();
        try {
            Query<Portfolio> query = session.createQuery(
                    "SELECT DISTINCT p FROM Portfolio p " +
                            "LEFT JOIN FETCH p.positions pos " +
                            "LEFT JOIN FETCH pos.stock " +
                            "WHERE p.id = :id",
                    Portfolio.class
            );
            query.setParameter("id", id);
            return query.uniqueResult();
        } finally {
            session.close();
        }
    }

    // ====================
    // UPDATE Operations
    // ====================

    /**
     * Update account balance
     */
    public void updateAccountBalance(Long accountId, BigDecimal newBalance) {
        Session session = sessionFactory.openSession();
        Transaction transaction = null;

        try {
            transaction = session.beginTransaction();

            TradingAccount account = session.get(TradingAccount.class, accountId);
            if (account != null) {
                account.setBalance(newBalance);
                // No need to call update() - automatic dirty checking
                // Hibernate detects changes and updates automatically
            }

            transaction.commit();
            System.out.println("✓ Account balance updated");

        } catch (Exception e) {
            if (transaction != null) {
                transaction.rollback();
            }
            System.err.println("✗ Failed to update balance: " + e.getMessage());
            throw new RuntimeException("Balance update failed", e);
        } finally {
            session.close();
        }
    }

    /**
     * Update stock prices in batch
     */
    public int updateStockPrices(java.util.Map<String, BigDecimal> priceUpdates) {
        Session session = sessionFactory.openSession();
        Transaction transaction = null;

        try {
            transaction = session.beginTransaction();

            int updateCount = 0;
            for (java.util.Map.Entry<String, BigDecimal> entry : priceUpdates.entrySet()) {
                Stock stock = session.get(Stock.class, entry.getKey());
                if (stock != null) {
                    stock.updatePrice(entry.getValue());
                    updateCount++;
                }
            }

            transaction.commit();
            System.out.println("✓ Updated " + updateCount + " stock prices");
            return updateCount;

        } catch (Exception e) {
            if (transaction != null) {
                transaction.rollback();
            }
            System.err.println("✗ Failed to update prices: " + e.getMessage());
            throw new RuntimeException("Price update failed", e);
        } finally {
            session.close();
        }
    }

    /**
     * Merge detached entity
     */
    public TradingAccount mergeAccount(TradingAccount detachedAccount) {
        Session session = sessionFactory.openSession();
        Transaction transaction = null;

        try {
            transaction = session.beginTransaction();

            // merge() updates if exists, inserts if new
            TradingAccount mergedAccount = (TradingAccount) session.merge(detachedAccount);

            transaction.commit();
            System.out.println("✓ Account merged");
            return mergedAccount;

        } catch (Exception e) {
            if (transaction != null) {
                transaction.rollback();
            }
            System.err.println("✗ Failed to merge account: " + e.getMessage());
            throw new RuntimeException("Account merge failed", e);
        } finally {
            session.close();
        }
    }

    // ====================
    // DELETE Operations
    // ====================

    /**
     * Delete a trade
     */
    public void deleteTrade(Long tradeId) {
        Session session = sessionFactory.openSession();
        Transaction transaction = null;

        try {
            transaction = session.beginTransaction();

            Trade trade = session.get(Trade.class, tradeId);
            if (trade != null) {
                session.delete(trade);
            }

            transaction.commit();
            System.out.println("✓ Trade deleted");

        } catch (Exception e) {
            if (transaction != null) {
                transaction.rollback();
            }
            System.err.println("✗ Failed to delete trade: " + e.getMessage());
            throw new RuntimeException("Trade deletion failed", e);
        } finally {
            session.close();
        }
    }

    /**
     * Delete inactive accounts (bulk delete)
     */
    public int deleteInactiveAccounts() {
        Session session = sessionFactory.openSession();
        Transaction transaction = null;

        try {
            transaction = session.beginTransaction();

            // Bulk delete with HQL
            Query query = session.createQuery(
                    "DELETE FROM TradingAccount WHERE isActive = false"
            );
            int deletedCount = query.executeUpdate();

            transaction.commit();
            System.out.println("✓ Deleted " + deletedCount + " inactive accounts");
            return deletedCount;

        } catch (Exception e) {
            if (transaction != null) {
                transaction.rollback();
            }
            System.err.println("✗ Failed to delete accounts: " + e.getMessage());
            throw new RuntimeException("Account deletion failed", e);
        } finally {
            session.close();
        }
    }

    // ====================
    // QUERY Operations
    // ====================

    /**
     * Find accounts by criteria
     */
    public List<TradingAccount> findAccountsByType(AccountType type) {
        Session session = sessionFactory.openSession();
        try {
            Query<TradingAccount> query = session.createQuery(
                    "FROM TradingAccount WHERE accountType = :type AND isActive = true",
                    TradingAccount.class
            );
            query.setParameter("type", type);
            return query.list();
        } finally {
            session.close();
        }
    }

    /**
     * Find trades within date range
     */
    public List<Trade> findTradesByDateRange(java.time.LocalDateTime startDate,
                                             java.time.LocalDateTime endDate) {
        Session session = sessionFactory.openSession();
        try {
            Query<Trade> query = session.createQuery(
                    "FROM Trade WHERE tradeDate BETWEEN :startDate AND :endDate ORDER BY tradeDate DESC",
                    Trade.class
            );
            query.setParameter("startDate", startDate);
            query.setParameter("endDate", endDate);
            return query.list();
        } finally {
            session.close();
        }
    }

    /**
     * Get top performing positions
     */
    public List<Position> getTopPerformers(int limit) {
        Session session = sessionFactory.openSession();
        try {
            Query<Position> query = session.createQuery(
                    "FROM Position p WHERE p.currentPrice > p.averagePrice " +
                            "ORDER BY (p.currentPrice - p.averagePrice) / p.averagePrice DESC",
                    Position.class
            );
            query.setMaxResults(limit);
            return query.list();
        } finally {
            session.close();
        }
    }

    /**
     * Get account summary with aggregate data
     */
    public List<Object[]> getAccountSummary() {
        Session session = sessionFactory.openSession();
        try {
            Query<Object[]> query = session.createQuery(
                    "SELECT a.accountName, a.accountType, COUNT(t.id), SUM(t.quantity * t.price) " +
                            "FROM TradingAccount a LEFT JOIN a.trades t " +
                            "GROUP BY a.id, a.accountName, a.accountType " +
                            "HAVING COUNT(t.id) > 0 " +
                            "ORDER BY SUM(t.quantity * t.price) DESC",
                    Object[].class
            );
            return query.list();
        } finally {
            session.close();
        }
    }
}