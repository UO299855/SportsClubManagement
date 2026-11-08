package ips.clubmanagement.ui.admin.employee;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.service.employee.EmployeeService;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Role;
import ips.clubmanagement.ui.contract.AbstractTerminalScreen;
import ips.clubmanagement.ui.contract.HostPanel;
import ips.clubmanagement.ui.util.ComboUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;

public class DeleteEmployeePanel extends AbstractTerminalScreen<Employee> {

    private JPanel centerPanel;
    private final JComboBox<Employee> employeeComboBox = new JComboBox<>();
    private final JTextField nameField = new JTextField(25);
    private final JTextField roleField = new JTextField(25);
    private final JTextField statusField = new JTextField(25);
    private final JButton deleteButton = new JButton("Eliminar empleado");
    private final EmployeeService employeeService = Factories.service.createEmployeeService();

    public DeleteEmployeePanel(HostPanel<Employee> parent) {
        super(parent);
        initializePanel(parent);
    }

    private void initializePanel(HostPanel<Employee> parent) {
        JPanel panel = getCenterPanel();
        panel.setLayout(new BorderLayout(10, 20));
        panel.setBorder(new EmptyBorder(20, 20, 20, 20));

        JPanel selector = new JPanel(new FlowLayout(FlowLayout.LEFT));
        selector.add(new JLabel("Empleado:"));
        employeeComboBox.setPreferredSize(new Dimension(320, 28));
        ComboUtil.setComboBoxDisplay(employeeComboBox,
                employee -> employee.getName() + " (id: " + employee.getId() + ")");
        selector.add(employeeComboBox);
        panel.add(selector, BorderLayout.NORTH);

        JPanel details = new JPanel(new GridLayout(0, 2, 10, 10));
        details.setBorder(BorderFactory.createTitledBorder("Datos del empleado"));
        addDetail(details, "Nombre:", nameField);
        addDetail(details, "Rol:", roleField);
        addDetail(details, "Estado:", statusField);
        JPanel content = new JPanel(new BorderLayout(10, 20));
        content.add(details, BorderLayout.NORTH);
        panel.add(content, BorderLayout.CENTER);

        deleteButton.setEnabled(false);
        deleteButton.addActionListener(event -> deleteEmployee(parent));
        JButton cancelButton = new JButton("Cancelar");
        cancelButton.addActionListener(event -> parent.backToParent());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(cancelButton);
        buttons.add(deleteButton);
        panel.add(buttons, BorderLayout.SOUTH);

        employeeComboBox.addActionListener(event -> showSelectedEmployee());
    }

    @Override
    public void onShow(Employee employee) {
        Window window = hostPanel.getParentWindow();
        if (window != null) window.setMinimumSize(new Dimension(1000, 430));
        setEmployees(List.of());
        try {
            setEmployees(employeeService.findAllEmployees());
        } catch (RuntimeException exception) {
            showError(exception.getMessage());
        }
    }

    private void deleteEmployee(HostPanel<Employee> parent) {
        Employee employee = (Employee) employeeComboBox.getSelectedItem();
        if (employee == null) return;
        int answer = confirmDeletion(employee);
        if (answer != JOptionPane.YES_OPTION) return;

        try {
            employeeService.deleteEmployee(employee);
        } catch (RuntimeException exception) {
            showError(exception.getMessage());
            return;
        }
        showSuccess();
        setEmployees(List.of());
        parent.backToParent();
    }

    protected int confirmDeletion(Employee employee) {
        return JOptionPane.showConfirmDialog(hostPanel.getParentWindow(),
                "¿Quieres desactivar a " + employee.getName() + "?",
                "Eliminar empleado", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
    }

    protected void showSuccess() {
        JOptionPane.showMessageDialog(hostPanel.getParentWindow(), "El empleado se ha desactivado correctamente.",
                "Empleado desactivado", JOptionPane.INFORMATION_MESSAGE);
    }

    protected void showError(String message) {
        JOptionPane.showMessageDialog(hostPanel.getParentWindow(), message, "Error", JOptionPane.ERROR_MESSAGE);
    }

    private void addDetail(JPanel panel, String label, JTextField field) {
        field.setEditable(false);
        panel.add(new JLabel(label));
        panel.add(field);
    }

    /** Supplies display data without loading or changing employees in this view. */
    public void setEmployees(List<Employee> employees) {
        ComboUtil.resetComboValues(employeeComboBox, employees.stream()
                .filter(employee -> employee.getRole() != Role.ADMIN).toList());
        employeeComboBox.setSelectedIndex(-1);
        showSelectedEmployee();
    }

    private void showSelectedEmployee() {
        Employee employee = (Employee) employeeComboBox.getSelectedItem();
        nameField.setText(employee == null ? "" : employee.getName());
        roleField.setText(employee == null ? "" : employee.getRole().name);
        statusField.setText(employee == null ? "" : employee.isActive() ? "Activo" : "Inactivo");
        deleteButton.setEnabled(employee != null && employee.isActive());
    }

    @Override
    public JPanel getCenterPanel() {
        if (centerPanel == null) {
            centerPanel = new JPanel();
        }
        return centerPanel;
    }

    @Override
    public String getScreenTitle() {
        return "Eliminar empleado";
    }
}
