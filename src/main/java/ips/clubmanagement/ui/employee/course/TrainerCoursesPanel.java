package ips.clubmanagement.ui.employee.course;

import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Role;
import ips.clubmanagement.ui.contract.AbstractReturnScreen;
import ips.clubmanagement.ui.employee.EmployeePanel;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.GridLayout;

public class TrainerCoursesPanel extends AbstractReturnScreen<Employee> {
    private JPanel centerPanel;

    public TrainerCoursesPanel(EmployeePanel parent) {
        super(parent, true);
        initCenterPanel();
    }

    @Override
    public String getScreenTitle() {
        return "Consultar cursillos";
    }

    @Override
    public boolean isAvailable(Employee employee) {
        return employee != null && employee.getRole() == Role.TRAINER;
    }

    @Override
    protected JPanel getCenterPanel() {
        if (centerPanel != null) {
            return centerPanel;
        }
        centerPanel = new JPanel(new BorderLayout(10, 15));
        centerPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        centerPanel.add(new JLabel("Vista preliminar: la consulta de datos y las acciones aún no están disponibles."),
                BorderLayout.NORTH);
        JPanel lists = new JPanel(new GridLayout(1, 2, 25, 0));
        lists.add(createAssignedCoursesPanel());
        lists.add(createStudentsPanel());
        centerPanel.add(lists, BorderLayout.CENTER);
        return centerPanel;
    }

    private JPanel createAssignedCoursesPanel() {
        JPanel panel = createListPanel("Cursillos asignados");
        JTable table = createTable(new String[]{"Cursillo"});
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        table.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                updateTrainerDetails(table);
            }
        });
        return panel;
    }

    private final JLabel trainerCourseName = new JLabel("Selecciona un cursillo");

    private JPanel createStudentsPanel() {
        JPanel panel = createListPanel("Información del cursillo");
        JPanel details = createDetailsPanel("—", "—");
        details.remove(0);
        details.remove(0);
        details.add(new JLabel("Cursillo:"), 0);
        details.add(trainerCourseName, 1);
        panel.add(details, BorderLayout.NORTH);
        JPanel students = createListPanel("Alumnos inscritos");
        students.add(new JScrollPane(createTable(new String[]{
                "N.º de socio", "Nombre", "Apellidos"
        })), BorderLayout.CENTER);
        panel.add(students, BorderLayout.CENTER);
        return panel;
    }

    private void updateTrainerDetails(JTable table) {
        int row = table.getSelectedRow();
        trainerCourseName.setText(row < 0 ? "Selecciona un cursillo"
                : String.valueOf(table.getValueAt(row, 0)));
    }

    private JPanel createDetailsPanel(String name, String schedule) {
        JPanel details = new JPanel(new GridLayout(0, 2, 10, 6));
        for (String[] field : new String[][]{
                {"Cursillo:", name}, {"Horario:", schedule}, {"Deporte:", "—"},
                {"Instalación:", "—"}, {"Plazas libres:", "—"}, {"Entrenador:", "—"},
                {"Inicio:", "—"}, {"Fin:", "—"}, {"Días:", "—"}, {"Descripción:", "—"}
        }) {
            details.add(new JLabel(field[0]));
            details.add(new JLabel(field[1]));
        }
        return details;
    }

    private JPanel createListPanel(String title) {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder(title),
                BorderFactory.createEmptyBorder(10, 10, 10, 10)
        ));
        return panel;
    }

    private JTable createTable(String[] columns) {
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable table = new JTable(model);
        table.setRowHeight(28);
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        return table;
    }
}
