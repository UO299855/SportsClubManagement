package ips.clubmanagement.ui;

import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Role;
import ips.clubmanagement.model.entity.Schedule;
import ips.clubmanagement.model.entity.ShiftType;
import ips.clubmanagement.model.entity.Team;
import ips.clubmanagement.model.service.EmployeeService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class AddEmployeePanel extends JPanel {

    private static final LocalTime OPENING_TIME = LocalTime.of(9, 0);
    private static final LocalTime CLOSING_TIME = LocalTime.of(20, 0);
    private static final int WORKING_DAYS_PER_WEEK = 5;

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
    private final JComboBox<ShiftType> shiftTypeComboBox =
            new JComboBox<>(ShiftType.values());
    private final JSpinner startDateSpinner = new JSpinner(
            new SpinnerDateModel(new Date(), null, null, java.util.Calendar.DAY_OF_MONTH)
    );
    private final JSpinner endDateSpinner = new JSpinner(
            new SpinnerDateModel(
                    Date.from(LocalDate.now().plusDays(90)
                            .atStartOfDay(ZoneId.systemDefault()).toInstant()),
                    null,
                    null,
                    java.util.Calendar.DAY_OF_MONTH
            )
    );
    private final Map<DayOfWeek, JCheckBox> workingDayChecks =
            new EnumMap<>(DayOfWeek.class);
    private final Map<DayOfWeek, JComboBox<LocalTime>> startTimeComboBoxes =
            new EnumMap<>(DayOfWeek.class);

    private final JButton acceptButton = new JButton("Aceptar");
    private final JButton backButton = new JButton("Volver");




    public AddEmployeePanel(EmployeeService employeeService,
                            List<Team> teams,
                            Runnable returnToAdmin) {
        this.employeeService = employeeService;
        this.returnToAdmin = returnToAdmin;
        this.teamComboBox = new JComboBox<>();

        configureTeamComboBox(teams);
        configureShiftTypeComboBox();
        configureScheduleFields();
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
        shiftTypeComboBox.addActionListener(event -> updateAvailableStartTimes());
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
        addFormRow(formPanel, constraints, 5, "Tipo de jornada:", shiftTypeComboBox);
        addFormRow(formPanel, constraints, 6, "Inicio de vigencia:", startDateSpinner);
        addFormRow(formPanel, constraints, 7, "Fin de vigencia:", endDateSpinner);

        constraints.gridx = 1;
        constraints.gridy = 8;
        constraints.weightx = 1;
        formPanel.add(activeCheckBox, constraints);

        JPanel schedulePanel = createSchedulePanel();
        constraints.gridx = 0;
        constraints.gridy = 9;
        constraints.gridwidth = 2;
        constraints.weightx = 1;
        formPanel.add(schedulePanel, constraints);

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

    private void configureScheduleFields() {
        startDateSpinner.setEditor(new JSpinner.DateEditor(startDateSpinner, "dd/MM/yyyy"));
        endDateSpinner.setEditor(new JSpinner.DateEditor(endDateSpinner, "dd/MM/yyyy"));

        for (DayOfWeek day : DayOfWeek.values()) {
            if (day == DayOfWeek.SUNDAY) {
                continue;
            }

            JCheckBox workingDayCheck = new JCheckBox(dayName(day));
            JComboBox<LocalTime> startTimeComboBox = new JComboBox<>();

            workingDayChecks.put(day, workingDayCheck);
            startTimeComboBoxes.put(day, startTimeComboBox);

            workingDayCheck.addActionListener(event ->
                    startTimeComboBox.setEnabled(workingDayCheck.isSelected()));
        }

        selectDefaultWorkingDays();
        updateAvailableStartTimes();
    }

    private void configureShiftTypeComboBox() {
        shiftTypeComboBox.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(
                    JList<?> list,
                    Object value,
                    int index,
                    boolean isSelected,
                    boolean cellHasFocus) {

                super.getListCellRendererComponent(
                        list, value, index, isSelected, cellHasFocus);

                if (value == ShiftType.FULL_TIME) {
                    setText("Jornada completa (8 h/día - 40 h/semana)");
                } else if (value == ShiftType.HALF_TIME) {
                    setText("Jornada parcial (4 h/día - 20 h/semana)");
                }

                return this;
            }
        });
    }

    private JPanel createSchedulePanel() {
        JPanel panel = new JPanel(new GridLayout(0, 3, 8, 4));
        panel.setBorder(BorderFactory.createTitledBorder(
                "Horario semanal (un único tramo por día)"));

        panel.add(new JLabel("Día"));
        panel.add(new JLabel("Hora de entrada"));
        panel.add(new JLabel("Hora de salida"));

        for (DayOfWeek day : DayOfWeek.values()) {
            if (day == DayOfWeek.SUNDAY) {
                continue;
            }

            JCheckBox check = workingDayChecks.get(day);
            JComboBox<LocalTime> startCombo = startTimeComboBoxes.get(day);
            JLabel endTimeLabel = new JLabel();

            Runnable refreshEndTime = () -> {
                LocalTime start = (LocalTime) startCombo.getSelectedItem();
                endTimeLabel.setText(check.isSelected() && start != null
                        ? start.plusHours(hoursPerDay()).toString()
                        : "Descanso");
            };

            check.addActionListener(event -> refreshEndTime.run());
            startCombo.addActionListener(event -> refreshEndTime.run());
            shiftTypeComboBox.addActionListener(event -> refreshEndTime.run());

            panel.add(check);
            panel.add(startCombo);
            panel.add(endTimeLabel);
            refreshEndTime.run();
        }

        return panel;
    }

    private void updateAvailableStartTimes() {
        LocalTime latestStart = CLOSING_TIME.minusHours(hoursPerDay());

        for (Map.Entry<DayOfWeek, JComboBox<LocalTime>> entry
                : startTimeComboBoxes.entrySet()) {
            JComboBox<LocalTime> comboBox = entry.getValue();
            LocalTime previousSelection = (LocalTime) comboBox.getSelectedItem();

            comboBox.removeAllItems();
            for (LocalTime time = OPENING_TIME;
                 !time.isAfter(latestStart);
                 time = time.plusHours(1)) {
                comboBox.addItem(time);
            }

            if (previousSelection != null && !previousSelection.isAfter(latestStart)) {
                comboBox.setSelectedItem(previousSelection);
            }
            comboBox.setEnabled(workingDayChecks.get(entry.getKey()).isSelected());
        }
    }

    private int hoursPerDay() {
        return shiftTypeComboBox.getSelectedItem() == ShiftType.FULL_TIME ? 8 : 4;
    }

    private void selectDefaultWorkingDays() {
        for (Map.Entry<DayOfWeek, JCheckBox> entry : workingDayChecks.entrySet()) {
            boolean worksByDefault = entry.getKey().getValue() <= DayOfWeek.FRIDAY.getValue();
            entry.getValue().setSelected(worksByDefault);
        }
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

        Schedule schedule = buildAndValidateSchedule();
        if (schedule == null) {
            return;
        }

        Employee employee = new Employee();
        employee.setName(name);
        employee.setRole((Role) roleComboBox.getSelectedItem());
        employee.setActive(activeCheckBox.isSelected());
        employee.setVacationDays((Integer) vacationDaysSpinner.getValue());
        employee.setPersonalLeaveDays(
                (Integer) personalLeaveDaysSpinner.getValue());
        employee.setTeam((Team) teamComboBox.getSelectedItem());

        schedule.setEmployee(employee);

        try {
            employeeService.addEmployee(employee, schedule);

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
        shiftTypeComboBox.setSelectedItem(ShiftType.FULL_TIME);
        startDateSpinner.setValue(new Date());
        endDateSpinner.setValue(Date.from(LocalDate.now().plusDays(90)
                .atStartOfDay(ZoneId.systemDefault()).toInstant()));
        selectDefaultWorkingDays();
        updateAvailableStartTimes();
    }

    private Schedule buildAndValidateSchedule() {
        LocalDate startDate = toLocalDate((Date) startDateSpinner.getValue());
        LocalDate endDate = toLocalDate((Date) endDateSpinner.getValue());

        if (endDate.isBefore(startDate)) {
            showError("La fecha de fin no puede ser anterior a la fecha de inicio.");
            return null;
        }

        long selectedDays = workingDayChecks.values().stream()
                .filter(JCheckBox::isSelected)
                .count();

        if (selectedDays != WORKING_DAYS_PER_WEEK) {
            showError("Debes seleccionar exactamente 5 días de trabajo para cumplir "
                    + (hoursPerDay() * WORKING_DAYS_PER_WEEK) + " horas semanales.");
            return null;
        }

        Schedule schedule = new Schedule();
        schedule.setStartDate(startDate);
        schedule.setEndDate(endDate);
        schedule.setShiftType((ShiftType) shiftTypeComboBox.getSelectedItem());

        for (Map.Entry<DayOfWeek, JCheckBox> entry : workingDayChecks.entrySet()) {
            if (!entry.getValue().isSelected()) {
                continue;
            }

            LocalTime startTime = (LocalTime) startTimeComboBoxes
                    .get(entry.getKey()).getSelectedItem();
            LocalTime endTime = startTime.plusHours(hoursPerDay());

            if (startTime.isBefore(OPENING_TIME) || endTime.isAfter(CLOSING_TIME)) {
                showError("El horario del " + dayName(entry.getKey())
                        + " debe estar entre las 09:00 y las 20:00.");
                return null;
            }

            schedule.setStartTime(entry.getKey(), startTime);
        }

        return schedule;
    }

    private LocalDate toLocalDate(Date date) {
        return date.toInstant()
                .atZone(ZoneId.systemDefault())
                .toLocalDate();
    }

    private String dayName(DayOfWeek day) {
        return switch (day) {
            case MONDAY -> "Lunes";
            case TUESDAY -> "Martes";
            case WEDNESDAY -> "Miércoles";
            case THURSDAY -> "Jueves";
            case FRIDAY -> "Viernes";
            case SATURDAY -> "Sábado";
            case SUNDAY -> "Domingo";
        };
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
