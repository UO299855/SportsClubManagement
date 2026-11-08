package ips.clubmanagement.ui.member.course;

import ips.clubmanagement.model.entity.Member;
import ips.clubmanagement.model.entity.MemberCourseStatus;
import ips.clubmanagement.model.entity.Course;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.service.course.CourseService.MemberCourse;
import ips.clubmanagement.ui.contract.AbstractTerminalScreen;
import ips.clubmanagement.ui.member.MemberPanel;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public class MemberCoursesPanel extends AbstractTerminalScreen<Member> {
    private JPanel centerPanel;
    private JTable availableTable;
    private JTable enrolledTable;
    private final List<MemberCourse> availableCourses = new ArrayList<>();
    private final List<MemberCourse> enrolledCourses = new ArrayList<>();

    public MemberCoursesPanel(MemberPanel parent) {
        super(parent);
    }

    @Override
    public String getScreenTitle() {
        return "Consultar cursillos";
    }

    @Override
    public JPanel getCenterPanel() {
        if (centerPanel != null) {
            return centerPanel;
        }
        centerPanel = new JPanel(new BorderLayout(10, 15));
        centerPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        JPanel header = new JPanel(new BorderLayout(0, 10));
        header.add(new JLabel("Las acciones de inscripción y los filtros aún no están disponibles."),
                BorderLayout.NORTH);
        header.add(createFiltersPanel(), BorderLayout.CENTER);
        centerPanel.add(header, BorderLayout.NORTH);
        JPanel lists = new JPanel(new GridLayout(1, 2, 25, 0));
        lists.add(createAvailableCoursesPanel());
        lists.add(createEnrolledCoursesPanel());
        availableTable.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting() && availableTable.getSelectedRow() >= 0) {
                enrolledTable.clearSelection();
            }
        });
        enrolledTable.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting() && enrolledTable.getSelectedRow() >= 0) {
                availableTable.clearSelection();
            }
        });
        centerPanel.add(lists, BorderLayout.CENTER);
        JPanel detailsActions = new JPanel(new FlowLayout(FlowLayout.CENTER));
        detailsActions.add(createMoreInfoButton());
        centerPanel.add(detailsActions, BorderLayout.SOUTH);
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
        availableTable = table;
        panel.add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        actions.add(createDisabledButton("Solicitar inscripción"));
        panel.add(actions, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel createEnrolledCoursesPanel() {
        JPanel panel = createListPanel("Mis cursillos y lista de espera");
        JTable table = createTable(new String[]{"Cursillo", "Horario", "Estado de inscripción"});
        enrolledTable = table;
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        actions.add(createDisabledButton("Darse de baja"));
        panel.add(actions, BorderLayout.SOUTH);
        return panel;
    }

    private JButton createMoreInfoButton() {
        JButton button = new JButton("Más información del cursillo");
        button.setEnabled(false);
        availableTable.getSelectionModel().addListSelectionListener(event ->
                button.setEnabled(availableTable.getSelectedRow() >= 0 || enrolledTable.getSelectedRow() >= 0));
        enrolledTable.getSelectionModel().addListSelectionListener(event ->
                button.setEnabled(availableTable.getSelectedRow() >= 0 || enrolledTable.getSelectedRow() >= 0));
        button.addActionListener(event -> {
            if (availableTable.getSelectedRow() >= 0) {
                showCourseDetails(availableTable, false);
            } else {
                showCourseDetails(enrolledTable, true);
            }
        });
        addDetailsDoubleClick(availableTable, false);
        addDetailsDoubleClick(enrolledTable, true);
        return button;
    }

    private void addDetailsDoubleClick(JTable table, boolean hasStatus) {
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                if (event.getClickCount() == 2 && table.rowAtPoint(event.getPoint()) >= 0) {
                    showCourseDetails(table, hasStatus);
                }
            }
        });
    }

    private void showCourseDetails(JTable table, boolean hasStatus) {
        int row = table.getSelectedRow();
        if (row < 0) {
            return;
        }
        MemberCourse entry = (hasStatus ? enrolledCourses : availableCourses).get(table.convertRowIndexToModel(row));
        JPanel details = createDetailsPanel(entry);
        if (hasStatus) {
            String status = String.valueOf(table.getValueAt(row, 2));
            details.add(new JLabel("Estado de inscripción:"));
            details.add(new JLabel(status));
            if ("En lista de espera".equalsIgnoreCase(status)) {
                details.add(new JLabel("Posición en lista de espera:"));
                details.add(new JLabel(String.valueOf(entry.waitingPosition())));
                details.add(createDisabledButton("Salir de la lista de espera"));
            }
        }
        JOptionPane.showMessageDialog(centerPanel, details, "Información del cursillo",
                JOptionPane.PLAIN_MESSAGE);
    }

    private JPanel createDetailsPanel(MemberCourse entry) {
        Course course = entry.course();
        JPanel details = new JPanel(new GridLayout(0, 2, 10, 6));
        for (String[] field : new String[][]{
                {"Cursillo:", course.getName()}, {"Horario:", schedule(course)}, {"Deporte:", course.getSport()},
                {"Instalación:", course.getFacility().getName()}, {"Plazas libres:", String.valueOf(entry.availablePlaces())},
                {"Entrenador:", course.getTrainer().getName()}, {"Inicio:", course.getStartDate().toString()},
                {"Fin:", course.getEndDate().toString()}, {"Días:", days(course)},
                {"Descripción:", course.getDescription() == null ? "—" : course.getDescription()}
        }) {
            details.add(new JLabel(field[0]));
            details.add(new JLabel(field[1]));
        }
        return details;
    }

    @Override
    public void onShow(Member member) {
        getCenterPanel();
        availableCourses.clear();
        enrolledCourses.clear();
        DefaultTableModel availableModel = (DefaultTableModel) availableTable.getModel();
        DefaultTableModel enrolledModel = (DefaultTableModel) enrolledTable.getModel();
        availableModel.setRowCount(0);
        enrolledModel.setRowCount(0);
        try {
            for (MemberCourse entry : Factories.service.createCourseService().findCoursesForMember(member.getId())) {
                Course course = entry.course();
                if (entry.status() == MemberCourseStatus.NOT_ENROLLED) {
                    availableCourses.add(entry);
                    availableModel.addRow(new Object[]{course.getName(), schedule(course)});
                } else {
                    enrolledCourses.add(entry);
                    String status = entry.status() == MemberCourseStatus.ENROLLED ? "Inscrito" : "En lista de espera";
                    enrolledModel.addRow(new Object[]{course.getName(), schedule(course), status});
                }
            }
        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(centerPanel, e.getMessage(), "Error al consultar cursillos", JOptionPane.ERROR_MESSAGE);
        }
    }

    private String schedule(Course course) {
        return days(course) + " " + course.getStartTime() + " - " + course.getEndTime();
    }

    private String days(Course course) {
        return course.getDaysOfWeek().stream().sorted()
                .map(day -> day.getDisplayName(TextStyle.FULL, Locale.forLanguageTag("es-ES")))
                .collect(Collectors.joining(", "));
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
