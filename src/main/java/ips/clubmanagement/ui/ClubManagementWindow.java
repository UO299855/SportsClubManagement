package ips.clubmanagement.ui;

import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Role;
import ips.clubmanagement.model.service.EmployeeService;
import ips.clubmanagement.model.service.impl.ServiceFactoryImpl;
import ips.clubmanagement.ui.contract.AbstractReturnScreen;
import ips.clubmanagement.ui.contract.ChildScreen;
import ips.clubmanagement.ui.contract.ParentScreen;
import ips.clubmanagement.ui.util.ComboUtil;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


public class ClubManagementWindow extends JFrame implements ParentScreen {

    private final static String LOGIN_SCREEN_NAME = "LOGIN";

    private final JPanel mainPanel;
    private final CardLayout cardLayout;
    private EmployeeService employeeService;
    private JComboBox<Employee> employeeCombo;
    private final  Map<String, ChildScreen> screenAliasMap = new HashMap<>();
    private Employee selectedEmployee;
    private JButton loginButton;

    public ClubManagementWindow() {
        this.setMinimumSize(new Dimension(1000,400));
        this.setLocationRelativeTo(null);
        this.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        this.setTitle("Gestión de instalaciones deportivas");

        this.cardLayout = new CardLayout();
        mainPanel = new JPanel(this.cardLayout);
        this.add(mainPanel);

        mainPanel.add(this.getLoginPanel(), LOGIN_SCREEN_NAME);

        // Add the admin and employee panels
        this.registerScreen(new AdminPanel(this));
        this.registerScreen(new EmployeePanel(this));

        // Ensures that the login screen is the first screen we see
        backToParent();
    }

    Employee getSelectedEmployee() {
        return this.selectedEmployee;
    }


    private JPanel getLoginPanel() {
        JPanel loginPanel = new JPanel();
        loginPanel.setLayout(new BorderLayout());
        loginPanel.add(getLoginCombo(), BorderLayout.NORTH);

        loginPanel.add(getLoginButton(), BorderLayout.SOUTH);
        return loginPanel;
    }

    private JComboBox<Employee> getLoginCombo() {
        if(this.employeeCombo != null) return this.employeeCombo;

        this.employeeCombo = ComboUtil.comboFromValues(getAllEmployees());
        ComboUtil.setComboBoxDisplay(employeeCombo, (employee -> {
            return String.format("%s (%s)", employee.getName(), employee.getRole());
        }));
        employeeCombo.addActionListener((event) -> {
            getLoginButton().setEnabled(true);
        });

        return employeeCombo;
    }

    private List<Employee> getAllEmployees() {
        // return this.employeeService.findAllEmployees();

        // TODO delete this and uncomment the one before.
        //  This is for launching the app and seeing how it looks
        ArrayList<Employee> employees = new ArrayList<>();
        Employee employee1 = new Employee();
        employee1.setName("Marcos");
        employee1.setRole(Role.ADMIN);
        employees.add(employee1);
        Employee employee2 = new Employee();
        employee2.setName("Juan");
        employee2.setRole(Role.EMPLOYEE);
        employees.add(employee2);
        return employees;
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
                    case EMPLOYEE -> EmployeePanel.SCREEN_NAME;
                    default -> LOGIN_SCREEN_NAME;
                };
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
        ComboUtil.resetComboValues(getLoginCombo(),
                ServiceFactoryImpl
                    .getInstance()
                    .createEmployeeService()
                    .findAllEmployees()
        );
        // Ejecutar la consulta pesada a la BBDD en segundo plano
        new SwingWorker<List<Employee>, Void>() {
            @Override
            protected List<Employee> doInBackground() throws Exception {
                // HILO SECUNDARIO: La BBDD consulta aquí sin congelar Swing
                return ServiceFactoryImpl
                        .getInstance()
                        .createEmployeeService()
                        .findAllEmployees();
            }

            @Override
            protected void done() {
                try {
                    // HILO EDT: Se ejecuta de forma segura de vuelta en la UI
                    List<Employee> employees = get();
                    ComboUtil.resetComboValues(getLoginCombo(), employees);
                } catch (Exception e) {
                    JOptionPane.showMessageDialog(
                            ClubManagementWindow.this,
                            "Error al cargar los empleados: " + e.getMessage(),
                            "Error de Conexión",
                            JOptionPane.ERROR_MESSAGE
                    );
                } finally {
                    getLoginCombo().setEnabled(true);
                }
            }
        }.execute();
    }

    @Override
    public void registerScreen(AbstractReturnScreen screen) {
        String screenTitle = screen.getScreenTitle();
        this.screenAliasMap.put(screenTitle, screen);
        this.mainPanel.add(screenTitle, screen);
    }
}
