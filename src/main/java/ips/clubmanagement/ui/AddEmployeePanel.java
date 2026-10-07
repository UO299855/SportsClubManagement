package ips.clubmanagement.ui;

import ips.clubmanagement.model.entity.Role;
import ips.clubmanagement.model.entity.Team;
import ips.clubmanagement.model.service.EmployeeService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;

public class AddEmployeePanel extends JPanel {

    private final EmployeeService employeeService;
    private final Runnable returnToAdmin;

    private final JTextField nameField = new JTextField(20);
    private final JComboBox<Role> roleComboBox =
            new JComboBox<>(Role.values());
    private final JCheckBox activeCheckBox =
            new JCheckBox("Empleado activo", true);
    private final JSpinner vacationDaysSpinner =
            new JSpinner(new SpinnerNumberModel(22, 0, 365, 1));
    private final JSpinner personalLeaveDaysSpinner =
            new JSpinner(new SpinnerNumberModel(11, 0, 365, 1));
    private final JComboBox<Team> teamComboBox;

    private final JButton acceptButton = new JButton("Aceptar");
    private final JButton backButton = new JButton("Volver");




    public AddEmployeePanel(EmployeeService employeeService,
                            List<Team> teams,
                            Runnable returnToAdmin) {
        this.employeeService = employeeService;
        this.returnToAdmin = returnToAdmin;
        this.teamComboBox = new JComboBox<>();

        configureTeamComboBox(teams);
        initializePanel();
    }

    private void initializePanel() {
        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(20, 20, 20, 20));

        JLabel titleLabel = new JLabel(
                "Añadir empleado",
                SwingConstants.CENTER
        );
        titleLabel.setFont(titleLabel.getFont().deriveFont(
                Font.BOLD,
                20f
        ));

        add(titleLabel, BorderLayout.NORTH);
        add(createFormPanel(), BorderLayout.CENTER);
        add(createButtonPanel(), BorderLayout.SOUTH);

        acceptButton.addActionListener(event -> addEmployee());
        backButton.addActionListener(event -> goBack());
    }

    private JPanel createFormPanel() {
        JPanel formPanel = new JPanel(new GridBagLayout());
        GridBagConstraints constraints = new GridBagConstraints();

        constraints.insets = new Insets(5, 5, 5, 5);
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.anchor = GridBagConstraints.WEST;

        addFormRow(formPanel, constraints, 0, "Nombre:", nameField);
        addFormRow(formPanel, constraints, 1, "Rol:", roleComboBox);
        addFormRow(
                formPanel,
                constraints,
                2,
                "Días de vacaciones:",
                vacationDaysSpinner
        );
        addFormRow(
                formPanel,
                constraints,
                3,
                "Días de asuntos propios:",
                personalLeaveDaysSpinner
        );
        addFormRow(formPanel, constraints, 4, "Equipo:", teamComboBox);

        constraints.gridx = 1;
        constraints.gridy = 5;
        constraints.weightx = 1;
        formPanel.add(activeCheckBox, constraints);

        return formPanel;
    }

    private void addFormRow(JPanel panel,
                            GridBagConstraints constraints,
                            int row,
                            String label,
                            JComponent component) {
        constraints.gridy = row;

        constraints.gridx = 0;
        constraints.weightx = 0;
        panel.add(new JLabel(label), constraints);

        constraints.gridx = 1;
        constraints.weightx = 1;
        panel.add(component, constraints);
    }

    private JPanel createButtonPanel() {
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttonPanel.add(backButton);
        buttonPanel.add(acceptButton);
        return buttonPanel;
    }

    private void configureTeamComboBox(List<Team> teams) {
        teamComboBox.addItem(null);

        if (teams != null) {
            for (Team team : teams) {
                teamComboBox.addItem(team);
            }
        }

        teamComboBox.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(
                    JList<?> list,
                    Object value,
                    int index,
                    boolean isSelected,
                    boolean cellHasFocus) {

                super.getListCellRendererComponent(
                        list,
                        value,
                        index,
                        isSelected,
                        cellHasFocus
                );

                if (value == null) {
                    setText("Sin equipo");
                } else {
                    setText(((Team) value).getName());
                }

                return this;
            }
        });
    }

    private void addEmployee() {
        String name = nameField.getText().trim();

        if (name.isEmpty()) {
            showError("Debes introducir el nombre del empleado.");
            nameField.requestFocusInWindow();
            return;
        }

        EmployeeService.EmployeeDto dto = new EmployeeService.EmployeeDto();
        dto.id = null;
        dto.name = name;
        dto.role = (Role) roleComboBox.getSelectedItem();
        dto.active = activeCheckBox.isSelected();
        dto.vacationDays = (Integer) vacationDaysSpinner.getValue();
        dto.personalLeaveDays =
                (Integer) personalLeaveDaysSpinner.getValue();
        dto.team = (Team) teamComboBox.getSelectedItem();

        try {
            employeeService.AddEmployee(dto);

            JOptionPane.showMessageDialog(
                    this,
                    "El empleado se ha añadido correctamente.",
                    "Empleado añadido",
                    JOptionPane.INFORMATION_MESSAGE
            );

            clearForm();
            goBack();
        } catch (RuntimeException exception) {
            showError(
                    "No se pudo añadir el empleado: "
                            + exception.getMessage()
            );
        }
    }

    private void clearForm() {
        nameField.setText("");
        roleComboBox.setSelectedIndex(0);
        activeCheckBox.setSelected(true);
        vacationDaysSpinner.setValue(22);
        personalLeaveDaysSpinner.setValue(11);
        teamComboBox.setSelectedIndex(0);
    }

    private void goBack() {
        if (returnToAdmin != null) {
            returnToAdmin.run();
        }
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(
                this,
                message,
                "Error",
                JOptionPane.ERROR_MESSAGE
        );
    }
}
