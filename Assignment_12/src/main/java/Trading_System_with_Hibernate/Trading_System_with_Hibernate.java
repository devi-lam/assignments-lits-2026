/**
 * Trading System Manager - Complete Implementation
 */
package Trading_System_with_Hibernate;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;

import javax.persistence.*;      // @Entity, @Id, @Column, dan seterusnya
import java.math.BigDecimal;
import java.util.List;

public class Trading_System_with_Hibernate{
    private final SessionFactory sessionFactory;
    private final TradingDAO tradingDAO;

    public Trading_System_with_Hibernate() {
        this.sessionFactory = HibernateUtil.getSessionFactory();
        this.tradingDAO = new TradingDAO(sessionFactory);
    }

    /**
     * Initialize trading system with sample data
     */
    public void initializeTradingSystem() {
        System.out.println("=== Initializing Trading System ===");

        // Create stocks
        Stock apple = new Stock("AAPL", "Apple Inc.", "Technology", "Consumer Electronics");
        apple.setCurrentPrice(new BigDecimal("150.25"));
        tradingDAO.createStock(apple);

        Stock google = new Stock("GOOGL", "Alphabet Inc.", "Technology", "Internet Services");
        google.setCurrentPrice(new BigDecimal("2850.00"));
        tradingDAO.createStock(google);

        Stock microsoft = new Stock("MSFT", "Microsoft Corporation", "Technology", "Software");
        microsoft.setCurrentPrice(new BigDecimal("310.50"));
        tradingDAO.createStock(microsoft);

        // Lewati kalau akun sudah ada (supaya tidak duplikat)
        if (!tradingDAO.getAllActiveAccounts().isEmpty()) {
            System.out.println("✓ Account sudah ada, lewati pembuatan portfolio & account");
            return;
        }

        // Create portfolio
        Portfolio portfolio = new Portfolio("Growth Portfolio", RiskLevel.MODERATE);
        Session session = sessionFactory.openSession();
        Transaction tx = session.beginTransaction();
        session.save(portfolio);
        tx.commit();
        session.close();

        // Create trading account
        TradingAccount account = new TradingAccount(
                "John Doe Trading",
                AccountType.INDIVIDUAL,
                new BigDecimal("500000")
        );
        account.setPortfolio(portfolio);
        tradingDAO.createAccount(account);

        System.out.println("✓ Trading system initialized");
    }

    /**
     * Execute sample trades
     */
    public void executeSampleTrades() {
        System.out.println("\n=== Executing Sample Trades ===");

        Session session = sessionFactory.openSession();
        try {
            TradingAccount account = tradingDAO.getAllActiveAccounts().get(0);
            Stock apple = tradingDAO.getStock("AAPL");
            Stock google = tradingDAO.getStock("GOOGL");

            // Buy AAPL
            Trade trade1 = new Trade("AAPL", 100, new BigDecimal("150.00"), TradeType.BUY);
            trade1.setAccount(account);
            trade1.setStock(apple);
            tradingDAO.executeTrade(trade1);

            // Buy GOOGL
            Trade trade2 = new Trade("GOOGL", 50, new BigDecimal("2800.00"), TradeType.BUY);
            trade2.setAccount(account);
            trade2.setStock(google);
            tradingDAO.executeTrade(trade2);

            // Buy more AAPL
            Trade trade3 = new Trade("AAPL", 50, new BigDecimal("155.00"), TradeType.BUY);
            trade3.setAccount(account);
            trade3.setStock(apple);
            tradingDAO.executeTrade(trade3);

            System.out.println("✓ Trades executed successfully");

        } finally {
            session.close();
        }
    }

    /**
     * Display portfolio summary
     */
    public void displayPortfolioSummary() {
        System.out.println("\n=== Portfolio Summary ===");

        Session session = sessionFactory.openSession();
        try {
            List<Portfolio> portfolios = session.createQuery("FROM Portfolio", Portfolio.class).list();

            for (Portfolio portfolio : portfolios) {
                // Use join fetch to avoid N+1
                portfolio = session.createQuery(
                                "SELECT DISTINCT p FROM Portfolio p " +
                                        "LEFT JOIN FETCH p.positions pos " +
                                        "LEFT JOIN FETCH pos.stock " +
                                        "WHERE p.id = :id", Portfolio.class)
                        .setParameter("id", portfolio.getId())
                        .uniqueResult();

                System.out.println(portfolio);
                System.out.printf("Total Value: $%.2f%n", portfolio.getTotalValue());
                System.out.printf("Total P/L: $%.2f%n", portfolio.getTotalProfitLoss());
                System.out.printf("Overall Return: %.2f%%%n", portfolio.getOverallReturn());

                System.out.println("\nPositions:");
                for (Position position : portfolio.getPositions()) {
                    System.out.println("  " + position);
                }
            }

        } finally {
            session.close();
        }
    }

    /**
     * Demonstrate HQL queries
     */
    public void demonstrateHQLQueries() {
        System.out.println("\n=== HQL Query Examples ===");

        Session session = sessionFactory.openSession();
        try {
            // Top traders by trade count
            List<Object[]> results = session.createQuery(
                    "SELECT a.accountName, COUNT(t.id), SUM(t.quantity * t.price) " +
                            "FROM TradingAccount a JOIN a.trades t " +
                            "GROUP BY a.id, a.accountName " +
                            "ORDER BY COUNT(t.id) DESC",
                    Object[].class
            ).list();

            System.out.println("Top Traders:");
            for (Object[] row : results) {
                System.out.printf("  %s: %d trades, Total: $%.2f%n", row[0], row[1], row[2]);
            }

        } finally {
            session.close();
        }
    }

    /**
     * Main execution
     */
    public static void main(String[] args) {
        Trading_System_with_Hibernate manager = new Trading_System_with_Hibernate();

        try {
            manager.initializeTradingSystem();
            manager.executeSampleTrades();
            manager.displayPortfolioSummary();
            manager.demonstrateHQLQueries();

            System.out.println("\n✓ Trading system demo completed successfully");

        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            e.printStackTrace();
        } finally {
            HibernateUtil.shutdown();
        }
    }
}