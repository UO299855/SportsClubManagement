package ips.clubmanagement.ui;

import ips.clubmanagement.db.tdg.EmployeeGateway.EmployeeDto;
import ips.clubmanagement.db.tdg.ScheduleGateway.ScheduleDto;
import ips.clubmanagement.db.tdg.builder.EmployeeDtoBuilder;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Role;
import ips.clubmanagement.model.entity.Schedule;
import ips.clubmanagement.model.entity.ShiftType;
import ips.clubmanagement.model.entity.Team;
import ips.clubmanagement.model.entity.creation.EmployeeCreator;
import ips.clubmanagement.model.entity.creation.ScheduleCreator;
import ips.clubmanagement.model.service.impl.ServiceFactoryImpl;
import ips.clubmanagement.ui.contract.AbstractReturnScreen;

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
import java.util.logging.Level;
import java.util.logging.Logger;

public class AddEmployeePanel extends AbstractReturnScreen {

    private static final String SCREEN_TITLE = "Añadir empleado";
    private static final Logger LOGGER = Logger.getLogger(AddEmployeePanel.class.getName());

    private static final LocalTime OPENING_TIME = Schedule.OPENING_TIME;
    private static final LocalTime CLOSING_TIME = Schedule.CLOSING_TIME;

    private final AdminPanel adminPanel;
    private JPanel centerPanel;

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



    public AddEmployeePanel(AdminPanel adminPanel) {
        super(adminPanel);

        this.adminPanel = adminPanel;
        this.teamComboBox = new JComboBox<>();

        configureTeamComboBox(List.of());
        configureShiftTypeComboBox();
        configureScheduleFields();
        initializePanel();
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
        return SCREEN_TITLE;
    }

    private void initializePanel() {
        JPanel panel = getCenterPanel();
        panel.setLayout(new BorderLayout(10, 10));
        panel.setBorder(new EmptyBorder(20, 20, 20, 20));

        panel.add(createFormPanel(), BorderLayout.CENTER);
        panel.add(createButtonPanel(), BorderLayout.SOUTH);

        acceptButton.addActionListener(event -> addEmployee());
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
        Schedule schedule = buildSchedule();
        Employee employee = buildEmployee();
        try {
            // El servicio valida los datos y guarda el empleado junto con su jornada.
            ServiceFactoryImpl.getInstance().createEmployeeService().addEmployee(employee, schedule);

            JOptionPane.showMessageDialog(
                    this,
                    "El empleado se ha añadido correctamente.",
                    "Empleado añadido",
                    JOptionPane.INFORMATION_MESSAGE
            );
            clearForm();
            adminPanel.backToParent();

        } catch (RuntimeException exception) {
            showError(exception.getMessage());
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

    private Schedule buildSchedule() {
        LocalDate startDate = toLocalDate((Date) startDateSpinner.getValue());
        LocalDate endDate = toLocalDate((Date) endDateSpinner.getValue());

        ShiftType shiftType = (ShiftType) shiftTypeComboBox.getSelectedItem();
        Map<DayOfWeek, LocalTime> startTimes = new EnumMap<>(DayOfWeek.class);

        for (Map.Entry<DayOfWeek, JCheckBox> entry : workingDayChecks.entrySet()) {
            if (!entry.getValue().isSelected()) {
                continue;
            }

            LocalTime startTime = (LocalTime) startTimeComboBoxes
                    .get(entry.getKey()).getSelectedItem();
            startTimes.put(entry.getKey(), startTime);
        }

        ScheduleDto dto = new ScheduleDto(null, null, startDate, endDate, shiftType.name(),
                startTimes.get(DayOfWeek.MONDAY), startTimes.get(DayOfWeek.TUESDAY),
                startTimes.get(DayOfWeek.WEDNESDAY), startTimes.get(DayOfWeek.THURSDAY),
                startTimes.get(DayOfWeek.FRIDAY), startTimes.get(DayOfWeek.SATURDAY),
                null); // El domingo el club está cerrado.
        return ScheduleCreator.createSchedule(dto);
    }

    private Employee buildEmployee() {
        Role role = (Role) roleComboBox.getSelectedItem();
        Team team = (Team) teamComboBox.getSelectedItem();
        EmployeeDto dto = new EmployeeDtoBuilder()
                .withName(nameField.getText().trim())
                .withRole(role.name())
                .withIsActive(activeCheckBox.isSelected())
                .withVacationDays((Integer) vacationDaysSpinner.getValue())
                .withPersonalLeaveDays((Integer) personalLeaveDaysSpinner.getValue())
                .withTeamId(team == null ? null : team.getId())
                .withTeamName(team == null ? null : team.getName())
                .build();
        return EmployeeCreator.createEmployee(dto, team);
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

    private void showError(String message) {
        JOptionPane.showMessageDialog(
                this,
                message,
                "Error",
                JOptionPane.ERROR_MESSAGE
        );
    }




}
