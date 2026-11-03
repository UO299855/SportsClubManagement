package ips.clubmanagement.ui;

import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.service.employee.EmployeeService;
import ips.clubmanagement.ui.admin.AdminPanel;
import ips.clubmanagement.ui.contract.AbstractReturnScreen;
import ips.clubmanagement.ui.contract.ChildScreen;
import ips.clubmanagement.ui.contract.ParentScreen;
import ips.clubmanagement.ui.employee.EmployeePanel;
import ips.clubmanagement.ui.member.MemberPanel;
import ips.clubmanagement.ui.util.ComboUtil;
import ips.clubmanagement.ui.util.PanelUtil;
import ips.clubmanagement.factory.Factories;

import javax.swing.*;
import java.awt.*;
import java.text.Collator;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;


public class ClubManagementWindow extends JFrame implements ParentScreen {

    private final static String LOGIN_SCREEN_NAME = "LOGIN";
    public static final Dimension DEFAULT_MIN_SIZE = new Dimension(1100,600);

    private final JPanel mainPanel;
    private final CardLayout cardLayout;
    private final EmployeeService employeeService = Factories.service.createEmployeeService();
    private JComboBox<Employee> employeeCombo;
    private final  Map<String, ChildScreen> screenAliasMap = new HashMap<>();
    private Employee selectedEmployee;
    private JButton loginButton;

    public ClubManagementWindow() {
        this.setMinimumSize(DEFAULT_MIN_SIZE);
        this.setLocationRelativeTo(null);
        this.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        this.setTitle("Gestión de instalaciones deportivas");

        this.cardLayout = new CardLayout();
        mainPanel = new JPanel(this.cardLayout);
        this.add(mainPanel);

        mainPanel.add(this.getLoginPanel(), LOGIN_SCREEN_NAME);

        // Add the admin and employee panels
        this.registerScreen(new AdminPanel(this));
        this.registerScreen(new EmployeePanel(this));
        this.registerScreen(new MemberPanel(this));

        // Ensures that the login screen is the first screen we see
        backToParent();
    }

    Employee getSelectedEmployee() {
        return this.selectedEmployee;
    }


    private JPanel getLoginPanel() {
        // Main container
        JPanel loginWrapper = new JPanel(new GridBagLayout());
        JPanel mainPanel = PanelUtil.panelBoxY();

        // Title and instructions
        JLabel titleLabel = new JLabel("Iniciar Sesión");
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 20));
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel subtitleLabel = new JLabel("Seleccione un perfil de empleado para acceder");
        subtitleLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        subtitleLabel.setForeground(new Color(110, 118, 129));
        subtitleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Combo and button setup
        JComboBox<Employee> combo = getLoginCombo();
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

    private JComboBox<Employee> getLoginCombo() {
        if(this.employeeCombo != null) return this.employeeCombo;
        this.employeeCombo = new JComboBox<>();
        ComboUtil.setComboBoxDisplay(employeeCombo, (employee ->
                String.format("%s (%s)", employee.getName(), employee.getRole().name)
        ));
        employeeCombo.addActionListener((event) -> {
            getLoginButton().setEnabled(true);
        });
        return employeeCombo;
    }

    private JButton getLoginButton() {
        if (this.loginButton != null) return this.loginButton;

        this.loginButton = new JButton("Iniciar sesión");
        this.loginButton.setEnabled(false);
        loginButton.addActionListener((event) -> {
            Employee employee = (Employee) this.getLoginCombo().getSelectedItem();
            if(employee != null) {
                this.selectedEmployee = employee;
                String screenToShow = switch (selectedEmployee.getRole()) {
                    case ADMIN -> AdminPanel.SCREEN_NAME;
                    case EMPLOYEE, TRAINER -> EmployeePanel.SCREEN_NAME;
                    default -> LOGIN_SCREEN_NAME;
                };
                // TODO delete
                screenToShow = MemberPanel.SCREEN_NAME;
                switchScreen(screenToShow);
            }
        });
        return loginButton;
    }

    /**
     * Switches the screen to the specified screen
     * If it has an onShow event, it will be executed for the current employee
     * @param screenName Name of the screen to show
     */
    public void switchScreen(String screenName) {
        ChildScreen nextScreen = this.screenAliasMap.get(screenName);
        if (nextScreen != null) {
            nextScreen.onShow(this.selectedEmployee);
            this.cardLayout.show(this.mainPanel, screenName);
        }
    }

    @Override
    public void backToParent() {
        getLoginCombo().setEnabled(false);
        getLoginButton().setEnabled(false);
        this.cardLayout.show(this.mainPanel, LOGIN_SCREEN_NAME);
        Collator collator = Collator.getInstance(Locale.forLanguageTag("es-ES"));
        ComboUtil.resetComboValues(getLoginCombo(),
            this.employeeService.findAllEmployees()
                    .stream()
                    .sorted((a, b) -> {
                        int byRole = a.getRole().compareTo(b.getRole());
                        return byRole != 0 ? byRole : collator.compare(a.getName(), b.getName());
                    })
                    .toList()
        );
        getLoginCombo().setEnabled(true);
        this.cardLayout.show(this.mainPanel, LOGIN_SCREEN_NAME);
    }

    @Override
    public void registerScreen(AbstractReturnScreen screen) {
        String screenTitle = screen.getScreenTitle();
        this.screenAliasMap.put(screenTitle, screen);
        this.mainPanel.add(screenTitle, screen);
    }
}
