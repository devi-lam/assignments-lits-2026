package MultiThreaded_Trading_System;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Sistem trading in-memory yang aman digunakan oleh banyak thread.
 *
 * Requirement yang diterapkan:
 * 1. Memproses beberapa transaksi saham secara bersamaan melalui thread pool.
 * 2. Mengelola portfolio secara thread-safe menggunakan ConcurrentHashMap dan lock.
 * 3. Memproses pembaruan harga pasar secara real-time melalui executor asinkron.
 * 4. Menghitung nilai portfolio secara bersamaan menggunakan total atomik.
 * 5. Menangani input tidak valid dan kegagalan executor dengan logging terstruktur.
 * 6. Menggunakan read/write lock, ConcurrentHashMap, dan shutdown executor yang benar.
 */
class ProductionTradingSystem {
    private static final Logger LOGGER = Logger.getLogger(ProductionTradingSystem.class.getName());

    // Penyimpanan posisi aman untuk diakses oleh banyak thread.
    private final ConcurrentHashMap<String, StockPosition> positions = new ConcurrentHashMap<>();
    // Read/write lock menjaga pembaruan dan pembacaan portfolio tetap konsisten.
    private final ReentrantReadWriteLock portfolioLock = new ReentrantReadWriteLock();
    // Nilai portfolio disimpan secara atomik agar pembaca selalu mendapat nilai tunggal.
    private final AtomicReference<Double> totalValue = new AtomicReference<>(0.0);
    // Satu worker menjaga urutan pemrosesan pembaruan harga.
    private final ExecutorService priceUpdateExecutor =
        Executors.newSingleThreadExecutor(r -> new Thread(r, "price-update-worker"));
    // Lima worker memproses transaksi secara paralel.
    private final ExecutorService tradeExecutor =
        Executors.newFixedThreadPool(5, r -> new Thread(r, "trade-worker"));

    /**
     * Tahap transaksi:
     * 1. Memvalidasi simbol, jumlah saham, dan harga.
     * 2. Mengambil write lock sebelum mengubah posisi portfolio.
     * 3. Mengelola pembelian atau penjualan secara thread-safe.
     * 4. Menghitung ulang nilai portfolio setelah transaksi.
     * 5. Mencatat transaksi melalui logger.
     * <p>
     * Jumlah positif berarti pembelian dan jumlah negatif berarti penjualan.
     */
    public void updatePosition(String symbol, int quantity, double price) {
        // Tahap 1: validasi simbol, jumlah saham, dan harga sebelum transaksi.
        validateSymbol(symbol);
        validateQuantity(quantity);
        validatePrice(price);

        // Tahap 2: ambil write lock agar pembaruan portfolio tidak bersamaan.
        portfolioLock.writeLock().lock();
        try {
            positions.compute(symbol, (key, existing) -> {
                if (existing == null) {
                    // Posisi baru hanya boleh dibuka melalui pembelian.
                    if (quantity < 0) {
                        throw new IllegalArgumentException(
                            "Cannot sell " + (-quantity) + " shares of " + symbol + "; no position exists");
                    }
                    return new StockPosition(symbol, quantity, price);
                }

                // Hitung ulang jumlah saham, harga rata-rata, dan harga pasar.
                StockPosition updated = existing.updatePosition(quantity, price);
                return updated.getShares() == 0 ? null : updated;
            });
            // Tahap 3: hitung ulang nilai seluruh posisi setelah transaksi.
            recalculateTotalValue();
        } finally {
            portfolioLock.writeLock().unlock();
        }

        // Tahap 4: catat bahwa transaksi berhasil diproses.
        LOGGER.log(Level.INFO, "{0} shares for {1} updated at price {2}",
            new Object[]{quantity, symbol, price});
    }

    /**
     * Tahap pemrosesan paralel transaksi saham:
     * 1. Mengirim transaksi ke lima worker melalui tradeExecutor.
     * 2. Memungkinkan beberapa transaksi diproses bersamaan.
     * 3. Mengembalikan Future untuk memantau atau menunggu hasil transaksi.
     * 4. Melaporkan RejectedExecutionException jika thread pool tidak menerima tugas.
     */
    public Future<?> processTrade(String symbol, int quantity, double price) {
        try {
            // Kirim transaksi ke thread pool dan kembalikan Future untuk pemantauan.
            return tradeExecutor.submit(() -> updatePosition(symbol, quantity, price));
        } catch (RejectedExecutionException ex) {
            LOGGER.log(Level.SEVERE, "Trade could not be submitted", ex);
            throw ex;
        }
    }

    /**
     * Tahap pembaruan harga pasar real-time:
     * 1. Memvalidasi simbol dan harga baru.
     * 2. Mengirim pembaruan ke single-thread priceUpdateExecutor.
     * 3. Mengambil write lock agar pembaruan harga konsisten.
     * 4. Memperbarui harga posisi dan menghitung ulang nilai portfolio.
     * 5. Melaporkan kegagalan pengiriman tugas melalui logger.
     */
    public Future<?> updatePrice(String symbol, double price) {
        // Validasi sebelum pembaruan harga dikirim ke worker asinkron.
        validateSymbol(symbol);
        validatePrice(price);

        try {
            return priceUpdateExecutor.submit(() -> {
                // Gunakan write lock saat memperbarui harga pasar posisi.
                portfolioLock.writeLock().lock();
                try {
                    positions.computeIfPresent(symbol, (key, position) ->
                        position.withCurrentPrice(price));
                    // Sinkronkan nilai total portfolio dengan harga pasar terbaru.
                    recalculateTotalValue();
                } finally {
                    portfolioLock.writeLock().unlock();
                }
                LOGGER.log(Level.INFO, "Price for {0} updated to {1}",
                    new Object[]{symbol, price});
            });
        } catch (RejectedExecutionException ex) {
            LOGGER.log(Level.SEVERE, "Price update could not be submitted", ex);
            throw ex;
        }
    }

