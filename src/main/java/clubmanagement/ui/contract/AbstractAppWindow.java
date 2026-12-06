package clubmanagement.ui.contract;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Main application window. The user is already authenticated by the launcher,
 * so this class only registers the available sections and opens the initial
 * one. Closing the window (or using the "Cerrar sesión" action) returns to the
 * launcher.
 */
public abstract class AbstractAppWindow<T> extends JFrame {

    public static final Dimension DEFAULT_MIN_SIZE = new Dimension(1100, 600);

    private final JPanel mainPanel;
    private final CardLayout cardLayout;
    private final Map<String, AbstractSectionPanel<T>> panelAliasMap = new HashMap<>();
    private final T authenticatedUser;
    private final Runnable onClose;
    private boolean closeNotified;

    protected AbstractAppWindow(T authenticatedUser, Runnable onClose) {
        this.authenticatedUser = authenticatedUser;
        this.onClose = onClose;
        this.setMinimumSize(DEFAULT_MIN_SIZE);
        this.setLocationRelativeTo(null);
        this.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        this.setTitle("Gestión de instalaciones deportivas");

        this.cardLayout = new CardLayout();
        this.mainPanel = new JPanel(this.cardLayout);
        this.add(mainPanel);

        getSectionPanels().forEach(this::registerScreen);

        final String initialScreen = initialScreenFor(authenticatedUser);
        addWindowListener(new WindowAdapter() {
            private boolean opened;

            @Override
            public void windowOpened(WindowEvent event) {
                if (!opened) {
                    opened = true;
                    switchScreen(initialScreen);
                }
            }

            @Override
            public void windowClosed(WindowEvent event) {
                if (!closeNotified) {
                    closeNotified = true;
                    if (AbstractAppWindow.this.onClose != null) {
                        AbstractAppWindow.this.onClose.run();
                    }
                }
            }
        });
    }

    /**
     * @return List of views associated to the window
     */
    protected abstract List<AbstractSectionPanel<T>> getSectionPanels();

    /**
     * @return name of the section that must be shown after signing in
     */
    protected abstract String initialScreenFor(T authenticatedUser);

    protected T getAuthenticatedUser() {
        return authenticatedUser;
    }

    /**
     * Switches the screen to the specified screen and notifies the section
     * about the authenticated user.
     */
    private void switchScreen(String screenName) {
        AbstractSectionPanel<T> nextPanel = this.panelAliasMap.get(screenName);
        if (nextPanel == null) {
            throw new IllegalArgumentException("No existe la pantalla: " + screenName);
        }
        nextPanel.notifySelection(this.authenticatedUser);
        this.cardLayout.show(this.mainPanel, screenName);
    }

    /**
     * Called when the user chooses to close the session. The window is
     * disposed and the launcher is shown again through the window listener.
     */
    void backToParent() {
        dispose();
    }

    private void registerScreen(AbstractSectionPanel<T> panel) {
        String screenTitle = panel.getScreenName();
        this.panelAliasMap.put(screenTitle, panel);
        this.mainPanel.add(screenTitle, panel);
    }
}
