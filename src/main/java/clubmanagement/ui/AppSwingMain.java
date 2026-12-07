package clubmanagement.ui;

import clubmanagement.db.AppDatabase;
import clubmanagement.db.DatabaseWarmUp;
import clubmanagement.factory.Factories;
import clubmanagement.model.service.auth.AuthenticatedUser;
import clubmanagement.model.service.member.RectificationService;
import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.IntelliJTheme;
import clubmanagement.db.DatabasePopulationState;
import clubmanagement.model.service.auth.AuthenticatedUser;
import clubmanagement.ui.util.DialogUtil;
import javafx.application.Platform;
import org.h2.tools.Server;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.io.InputStream;
import java.net.URI;
import java.net.URL;
import java.sql.SQLException;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.LoggerFactory;

/**
 * Developer entry point.
 *
 * <p>It exposes database maintenance actions (reset, populate and inspect) in
 * addition to signing in. The normal application entry point is
 * {@link AppLoginMain}.</p>
 */
public class AppSwingMain {

    private static final String THEMES_FOLDER = "/themes/";
    private static final String DEFAULT_THEME = "light.theme.json";

    // Mismo JDBC URL que db.properties
    private static final String DB_JDBC_URL = "jdbc:h2:./AppDB;MODE=MySQL;AUTO_SERVER=TRUE";
    private static final String H2_WEB_PORT = "8082";

    private static Server dbInspector;

    private final JFrame frame;

    public static void main(String[] args) {
        System.setProperty("prism.order", "sw");
        // To ensure proper javaFx behaviour
        Platform.setImplicitExit(false);
        // Load default theme on startup
        applyTheme(DEFAULT_THEME);
        startCancellationProcessing();
        startRepairOrderProcessing();

        DatabaseWarmUp.startSync();
        startDataRequestProcessing();
        AppBootstrap.initialize();
        EventQueue.invokeLater(() -> {
            try {
                AppSwingMain window = new AppSwingMain();
                window.frame.setVisible(true);
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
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
                    LoggerFactory.getLogger(AppSwingMain.class)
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
                LoggerFactory.getLogger(AppSwingMain.class)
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
                LoggerFactory.getLogger(AppSwingMain.class)
                        .warn("No se han podido resolver las cancelaciones pendientes", ex);
            }
        };
        worker.execute(resolve);
        long minute = TimeUnit.MINUTES.toMillis(1);
        worker.scheduleAtFixedRate(resolve, minute - System.currentTimeMillis() % minute,
                minute, TimeUnit.MILLISECONDS);
    }

    public AppSwingMain() {
        this.frame = new JFrame();
        this.frame.setMinimumSize(new Dimension(750, 320));
        this.frame.setLocationRelativeTo(null);
        this.frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        this.frame.setTitle("App management window");
        this.frame.setLayout(new BorderLayout(10, 10));

        // Create North panel for theme selection
        JPanel northPanel = createThemeSelectionPanel();
        this.frame.add(northPanel, BorderLayout.NORTH);

        // Center panel containing existing action buttons
        JPanel centerPanel = new JPanel(new GridLayout(5, 1, 5, 5));
        addButtons(centerPanel);
        this.frame.add(centerPanel, BorderLayout.CENTER);

        registerFxExitListener(this.frame);
    }

    private JPanel createThemeSelectionPanel() {
        JPanel themePanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        themePanel.add(new JLabel("Tema:"));

        JComboBox<String> themeComboBox = new JComboBox<>();
        populateThemeComboBox(themeComboBox);

        // Select default theme in the combo box without triggering listener
        themeComboBox.setSelectedItem(DEFAULT_THEME);

        // Switch FlatLaf theme dynamically when user selects a new item
        themeComboBox.addActionListener(e -> {
            String selectedTheme = (String) themeComboBox.getSelectedItem();
            if (selectedTheme != null) {
                applyTheme(selectedTheme);
            }
        });

        themePanel.add(themeComboBox);
        return themePanel;
    }

    private void populateThemeComboBox(JComboBox<String> comboBox) {
        try {
            URL themesUrl = getClass().getResource(THEMES_FOLDER);
            if (themesUrl != null) {
                File themesDir = new File(themesUrl.toURI());
                if (themesDir.isDirectory()) {
                    File[] themeFiles = themesDir.listFiles((dir, name) -> name.endsWith(".json"));
                    if (themeFiles != null) {
                        for (File themeFile : themeFiles) {
                            comboBox.addItem(themeFile.getName());
                        }
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Failed to scan themes directory: " + e.getMessage());
            // Fallback in case directory scanning fails
            comboBox.addItem(DEFAULT_THEME);
        }
    }

    private static void applyTheme(String themeFileName) {
        try (InputStream stream = AppSwingMain.class.getResourceAsStream(THEMES_FOLDER + themeFileName)) {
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

    private void addButtons(JPanel panel) {
        panel.add(getResetDbButton());
        panel.add(getPopulateDb());
        panel.add(getInspectDB());
        panel.add(getLoginButton());
    }

    private JButton getResetDbButton() {
        JButton button = new JButton("Resetear la BBDD");
        button.addActionListener(event -> {
            DatabasePopulationState.setPopulated(false);
            AppDatabase db = new AppDatabase();
            db.createDatabase(false);
        });
        return button;
    }

    private JButton getPopulateDb() {
        JButton button = new JButton("Rellenar la BBDD");
        button.addActionListener(event -> {
            DatabasePopulationState.setPopulated(false);
            AppDatabase db = new AppDatabase();
            db.createDatabase(false);
            db.populateDatabase();
            DatabasePopulationState.setPopulated(true);
        });
        return button;
    }

    private JButton getLoginButton() {
        JButton button = new JButton("Iniciar sesión");
        button.addActionListener(event -> {
            LoginDialog dialog = new LoginDialog(this.frame);
            dialog.setVisible(true);
            AuthenticatedUser user = dialog.getAuthenticatedUser();
            if (user != null) {
                openApplication(user);
            }
        });
        return button;
    }

    private void openApplication(AuthenticatedUser user) {
        JFrame window;
        if (user.isEmployee()) {
            window = new ClubManagementWindow(user.employee(), this::showLauncher);
        } else if (user.isMember()) {
            window = new ClubMemberWindow(user.member(), this::showLauncher);
        } else if (user.isAuditor()) {
            window = new AuditorWindow(user.auditor(), this::showLauncher);
        } else {
            showLauncher();
            return;
        }
        this.frame.setVisible(false);
        DialogUtil.setDefaultParent(window);
        window.setVisible(true);
    }

    private void showLauncher() {
        this.frame.setVisible(true);
        this.frame.toFront();
        this.frame.requestFocus();
    }

    private JButton getInspectDB() {
        JButton button = new JButton("Inspeccionar la BBDD");
        button.addActionListener(e -> AppDatabase.openSwingConsole());
        return button;
    }


    private void registerFxExitListener(JFrame frame) {
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                // Explicitly turn off the javaFx runtime
                javafx.application.Platform.exit();
                frame.dispose();
                System.exit(0);
            }
        });
    }
}
