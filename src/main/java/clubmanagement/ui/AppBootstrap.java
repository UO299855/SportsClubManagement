package clubmanagement.ui;

import clubmanagement.db.DatabaseWarmUp;
import clubmanagement.factory.Factories;
import clubmanagement.model.service.member.RectificationService;
import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.IntelliJTheme;
import javafx.application.Platform;
import org.slf4j.LoggerFactory;

import javax.swing.*;
import java.io.InputStream;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Common start-up tasks shared by the normal and the developer entry points.
 */
public final class AppBootstrap {

    public static final String THEMES_FOLDER = "/themes/";
    public static final String DEFAULT_THEME = "light.theme.json";

    private AppBootstrap() {
    }

    public static void initialize() {
        initializeEnvironment();
        startBackgroundServices();
    }

    public static void initializeEnvironment() {
        System.setProperty("prism.order", "sw");
        // To ensure proper javaFx behaviour
        Platform.setImplicitExit(false);
        // Load default theme on startup
        applyTheme(DEFAULT_THEME);
    }

    public static void startBackgroundServices() {
        startCancellationProcessing();
        startRepairOrderProcessing();

        DatabaseWarmUp.startSync();
        startDataRequestProcessing();
    }

    public static void applyTheme(String themeFileName) {
        try (InputStream stream = AppBootstrap.class.getResourceAsStream(THEMES_FOLDER + themeFileName)) {
            if (stream != null) {
                IntelliJTheme.setup(stream);
                FlatLaf.updateUI();
            } else {
                System.err.println("Theme file not found: " + themeFileName);
            }
        } catch (Exception e) {
            System.err.println("Error applying theme '" + themeFileName + "': " + e.getMessage());
        }
    }

    private static void startRepairOrderProcessing() {
        var worker = Executors.newSingleThreadScheduledExecutor(task -> {
            var thread = new Thread(task, "ordenes-reparacion");
            thread.setDaemon(true);
            return thread;
        });
        var service = Factories.service.forIncident();
        var failureReported = new AtomicBoolean();
        worker.scheduleWithFixedDelay(() -> {
            try {
                service.resolveDueRepairOrders();
                failureReported.set(false);
            } catch (RuntimeException ex) {
                if (failureReported.compareAndSet(false, true)) {
                    LoggerFactory.getLogger(AppBootstrap.class)
                            .warn("No se han podido cerrar las órdenes de reparación vencidas", ex);
                }
            }
        }, 0, 1, TimeUnit.SECONDS);
    }

    private static void startDataRequestProcessing() {
        var worker = Executors.newSingleThreadScheduledExecutor(task -> {
            var thread = new Thread(task, "solicitudes-datos");
            thread.setDaemon(true);
            return thread;
        });
        worker.scheduleWithFixedDelay(() -> {
            try {
                new RectificationService().rejectExpiredRequests();
            } catch (RuntimeException ex) {
                LoggerFactory.getLogger(AppBootstrap.class)
                        .warn("No se han podido rechazar las solicitudes de rectificación vencidas", ex);
            }
        }, 0, 1, TimeUnit.MINUTES);
    }

    private static void startCancellationProcessing() {
        var worker = Executors.newSingleThreadScheduledExecutor(task -> {
            var thread = new Thread(task, "cancelaciones-pendientes");
            thread.setDaemon(true);
            return thread;
        });
        var service = Factories.service.createReservationService();
        Runnable resolve = () -> {
            try {
                service.resolvePendingCancellations();
            } catch (RuntimeException ex) {
                LoggerFactory.getLogger(AppBootstrap.class)
                        .warn("No se han podido resolver las cancelaciones pendientes", ex);
            }
        };
        worker.execute(resolve);
        long minute = TimeUnit.MINUTES.toMillis(1);
        worker.scheduleAtFixedRate(resolve, minute - System.currentTimeMillis() % minute,
                minute, TimeUnit.MILLISECONDS);
    }

    public static void shutdown() {
        Platform.exit();
        System.exit(0);
    }
}
