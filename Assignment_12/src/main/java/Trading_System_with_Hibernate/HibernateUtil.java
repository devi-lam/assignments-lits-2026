package Trading_System_with_Hibernate;

import io.github.cdimascio.dotenv.Dotenv;
import org.hibernate.SessionFactory;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.hibernate.cfg.Configuration;
import org.hibernate.cfg.Environment;
import org.hibernate.service.ServiceRegistry;

import java.util.Properties;

public class HibernateUtil {
    private static SessionFactory sessionFactory;

    public static synchronized SessionFactory getSessionFactory() {
        if (sessionFactory == null) {
            try {
                Dotenv dotenv = Dotenv.configure()
                        .directory("D:/assignments-lits-2026/Assignment_12")  // folder tempat .env
                        .ignoreIfMissing()
                        .load();

                String url = dotenv.get("hibernateDbUrl");;
                String user = dotenv.get("dbUser");      // bukan "username" (bentrok dengan Windows)
                String password = dotenv.get("password");

                if (url == null || user == null) {
                    throw new IllegalStateException(
                            "dbUrl / dbUser tidak ditemukan. Cek isi file .env");
                }

                Configuration configuration = new Configuration();

                Properties properties = new Properties();
                properties.put(Environment.DRIVER, "com.mysql.cj.jdbc.Driver");
                properties.put(Environment.URL, url);
                properties.put(Environment.USER, user);
                properties.put(Environment.PASS, password == null ? "" : password);
                properties.put(Environment.DIALECT, "org.hibernate.dialect.MySQL8Dialect");

                // Pool bawaan Hibernate (tanpa HikariCP, jadi tidak butuh dependency tambahan)
                properties.put(Environment.POOL_SIZE, "5");

                // SQL display settings
                properties.put(Environment.SHOW_SQL, "true");
                properties.put(Environment.FORMAT_SQL, "true");
                properties.put(Environment.USE_SQL_COMMENTS, "true");

                // Schema management
                properties.put(Environment.HBM2DDL_AUTO, "update");

                // Performance settings
                properties.put(Environment.STATEMENT_BATCH_SIZE, "20");
                properties.put(Environment.ORDER_INSERTS, "true");
                properties.put(Environment.ORDER_UPDATES, "true");

                configuration.setProperties(properties);

                configuration.addAnnotatedClass(TradingAccount.class);
                configuration.addAnnotatedClass(Portfolio.class);
                configuration.addAnnotatedClass(Trade.class);
                configuration.addAnnotatedClass(Stock.class);
                configuration.addAnnotatedClass(Position.class);

                ServiceRegistry serviceRegistry = new StandardServiceRegistryBuilder()
                        .applySettings(configuration.getProperties())
                        .build();

                sessionFactory = configuration.buildSessionFactory(serviceRegistry);

                System.out.println("Hibernate SessionFactory created successfully");

            } catch (Exception e) {
                System.err.println("SessionFactory creation failed: " + e.getMessage());
                throw new ExceptionInInitializerError(e);   // jangan kembalikan null
            }
        }
        return sessionFactory;
    }

    public static synchronized void shutdown() {
        if (sessionFactory != null) {
            sessionFactory.close();
            sessionFactory = null;
        }
    }
}