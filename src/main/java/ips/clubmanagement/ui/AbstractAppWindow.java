package ips.clubmanagement.ui;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.service.employee.EmployeeService;
import ips.clubmanagement.ui.contract.AbstractReturnScreen;
import ips.clubmanagement.ui.contract.ChildScreen;
import ips.clubmanagement.ui.contract.ParentScreen;
import ips.clubmanagement.ui.util.ComboUtil;
import ips.clubmanagement.ui.util.PanelUtil;

import javax.swing.*;
import java.util.List;
import java.awt.*;
import java.util.HashMap;
import java.util.Map;

public abstract class AbstractAppWindow<T> extends JFrame implements ParentScreen<T> {

    private final static String LOGIN_SCREEN_NAME = "LOGIN";
    public static final Dimension DEFAULT_MIN_SIZE = new Dimension(1100,600);

    private final JPanel mainPanel;
    private final CardLayout cardLayout;
    private final EmployeeService employeeService = Factories.service.createEmployeeService();
    private final Map<String, ChildScreen<T>> screenAliasMap = new HashMap<>();
    private T selected;
    private JButton loginButton;

    public AbstractAppWindow() {
        this.setMinimumSize(DEFAULT_MIN_SIZE);
        this.setLocationRelativeTo(null);
        this.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        this.setTitle("Gestión de instalaciones deportivas");

        this.cardLayout = new CardLayout();
        mainPanel = new JPanel(this.cardLayout);
        this.add(mainPanel);

        mainPanel.add(this.getLoginPanel(), LOGIN_SCREEN_NAME);

        // Add the admin and employee panels
        getScreens().forEach(this::registerScreen);

        // Ensures that the login screen is the first screen we see
        backToParent();
    }

    /**
     * @return List of views associated to the window
     */
    protected abstract List<AbstractReturnScreen<T>> getScreens();



    private JPanel getLoginPanel() {
        // Main container
        JPanel loginWrapper = new JPanel(new GridBagLayout());
        JPanel mainPanel = PanelUtil.panelBoxY();

        // Title and instructions
        JLabel titleLabel = new JLabel("Iniciar Sesión");
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 20));
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel subtitleLabel = new JLabel("Seleccione un perfil para acceder");
        subtitleLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        subtitleLabel.setForeground(new Color(110, 118, 129));
        subtitleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Combo and button setup
        JComboBox<T> combo = getLoginCombo();
        combo.setMaximumSize(new Dimension(320, 38));
        combo.setPreferredSize(new Dimension(320, 38));
        combo.setAlignmentX(Component.CENTER_ALIGNMENT);
        JButton button = getLoginButton();
        button.setMaximumSize(new Dimension(320, 40));
        button.setPreferredSize(new Dimension(320, 40));
        button.setAlignmentX(Component.CENTER_ALIGNMENT);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));

        // Final layout composition
        mainPanel.add(titleLabel);
        mainPanel.add(Box.createRigidArea(new Dimension(0, 6)));
        mainPanel.add(subtitleLabel);
        mainPanel.add(Box.createRigidArea(new Dimension(0, 24)));
        mainPanel.add(combo);
        mainPanel.add(Box.createRigidArea(new Dimension(0, 16)));
        mainPanel.add(button);
        loginWrapper.add(mainPanel, new GridBagConstraints());

        return loginWrapper;
    }

    /**
     * Probably will need to be stored and with a listener...
     */
    protected abstract JComboBox<T> getLoginCombo();

    protected JButton getLoginButton() {
        if (this.loginButton != null) return this.loginButton;

        this.loginButton = new JButton("Iniciar sesión");
        this.loginButton.setEnabled(false);
        loginButton.addActionListener((event) -> {
            T selected = ComboUtil.getSelected(getLoginCombo());
            if(selected != null) {
                this.selected = selected;
                String screenToShow = screenToShowFromSelected(selected);
                switchScreen(screenToShow);
            }
        });
        return loginButton;
    }

    protected abstract String screenToShowFromSelected(T selected);

    /**
     * Switches the screen to the specified screen
     * If it has an onShow event, it will be executed for the current logged in entity
     * @param screenName Name of the screen to show
     */
    public void switchScreen(String screenName) {
        ChildScreen<T> nextScreen = this.screenAliasMap.get(screenName);
        if (nextScreen != null) {
            nextScreen.onShow(this.selected);
            this.cardLayout.show(this.mainPanel, screenName);
        }
    }

    @Override
    public void backToParent() {
        getLoginCombo().setEnabled(false);
        getLoginButton().setEnabled(false);
        this.cardLayout.show(this.mainPanel, LOGIN_SCREEN_NAME);
        ComboUtil.resetComboValues(
                getLoginCombo(),
                computeLoginComboValues()
        );
        getLoginCombo().setEnabled(true);
        this.cardLayout.show(this.mainPanel, LOGIN_SCREEN_NAME);
    }

    /**
     * @return Values we want to fill the login combo with, preferable sorted in a usable manner
     */
    protected abstract List<T> computeLoginComboValues();

    @Override
    public void registerScreen(AbstractReturnScreen<T> screen) {
        String screenTitle = screen.getScreenTitle();
        this.screenAliasMap.put(screenTitle, screen);
        this.mainPanel.add(screenTitle, screen);
    }
}
