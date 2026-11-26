package ips.clubmanagement.db;

import ips.clubmanagement.db.exception.AppDbSetupException;
import ips.clubmanagement.db.util.AppDbUtil;

import java.sql.Connection;
import java.util.concurrent.CompletableFuture;

/**
 * Pays the cost of the first database access (static initialization of {@link AppDatabase},
 * connection pool creation, engine startup and first query) at application startup,
 * so that on-demand queries do not suffer the delay later.
 */
public final class DatabaseWarmUp {
    private static final System.Logger LOGGER = System.getLogger(DatabaseWarmUp.class.getName());

    private DatabaseWarmUp() {
    }

    /**
     * Starts the warm-up in a daemon thread and returns immediately.
     * The returned future can be ignored or joined if a deterministic wait is needed.
     */
    public static CompletableFuture<Void> startAsync() {
        return CompletableFuture.runAsync(DatabaseWarmUp::run, DatabaseWarmUp::runInDaemonThread);
    }

    public static void startSync() {
        AppDatabase database = new AppDatabase();
        try (Connection connection = database.getConnection()) {
            // Exercises the same code path real queries use (QueryRunner / handlers)
            AppDbUtil.executeQuerySingleColumn("SELECT 1", connection);
        } catch (Exception e) {
            throw new AppDbSetupException("DB test handshake error");
        }
    }

    private static void runInDaemonThread(Runnable task) {
        Thread thread = new Thread(task, "db-warmup");
        thread.setDaemon(true);
        thread.start();
    }

    private static void run() {
        long startNanos = System.nanoTime();
        AppDatabase database = new AppDatabase(); // triggers static init: config, driver, pool
        try (Connection connection = database.getConnection()) {
            // Exercises the same code path real queries use (QueryRunner / handlers)
            AppDbUtil.executeQuerySingleColumn("SELECT 1", connection);
            LOGGER.log(System.Logger.Level.INFO,
                    "Database warm-up finished in {0} ms", (System.nanoTime() - startNanos) / 1_000_000);
        } catch (Exception e) {
            // A failed warm-up must never prevent the app from starting
            LOGGER.log(System.Logger.Level.WARNING, "Database warm-up failed", e);
        }
    }
}