    private void recalculateTotalValue() {
        // Tahap kalkulasi konkurensi: setiap posisi dihitung dari saham x harga pasar.
        // Jumlahkan nilai pasar = jumlah saham x harga pasar setiap posisi.
        double newTotal = positions.values().stream()
            .mapToDouble(StockPosition::getCurrentValue)
            .sum();
        // AtomicReference memastikan pembaca mendapatkan referensi nilai total yang utuh.
        totalValue.set(newTotal);
    }

    /**
     * Tahap snapshot portfolio:
     * 1. Meminta read lock untuk pembacaan yang konsisten.
     * 2. Menyalin setiap posisi agar pemanggil tidak memutar objek internal.
     * 3. Membaca nilai portfolio atomik dan mengembalikannya sebagai ringkasan.
     */
    public PortfolioSummary getPortfolioSummary() {
        // Ambil snapshot dengan read lock agar datanya konsisten.
        portfolioLock.readLock().lock();
        try {
            Map<String, StockPosition> snapshot = new HashMap<>();
            positions.forEach((symbol, position) ->
                snapshot.put(symbol, position.copy()));
            return new PortfolioSummary(snapshot, totalValue.get());
        } finally {
            portfolioLock.readLock().unlock();
        }
    }

    private static void validateSymbol(String symbol) {
        if (symbol == null || symbol.trim().isEmpty()) {
            throw new IllegalArgumentException("Stock symbol must not be empty");
        }
    }

    private static void validateQuantity(int quantity) {
        if (quantity == 0) {
            throw new IllegalArgumentException("Trade quantity must not be zero");
        }
    }

    private static void validatePrice(double price) {
        if (!Double.isFinite(price) || price <= 0.0) {
            throw new IllegalArgumentException("Price must be a finite value greater than zero");
        }
    }

    public void shutdown() {
        // Tahap penghentian: berhenti menerima tugas, tunggu maksimal lima detik,
        // lalu paksa penghentian jika worker belum selesai.
        shutdownExecutor(priceUpdateExecutor);
        shutdownExecutor(tradeExecutor);
    }

    private void shutdownExecutor(ExecutorService executor) {
        executor.shutdown();
        try {
            if (!executor.awaitTermination(5, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException ex) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}

final class StockPosition {
    // Tahap keamanan objek: StockPosition immutable agar transaksi
    // tidak mengubah data posisi lama secara langsung dan aman dibagikan antarthread.
    private final String symbol;
    private final int shares;
    private final double averagePrice;
    private final double currentPrice;

    public StockPosition(String symbol, int shares, double price) {
        if (shares <= 0) {
            throw new IllegalArgumentException("Initial share quantity must be positive");
        }
        this.symbol = symbol;
        this.shares = shares;
        this.averagePrice = price;
        this.currentPrice = price;
    }

    private StockPosition(String symbol, int shares, double averagePrice, double currentPrice) {
        this.symbol = symbol;
        this.shares = shares;
        this.averagePrice = averagePrice;
        this.currentPrice = currentPrice;
    }

    public StockPosition updatePosition(int quantity, double price) {
        // Hitung jumlah saham setelah pembelian atau penjualan.
        int totalShares = shares + quantity;
        if (totalShares < 0) {
            throw new IllegalArgumentException(
                "Cannot sell " + (-quantity) + " shares of " + symbol +
                "; only " + shares + " shares are held");
        }

        if (totalShares == 0) {
            return new StockPosition(symbol, 0, averagePrice, price);
        }

        if (quantity > 0) {
            // Pembelian menambah modal, lalu menghasilkan harga rata-rata baru.
            double totalCost = (shares * averagePrice) + (quantity * price);
            return new StockPosition(
                symbol, totalShares, totalCost / totalShares, price);
        }

        return new StockPosition(symbol, totalShares, averagePrice, price);
    }

    public StockPosition withCurrentPrice(double price) {
        return new StockPosition(symbol, shares, averagePrice, price);
    }

    public StockPosition copy() {
        return new StockPosition(symbol, shares, averagePrice, currentPrice);
    }

    public double getCurrentValue() {
        return shares * currentPrice;
    }

    public String getSymbol() { return symbol; }
    public int getShares() { return shares; }
    public double getAveragePrice() { return averagePrice; }
    public double getCurrentPrice() { return currentPrice; }
}

final class PortfolioSummary {
    private final Map<String, StockPosition> positions;
    private final double totalValue;

    public PortfolioSummary(Map<String, StockPosition> positions, double totalValue) {
        this.positions = new HashMap<>(positions);
        this.totalValue = totalValue;
    }

    public Map<String, StockPosition> getPositions() {
        return new HashMap<>(positions);
    }

    public double getTotalValue() { return totalValue; }
}

public class MultiThreaded_Trading_System {
    public static void main(String[] args) {
        // Tahap 1: buat sistem trading beserta executor thread.
        ProductionTradingSystem system = new ProductionTradingSystem();
        try {
            // Tahap 2: beli 10 saham AAPL pada harga 150.
            system.updatePosition("AAPL", 10, 150.0);
            // Tahap 3: tampilkan nilai portfolio saat ini.
            System.out.println(system.getPortfolioSummary().getTotalValue());
        } finally {
            // Tahap 4: hentikan seluruh executor untuk menghindari thread tersisa.
            system.shutdown();
        }
    }
}