package ips.clubmanagement.ui.member.course;

import ips.clubmanagement.model.entity.Member;
import ips.clubmanagement.ui.contract.AbstractReturnScreen;
import ips.clubmanagement.ui.member.MemberPanel;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

public class MemberCoursesPanel extends AbstractReturnScreen<Member> {
    private JPanel centerPanel;

    public MemberCoursesPanel(MemberPanel parent) {
        super(parent, true);
        initCenterPanel();
    }

    @Override
    public String getScreenTitle() {
        return "Consultar cursillos";
    }

    @Override
    protected JPanel getCenterPanel() {
        if (centerPanel != null) {
            return centerPanel;
        }
        centerPanel = new JPanel(new BorderLayout(10, 15));
        centerPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        JPanel header = new JPanel(new BorderLayout(0, 10));
        header.add(new JLabel("Vista preliminar: la consulta de datos y las acciones aún no están disponibles."),
                BorderLayout.NORTH);
        header.add(createFiltersPanel(), BorderLayout.CENTER);
        centerPanel.add(header, BorderLayout.NORTH);
        JPanel lists = new JPanel(new GridLayout(1, 2, 25, 0));
        lists.add(createAvailableCoursesPanel());
        lists.add(createEnrolledCoursesPanel());
        centerPanel.add(lists, BorderLayout.CENTER);
        return centerPanel;
    }

    private JPanel createFiltersPanel() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        panel.setBorder(BorderFactory.createTitledBorder("Filtros"));

        JComboBox<String> sport = new JComboBox<>(new String[]{"Todos"});
        sport.setEnabled(false);
        JComboBox<String> day = new JComboBox<>(new String[]{
                "Todos", "Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo"
        });
        day.setEnabled(false);
        JCheckBox enrolled = new JCheckBox("Solo cursillos en los que estoy apuntado");
        enrolled.setEnabled(false);

        panel.add(new JLabel("Deporte:"));
        panel.add(sport);
        panel.add(new JLabel("Día:"));
        panel.add(day);
        panel.add(enrolled);
        panel.add(createDisabledButton("Filtrar"));
        return panel;
    }

    private JPanel createAvailableCoursesPanel() {
        JPanel panel = createListPanel("Cursillos disponibles y en curso");
        JTable table = createTable(new String[]{"Cursillo", "Horario"});
        panel.add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        actions.add(createMoreInfoButton(table, false));
        actions.add(createDisabledButton("Solicitar inscripción"));
        panel.add(actions, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel createEnrolledCoursesPanel() {
        JPanel panel = createListPanel("Mis cursillos y lista de espera");
        JTable table = createTable(new String[]{"Cursillo", "Horario", "Estado de inscripción"});
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        actions.add(createMoreInfoButton(table, true));
        actions.add(createDisabledButton("Darse de baja"));
        panel.add(actions, BorderLayout.SOUTH);
        return panel;
    }

    private JButton createMoreInfoButton(JTable table, boolean hasStatus) {
        JButton button = new JButton("Más info");
        button.setEnabled(false);
        table.getSelectionModel().addListSelectionListener(event ->
                button.setEnabled(table.getSelectedRow() >= 0));
        button.addActionListener(event -> showCourseDetails(table, hasStatus));
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                if (event.getClickCount() == 2 && table.rowAtPoint(event.getPoint()) >= 0) {
                    showCourseDetails(table, hasStatus);
                }
            }
        });
        return button;
    }

    private void showCourseDetails(JTable table, boolean hasStatus) {
        int row = table.getSelectedRow();
        if (row < 0) {
            return;
        }
        JPanel details = createDetailsPanel(String.valueOf(table.getValueAt(row, 0)),
                String.valueOf(table.getValueAt(row, 1)));
        if (hasStatus) {
            String status = String.valueOf(table.getValueAt(row, 2));
            details.add(new JLabel("Estado de inscripción:"));
            details.add(new JLabel(status));
            if ("En lista de espera".equalsIgnoreCase(status)) {
                details.add(new JLabel("Lista de espera:"));
                details.add(new JLabel("—"));
                details.add(new JLabel("Posición en lista de espera:"));
                details.add(new JLabel("—"));
                details.add(createDisabledButton("Salir de la lista de espera"));
            }
        }
        JOptionPane.showMessageDialog(this, details, "Información del cursillo",
                JOptionPane.PLAIN_MESSAGE);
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

    private JButton createDisabledButton(String text) {
        JButton button = new JButton(text);
        button.setEnabled(false);
        return button;
    }
}
