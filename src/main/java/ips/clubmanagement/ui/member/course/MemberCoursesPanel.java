package ips.clubmanagement.ui.member.course;

import ips.clubmanagement.model.entity.Member;
import ips.clubmanagement.model.entity.MemberCourseStatus;
import ips.clubmanagement.model.entity.Course;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.service.course.CourseService.MemberCourse;
import ips.clubmanagement.model.service.course.CourseService;
import ips.clubmanagement.model.service.course.CourseService.PendingAssignment;
import ips.clubmanagement.ui.contract.AbstractTerminalScreen;
import ips.clubmanagement.ui.member.MemberPanel;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public class MemberCoursesPanel extends AbstractTerminalScreen<Member> {

    private final JButton refresh = new JButton("Actualizar pantalla");

    private JPanel centerPanel;
    private JTable availableTable;
    private JTable enrolledTable;
    private JComboBox<String> sportFilter;
    private JComboBox<String> dayFilter;
    private Member currentMember;

    private final List<MemberCourse> courses = new ArrayList<>();
    private final List<MemberCourse> availableCourses = new ArrayList<>();
    private final List<MemberCourse> enrolledCourses = new ArrayList<>();

    public MemberCoursesPanel(MemberPanel parent) {
        super(parent);

        refresh.addActionListener(event -> {
            if (loadCourses()) {
                showPendingAssignments();
            }
        });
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
        centerPanel.setBorder(
                BorderFactory.createEmptyBorder(20, 20, 20, 20)
        );

        JPanel header = new JPanel(new BorderLayout(0, 10));
        header.add(createFiltersPanel(), BorderLayout.CENTER);
        centerPanel.add(header, BorderLayout.NORTH);

        JPanel lists = new JPanel(new GridLayout(1, 2, 25, 0));

        lists.add(createAvailableCoursesPanel());
        lists.add(createEnrolledCoursesPanel());

        availableTable.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()
                    && availableTable.getSelectedRow() >= 0) {
                enrolledTable.clearSelection();
            }
        });

        enrolledTable.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()
                    && enrolledTable.getSelectedRow() >= 0) {
                availableTable.clearSelection();
            }
        });

        centerPanel.add(lists, BorderLayout.CENTER);

        return centerPanel;
    }

    private JPanel createFiltersPanel() {

        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        panel.setBorder(BorderFactory.createTitledBorder("Filtros"));

        sportFilter = new JComboBox<>(new String[]{"Todos"});

        dayFilter = new JComboBox<>(new String[]{
                "Todos", "Lunes", "Martes", "Miércoles",
                "Jueves", "Viernes", "Sábado", "Domingo"
        });

        JButton filter = new JButton("Filtrar");
        filter.addActionListener(event -> showCourses());

        panel.add(new JLabel("Deporte:"));
        panel.add(sportFilter);

        panel.add(new JLabel("Día:"));
        panel.add(dayFilter);

        panel.add(filter);

        // El boton pertenece a esta pantalla y no al menu padre.
        panel.add(refresh);

        return panel;
    }

    private JPanel createAvailableCoursesPanel() {

        JPanel panel = createListPanel(
                "Cursillos disponibles y en curso"
        );

        JTable table = createTable(
                new String[]{"Cursillo", "Horario"}
        );

        availableTable = table;

        JScrollPane scroll = new JScrollPane(table);
        scroll.getVerticalScrollBar().setUnitIncrement(48);

        panel.add(scroll, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));

        JButton enroll = new JButton("Solicitar inscripción");
        enroll.setEnabled(false);

        table.getSelectionModel().addListSelectionListener(event ->
                enroll.setEnabled(table.getSelectedRow() >= 0)
        );

        enroll.addActionListener(event -> enrollSelectedCourse());

        actions.add(enroll);
        actions.add(createMoreInfoButton(table, false));

        panel.add(actions, BorderLayout.SOUTH);

        return panel;
    }

    private JPanel createEnrolledCoursesPanel() {

        JPanel panel = createListPanel(
                "Mis cursillos y lista de espera"
        );

        JTable table = createTable(
                new String[]{
                        "Cursillo",
                        "Horario",
                        "Estado de inscripción"
                }
        );

        enrolledTable = table;

        JScrollPane scroll = new JScrollPane(table);
        scroll.getVerticalScrollBar().setUnitIncrement(48);

        panel.add(scroll, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));

        JButton remove = new JButton(
                "Darse de baja / salir de la lista de espera"
        );

        remove.setEnabled(false);

        table.getSelectionModel().addListSelectionListener(event -> {

            int row = table.getSelectedRow();

            remove.setEnabled(row >= 0);

            if (row < 0) {
                remove.setText(
                        "Darse de baja / salir de la lista de espera"
                );
            } else if ("En lista de espera".equals(
                    table.getValueAt(row, 2))) {
                remove.setText("Salir de la lista de espera");
            } else {
                remove.setText("Darse de baja");
            }
        });

        remove.addActionListener(event -> {

            int row = table.getSelectedRow();

            if (row >= 0) {
                removeFromCourse(
                        enrolledCourses.get(
                                table.convertRowIndexToModel(row)
                        )
                );
            }
        });

        actions.add(remove);
        actions.add(createMoreInfoButton(table, true));

        panel.add(actions, BorderLayout.SOUTH);

        return panel;
    }

    private JButton createMoreInfoButton(
            JTable table, boolean hasStatus) {

        JButton button = new JButton("Más información del cursillo");
        button.setEnabled(false);

        table.getSelectionModel().addListSelectionListener(event ->
                button.setEnabled(table.getSelectedRow() >= 0)
        );

        button.addActionListener(
                event -> showCourseDetails(table, hasStatus)
        );

        addDetailsDoubleClick(table, hasStatus);

        return button;
    }

    private void addDetailsDoubleClick(
            JTable table, boolean hasStatus) {

        table.addMouseListener(new MouseAdapter() {

            @Override
            public void mouseClicked(MouseEvent event) {

                if (event.getClickCount() == 2
                        && table.rowAtPoint(event.getPoint()) >= 0) {

                    showCourseDetails(table, hasStatus);
                }
            }
        });
    }

    private void showCourseDetails(
            JTable table, boolean hasStatus) {

        int row = table.getSelectedRow();

        if (row < 0) {
            return;
        }

        MemberCourse entry = (
                hasStatus ? enrolledCourses : availableCourses
        ).get(table.convertRowIndexToModel(row));

        JPanel details = createDetailsPanel(entry);

        if (hasStatus) {

            String status = String.valueOf(
                    table.getValueAt(row, 2)
            );

            details.add(new JLabel("Estado de inscripción:"));
            details.add(new JLabel(status));

            if ("En lista de espera".equalsIgnoreCase(status)) {

                details.add(new JLabel("Posición en lista de espera:"));

                details.add(new JLabel(
                        String.valueOf(entry.waitingPosition())
                ));
            }
        }

        JOptionPane.showMessageDialog(
                centerPanel,
                details,
                "Información del cursillo",
                JOptionPane.PLAIN_MESSAGE
        );
    }

    private JPanel createDetailsPanel(MemberCourse entry) {

        Course course = entry.course();

        JPanel details = new JPanel(new GridLayout(0, 2, 10, 6));

        for (String[] field : new String[][]{
                {"Cursillo:", course.getName()},
                {"Horario:", schedule(course)},
                {"Deporte:", course.getSport()},
                {"Instalación:", course.getFacility().getName()},
                {"Plazas libres:", String.valueOf(entry.availablePlaces())},
                {"Entrenador:", course.getTrainer().getName()},
                {"Inicio:", course.getStartDate().toString()},
                {"Fin:", course.getEndDate().toString()},
                {"Días:", days(course)},
                {
                        "Descripción:",
                        course.getDescription() == null
                                ? "—"
                                : course.getDescription()
                }
        }) {
            details.add(new JLabel(field[0]));
            details.add(new JLabel(field[1]));
        }

        return details;
    }

    @Override
    public void onShow(Member member) {

        // Inicializar primero los componentes de la pantalla.
        getCenterPanel();

        currentMember = member;

        if (loadCourses()) {
            showPendingAssignments();
        }
    }

    private void showPendingAssignments() {

        try {

            CourseService service =
                    Factories.service.createCourseService();

            for (PendingAssignment assignment :
                    service.findPendingAssignments(currentMember.getId())) {

                JOptionPane.showMessageDialog(
                        centerPanel,
                        "Se te ha asignado una plaza en el cursillo "
                                + assignment.courseName() + ".",
                        "Plaza asignada",
                        JOptionPane.INFORMATION_MESSAGE
                );

                service.acknowledgeAssignment(
                        currentMember.getId(),
                        assignment.id()
                );
            }

        } catch (RuntimeException e) {

            JOptionPane.showMessageDialog(
                    centerPanel,
                    e.getMessage(),
                    "Error al consultar los avisos",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private boolean loadCourses() {

        try {

            List<MemberCourse> result =
                    Factories.service.createCourseService()
                            .findCoursesForMember(currentMember.getId());

            courses.clear();
            courses.addAll(result);

            String selectedSport =
                    (String) sportFilter.getSelectedItem();

            sportFilter.removeAllItems();
            sportFilter.addItem("Todos");

            courses.stream()
                    .map(entry -> entry.course().getSport())
                    .distinct()
                    .sorted()
                    .forEach(sportFilter::addItem);

            sportFilter.setSelectedItem(selectedSport);

            if (sportFilter.getSelectedIndex() < 0) {
                sportFilter.setSelectedIndex(0);
            }

            showCourses();

            return true;

        } catch (RuntimeException e) {

            courses.clear();
            showCourses();

            JOptionPane.showMessageDialog(
                    centerPanel,
                    e.getMessage(),
                    "Error al consultar cursillos",
                    JOptionPane.ERROR_MESSAGE
            );

            return false;
        }
    }

    private void showCourses() {

        availableCourses.clear();
        enrolledCourses.clear();

        DefaultTableModel availableModel =
                (DefaultTableModel) availableTable.getModel();

        DefaultTableModel enrolledModel =
                (DefaultTableModel) enrolledTable.getModel();

        availableModel.setRowCount(0);
        enrolledModel.setRowCount(0);

        String sport = (String) sportFilter.getSelectedItem();
        int day = dayFilter.getSelectedIndex();

        for (MemberCourse entry : courses) {

            Course course = entry.course();

            if (course.getEndDate().isBefore(LocalDate.now())) {
                continue;
            }

            if (sport != null
                    && !"Todos".equals(sport)
                    && !sport.equals(course.getSport())) {
                continue;
            }

            if (day > 0
                    && !course.getDaysOfWeek().contains(
                    DayOfWeek.of(day))) {
                continue;
            }

            if (entry.status() == MemberCourseStatus.NOT_ENROLLED) {

                availableCourses.add(entry);

                availableModel.addRow(new Object[]{
                        course.getName(),
                        schedule(course)
                });

            } else {

                enrolledCourses.add(entry);

                String status =
                        entry.status() == MemberCourseStatus.ENROLLED
                                ? "Inscrito"
                                : "En lista de espera";

                enrolledModel.addRow(new Object[]{
                        course.getName(),
                        schedule(course),
                        status
                });
            }
        }
    }

    private void enrollSelectedCourse() {

        int row = availableTable.getSelectedRow();

        if (row < 0) {
            return;
        }

        MemberCourse entry = availableCourses.get(
                availableTable.convertRowIndexToModel(row)
        );

        try {

            Factories.service.createCourseService()
                    .addMemberToCourse(
                            entry.course().getId(),
                            currentMember.getId()
                    );

            if (!loadCourses()) {

                JOptionPane.showMessageDialog(
                        centerPanel,
                        "La solicitud se ha procesado, pero no se ha podido "
                                + "consultar su estado.",
                        "Solicitud de inscripción",
                        JOptionPane.INFORMATION_MESSAGE
                );

                return;
            }

            MemberCourse updated = courses.stream()
                    .filter(course ->
                            course.course().getId()
                                    .equals(entry.course().getId())
                    )
                    .findFirst()
                    .orElse(null);

            String message = updated == null
                    ? "La solicitud se ha procesado, pero no se ha podido "
                    + "consultar su estado."
                    : updated.status() == MemberCourseStatus.WAITING
                    ? "Te has incorporado a la lista de espera. Posición: "
                    + updated.waitingPosition()
                    : updated.status() == MemberCourseStatus.ENROLLED
                    ? "Tu inscripción se ha confirmado."
                    : "La solicitud se ha procesado, pero no se ha podido "
                    + "confirmar su estado.";

            JOptionPane.showMessageDialog(
                    centerPanel,
                    message,
                    "Solicitud de inscripción",
                    JOptionPane.INFORMATION_MESSAGE
            );

        } catch (RuntimeException e) {

            JOptionPane.showMessageDialog(
                    centerPanel,
                    e.getMessage(),
                    "Error al solicitar la inscripción",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private boolean removeFromCourse(MemberCourse entry) {

        try {

            Factories.service.createCourseService()
                    .removeMemberFromCourse(
                            entry.course().getId(),
                            currentMember.getId()
                    );

            loadCourses();

            String message =
                    entry.status() == MemberCourseStatus.WAITING
                            ? "Has salido de la lista de espera."
                            : "Te has dado de baja del cursillo.";

            JOptionPane.showMessageDialog(
                    centerPanel,
                    message,
                    "Baja del cursillo",
                    JOptionPane.INFORMATION_MESSAGE
            );

            return true;

        } catch (RuntimeException e) {

            JOptionPane.showMessageDialog(
                    centerPanel,
                    e.getMessage(),
                    "Error al darse de baja",
                    JOptionPane.ERROR_MESSAGE
            );

            return false;
        }
    }

    private String schedule(Course course) {

        return days(course) + " "
                + course.getStartTime()
                + " - "
                + course.getEndTime();
    }

    private String days(Course course) {

        return course.getDaysOfWeek()
                .stream()
                .sorted()
                .map(day -> day.getDisplayName(
                        TextStyle.FULL,
                        Locale.forLanguageTag("es-ES")
                ))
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
        table.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION
        );

        return table;
    }
}
