package clubmanagement.ui;

import clubmanagement.db.AppDatabase;
import clubmanagement.db.DatabasePopulationState;
import clubmanagement.model.service.auth.AuthenticatedUser;
import clubmanagement.ui.util.DialogUtil;

import javax.swing.*;
import java.awt.*;

/**
 * Normal application entry point.
 *
 * <p>It ensures that the database contains the demo data (without exposing the
 * developer launcher), asks the user to sign in and opens the area that
 * corresponds to the authenticated profile.</p>
 */
public class AppLoginMain {

    public static void main(String[] args) {
        AppBootstrap.initializeEnvironment();
        EventQueue.invokeLater(AppLoginMain::launch);
    }

    private static void launch() {
        ensureDatabaseIsPopulated();
        AppBootstrap.startBackgroundServices();
        showLogin();
    }

    private static void ensureDatabaseIsPopulated() {
        if (DatabasePopulationState.isPopulated()) {
            return;
        }
        try {
            AppDatabase database = new AppDatabase();
            database.createDatabase(false);
            database.populateDatabase();
            DatabasePopulationState.setPopulated(true);
        } catch (RuntimeException exception) {
            JOptionPane.showMessageDialog(null,
                    "No se ha podido preparar la base de datos de la aplicación.",
                    "Error", JOptionPane.ERROR_MESSAGE);
            AppBootstrap.shutdown();
        }
    }

    private static void showLogin() {
        LoginDialog dialog = new LoginDialog(null);
        dialog.setVisible(true);
        AuthenticatedUser user = dialog.getAuthenticatedUser();
        if (user == null) {
            AppBootstrap.shutdown();
            return;
        }
        openApplication(user);
    }

    private static void openApplication(AuthenticatedUser user) {
        JFrame window;
        if (user.isEmployee()) {
            window = new ClubManagementWindow(user.employee(), AppLoginMain::showLogin);
        } else if (user.isMember()) {
            window = new ClubMemberWindow(user.member(), AppLoginMain::showLogin);
        } else if (user.isAuditor()) {
            window = new AuditorWindow(user.auditor(), AppLoginMain::showLogin);
        } else {
            AppBootstrap.shutdown();
            return;
        }
        DialogUtil.setDefaultParent(window);
        window.setVisible(true);
    }
}
