package ips.clubmanagement.ui.admin.employee;

import ips.clubmanagement.ui.contract.AbstractReturnScreen;
import ips.clubmanagement.ui.contract.ParentScreen;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.ui.util.ComboUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;

public class DeleteEmployeePanel extends AbstractReturnScreen {

    private JPanel centerPanel;
    private final JComboBox<Employee> employeeComboBox = new JComboBox<>();
    private final JTextField nameField = new JTextField(25);
    private final JTextField roleField = new JTextField(25);
    private final JTextField statusField = new JTextField(25);

    public DeleteEmployeePanel(ParentScreen parent) {
        super(parent);
        initializePanel(parent);
    }

    private void initializePanel(ParentScreen parent) {
        JPanel panel = getCenterPanel();
        panel.setLayout(new BorderLayout(10, 20));
        panel.setBorder(new EmptyBorder(20, 20, 20, 20));

        JPanel selector = new JPanel(new FlowLayout(FlowLayout.LEFT));
        selector.add(new JLabel("Empleado:"));
        employeeComboBox.setPreferredSize(new Dimension(320, 28));
        ComboUtil.setComboBoxDisplay(employeeComboBox,
                employee -> employee.getName() + " (" + employee.getId() + ")");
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

        JButton deleteButton = new JButton("Eliminar empleado");
        deleteButton.setEnabled(false);
        deleteButton.setToolTipText("La operación de desactivación está pendiente de implementar");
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
        Window window = SwingUtilities.getWindowAncestor(this);
        window.setMinimumSize(new Dimension(1000, 430));
    }

    private void addDetail(JPanel panel, String label, JTextField field) {
        field.setEditable(false);
        panel.add(new JLabel(label));
        panel.add(field);
    }

    /** Supplies display data without loading or changing employees in this view. */
    public void setEmployees(List<Employee> employees) {
        ComboUtil.resetComboValues(employeeComboBox, employees);
        employeeComboBox.setSelectedIndex(-1);
        showSelectedEmployee();
    }

    private void showSelectedEmployee() {
        Employee employee = (Employee) employeeComboBox.getSelectedItem();
        nameField.setText(employee == null ? "" : employee.getName());
        roleField.setText(employee == null ? "" : String.valueOf(employee.getRole()));
        statusField.setText(employee == null ? "" : employee.isActive() ? "Activo" : "Inactivo");
    }

    @Override
    protected JPanel getCenterPanel() {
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
