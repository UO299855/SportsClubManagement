package clubmanagement.ui.admin.employee;

import clubmanagement.db.tdg.employee.EmployeeDtoBuilder;
import clubmanagement.db.tdg.employee.EmployeeGateway.EmployeeDto;
import clubmanagement.db.tdg.schedule.ScheduleGateway.ScheduleDto;
import clubmanagement.factory.Factories;
import clubmanagement.model.entity.Employee;
import clubmanagement.model.entity.Role;
import clubmanagement.model.entity.Schedule;
import clubmanagement.model.entity.ShiftType;
import clubmanagement.model.entity.creation.EmployeeCreator;
import clubmanagement.model.entity.creation.ScheduleCreator;
import clubmanagement.ui.ClubManagementWindow;
import clubmanagement.ui.contract.AbstractSectionPanel;
import clubmanagement.ui.contract.AbstractTerminalScreen;
import clubmanagement.ui.util.ComboUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.*;

public class AddEmployeePanel extends AbstractTerminalScreen<Employee> {

    private final Role DEFAULT_ROLE = Role.EMPLOYEE;
    private static final String SCREEN_TITLE = "Añadir empleado";
    private static final LocalTime CLOSING_TIME = Schedule.CLOSING_TIME;

    private JPanel centerPanel;

    private final JTextField nameField = new JTextField(20);
    private final JTextField usernameField = new JTextField(20);
    private final JPasswordField passwordField = new JPasswordField(20);
    private final JComboBox<Role> roleComboBox =
            ComboUtil.comboFromValues(Arrays.stream(Role.values())
                    .filter(role -> role != Role.ADMIN).toList(), DEFAULT_ROLE);
    private final JSpinner vacationDaysSpinner =
            new JSpinner(new SpinnerNumberModel(22, 0, 365, 1));
    private final JSpinner personalLeaveDaysSpinner =
            new JSpinner(new SpinnerNumberModel(11, 0, 365, 1));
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
    private Dimension lastWindowSize;



    public AddEmployeePanel(AbstractSectionPanel<Employee> parent) {
        super(parent);
        ComboUtil.setComboBoxDisplay(this.roleComboBox, role -> role.name);
        passwordField.setToolTipText("La contraseña debe tener al menos 4 caracteres.");

        ((JSpinner.NumberEditor) vacationDaysSpinner.getEditor())
                .getTextField().setHorizontalAlignment(JTextField.LEFT);
        ((JSpinner.NumberEditor) personalLeaveDaysSpinner.getEditor())
                .getTextField().setHorizontalAlignment(JTextField.LEFT);
        configureShiftTypeComboBox();
        configureScheduleFields();
        initializePanel(parent);
    }

    @Override
    public void onShow(Employee employee) {
        Window window = hostPanel.getParentWindow();
        this.lastWindowSize = window.getSize();
        window.setMinimumSize(new Dimension(900, 720));
    }

    @Override
    public void onLeave() {
        Window window = hostPanel.getParentWindow();
        window.setMinimumSize(ClubManagementWindow.DEFAULT_MIN_SIZE);
        window.setSize(this.lastWindowSize);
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
        return SCREEN_TITLE;
    }

    private void initializePanel(AbstractSectionPanel<Employee> parent) {
        JPanel panel = getCenterPanel();
        panel.setLayout(new BorderLayout(10, 10));
        panel.setBorder(new EmptyBorder(20, 20, 20, 20));

        panel.add(createFormPanel(), BorderLayout.CENTER);
        panel.add(createButtonPanel(), BorderLayout.SOUTH);

        acceptButton.addActionListener(event -> addEmployee(parent));
        shiftTypeComboBox.addActionListener(event -> updateAvailableStartTimes());
    }

    private JPanel createFormPanel() {
        JPanel formPanel = new JPanel(new GridBagLayout());
        GridBagConstraints constraints = new GridBagConstraints();

        constraints.insets = new Insets(5, 5, 5, 5);
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.anchor = GridBagConstraints.WEST;

        addFormRow(formPanel, constraints, 0, "Nombre:", nameField);
        addFormRow(formPanel, constraints, 1, "Usuario:", usernameField);
        addFormRow(formPanel, constraints, 2, "Contraseña:", passwordField);
        addFormRow(formPanel, constraints, 3, "Rol:", roleComboBox);
        addFormRow(
                formPanel,
                constraints,
                4,
                "Días de vacaciones:",
                vacationDaysSpinner
        );
        addFormRow(
                formPanel,
                constraints,
                5,
                "Días de asuntos propios:",
                personalLeaveDaysSpinner
        );
        addFormRow(formPanel, constraints, 6, "Tipo de jornada:", shiftTypeComboBox);
        addFormRow(formPanel, constraints, 7, "Inicio de vigencia:", startDateSpinner);
        addFormRow(formPanel, constraints, 8, "Fin de vigencia:", endDateSpinner);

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
        endDateSpinner.setToolTipText("Vigencia mínima de una semana (7 días), sin duración máxima.");
        startDateSpinner.addChangeListener(event -> updateMinimumEndDate());
        updateMinimumEndDate();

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
        panel.add(new JLabel("Hora de entrada (en punto)"));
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
            for (LocalTime time : Schedule.getOpeningTimes()) {
                if (!time.isAfter(latestStart)) {
                    comboBox.addItem(time);
                }
            }

            if (previousSelection != null
                    && ((DefaultComboBoxModel<LocalTime>) comboBox.getModel())
                            .getIndexOf(previousSelection) >= 0) {
                comboBox.setSelectedItem(previousSelection);
            }
            comboBox.setEnabled(workingDayChecks.get(entry.getKey()).isSelected());
        }
    }

    private int hoursPerDay() {
        return Objects.requireNonNull(ComboUtil.getSelected(shiftTypeComboBox)).durationHours;
    }

    private void selectDefaultWorkingDays() {
        for (Map.Entry<DayOfWeek, JCheckBox> entry : workingDayChecks.entrySet()) {
            boolean worksByDefault = entry.getKey().getValue() <= DayOfWeek.FRIDAY.getValue();
            entry.getValue().setSelected(worksByDefault);
        }
    }

    private void addEmployee(AbstractSectionPanel<Employee> parent) {
        try {
            startDateSpinner.commitEdit();
            endDateSpinner.commitEdit();
            Employee employee = buildEmployee();
            Schedule schedule = buildSchedule(employee);
            if (schedule.getEndDate().isBefore(
                    schedule.getStartDate().plusDays(Schedule.MIN_DURATION_DAYS - 1))) {
                showError("La jornada debe tener una vigencia mínima de una semana (7 días).");
                return;
            }
            // El servicio valida los datos y guarda el empleado, su jornada y sus credenciales.
            Factories.service.createEmployeeService().addEmployee(
                    employee,
                    schedule,
                    usernameField.getText(),
                    new String(passwordField.getPassword())
            );

            JOptionPane.showMessageDialog(
                    hostPanel.getParentWindow(),
                    "El empleado se ha añadido correctamente.",
                    "Empleado añadido",
                    JOptionPane.INFORMATION_MESSAGE
            );
            clearForm();
            onLeave();
            parent.backToParent();

        } catch (java.text.ParseException exception) {
            showError("Debes introducir fechas válidas con formato dd/MM/yyyy.");
        } catch (RuntimeException exception) {
            showError(exception.getMessage());
        }
    }

    private void updateMinimumEndDate() {
        LocalDate minimumEndDate = toLocalDate((Date) startDateSpinner.getValue())
                .plusDays(Schedule.MIN_DURATION_DAYS - 1);
        Date minimum = Date.from(minimumEndDate.atStartOfDay(ZoneId.systemDefault()).toInstant());
        SpinnerDateModel model = (SpinnerDateModel) endDateSpinner.getModel();
        model.setStart(minimum);
        if (toLocalDate(model.getDate()).isBefore(minimumEndDate)) {
            model.setValue(minimum);
        }
    }


    private void clearForm() {
        nameField.setText("");
        usernameField.setText("");
        passwordField.setText("");
        roleComboBox.setSelectedItem(DEFAULT_ROLE);
        vacationDaysSpinner.setValue(22);
        personalLeaveDaysSpinner.setValue(11);
        shiftTypeComboBox.setSelectedItem(ShiftType.FULL_TIME);
        startDateSpinner.setValue(new Date());
        endDateSpinner.setValue(Date.from(LocalDate.now().plusDays(90)
                .atStartOfDay(ZoneId.systemDefault()).toInstant()));
        selectDefaultWorkingDays();
        updateAvailableStartTimes();
    }

    private Schedule buildSchedule(Employee employee) {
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
        return ScheduleCreator.createSchedule(dto,employee);
    }

    private Employee buildEmployee() {
        Role role = (Role) roleComboBox.getSelectedItem();
        EmployeeDto dto = new EmployeeDtoBuilder()
                .withName(nameField.getText().trim())
                .withRole(role.name())
                .withIsActive(true)
                .withVacationDays((Integer) vacationDaysSpinner.getValue())
                .withPersonalLeaveDays((Integer) personalLeaveDaysSpinner.getValue())
                .build();
        return EmployeeCreator.createWitoutTeam(dto);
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
                hostPanel.getParentWindow(),
                message,
                "Error",
                JOptionPane.ERROR_MESSAGE
        );
    }

}
