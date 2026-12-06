package clubmanagement.ui.admin.employee;

import com.github.lgooddatepicker.components.DatePicker;
import com.github.lgooddatepicker.components.DatePickerSettings;
import clubmanagement.factory.Factories;
import clubmanagement.model.BusinessException;
import clubmanagement.model.entity.Employee;
import clubmanagement.model.entity.Role;
import clubmanagement.model.entity.Schedule;
import clubmanagement.model.entity.ShiftType;
import clubmanagement.model.service.auth.AuthService;
import clubmanagement.model.service.auth.Credentials;
import clubmanagement.model.service.employee.EmployeeService;
import clubmanagement.model.service.schedule.ScheduleService;
import clubmanagement.ui.component.ThemeAwareDatePicker;
import clubmanagement.ui.contract.AbstractSectionPanel;
import clubmanagement.ui.contract.AbstractTerminalScreen;
import clubmanagement.ui.util.ComboUtil;
import clubmanagement.ui.util.PanelUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.text.ParseException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.TextStyle;
import java.util.*;
import java.util.List;

public class ModifyEmployeeAndSchedulesPanel extends AbstractTerminalScreen<Employee> {

    private JPanel centerPanel;
    private final JComboBox<Employee> employeeComboBox = new JComboBox<>();
    private final JTextField nameField = new JTextField(25);
    private final JTextField usernameField = new JTextField(25);
    private final JPasswordField passwordField = new JPasswordField(25);
    private final JComboBox<Role> roleComboBox = new JComboBox<>(Arrays.stream(Role.values())
            .filter(role -> role != Role.ADMIN).toArray(Role[]::new));
    private final JSpinner vacationDaysSpinner = new JSpinner(new SpinnerNumberModel(0, 0, 365, 1));
    private final JSpinner personalLeaveDaysSpinner = new JSpinner(new SpinnerNumberModel(0, 0, 365, 1));
    private final JComboBox<Schedule> scheduleComboBox = new JComboBox<>();
    private final Schedule newSchedule = new Schedule();
    private final JComboBox<ShiftType> shiftTypeComboBox = new JComboBox<>(ShiftType.values());
    private final DatePicker startDatePicker = createDatePicker();
    private final DatePicker endDatePicker = createDatePicker();
    private final Map<DayOfWeek, JCheckBox> workingDays = new EnumMap<>(DayOfWeek.class);
    private final Map<DayOfWeek, JComboBox<LocalTime>> startTimes = new EnumMap<>(DayOfWeek.class);
    private final Map<DayOfWeek, JLabel> endTimes = new EnumMap<>(DayOfWeek.class);
    private final JTabbedPane tabs = new JTabbedPane();
    private final JButton saveButton = new JButton("Guardar cambios");
    private final JButton resetPersonalDataButton = new JButton("Restablecer formulario");
    private final JButton resetScheduleButton = new JButton("Restablecer formulario");
    private final EmployeeService employeeService = Factories.service.createEmployeeService();
    private final ScheduleService scheduleService = Factories.service.createScheduleService();
    private final AuthService authService = Factories.service.createAuthService();
    private String loadedUsername = "";
            //Usada unicamente para mostrar todos los schedules del empleado
    private Map<Employee, List<Schedule>> schedulesByEmployee = Map.of();

    public ModifyEmployeeAndSchedulesPanel(AbstractSectionPanel<Employee> parent) {
        super(parent);
        initializePanel(parent);
    }

    private void initializePanel(AbstractSectionPanel<Employee> parent) {
        JPanel panel = getCenterPanel();
        panel.setLayout(new BorderLayout(10, 10));
        panel.setBorder(new EmptyBorder(20, 20, 20, 20));

        JPanel selector = new JPanel(new FlowLayout(FlowLayout.LEFT));
        selector.add(new JLabel("Empleado:"));
        employeeComboBox.setPreferredSize(new Dimension(320, 28));
        ComboUtil.setComboBoxDisplay(employeeComboBox,
                employee -> employee.getName() + " (id: " + employee.getId() + ")");
        selector.add(employeeComboBox);
        panel.add(selector, BorderLayout.NORTH);

        JPanel personalData = new JPanel(new GridBagLayout());
        addRow(personalData, 0, "Nombre:", nameField);
        addRow(personalData, 1, "Usuario:", usernameField);
        addRow(personalData, 2, "Contraseña:", passwordField);
        addRow(personalData, 3, "Rol:", roleComboBox);
        addRow(personalData, 4, "Días de vacaciones:", vacationDaysSpinner);
        addRow(personalData, 5, "Días de asuntos propios:", personalLeaveDaysSpinner);
        passwordField.setToolTipText("Déjala en blanco para mantener la contraseña actual.");
        resetPersonalDataButton.setMargin(new Insets(3, 8, 3, 8));
        resetPersonalDataButton.addActionListener(event -> resetPersonalData());
        addRow(personalData, 6, "", resetPersonalDataButton);
        tabs.addTab("Datos personales", personalData);
        tabs.addTab("Jornadas laborales",
                PanelUtil.scrollFromSpeed(createSchedulePanel(),48));
        panel.add(tabs, BorderLayout.CENTER);

        saveButton.setEnabled(false);
        saveButton.addActionListener(event -> saveChanges(parent));
        JButton cancelButton = new JButton("Cancelar");
        cancelButton.addActionListener(event -> parent.backToParent());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(cancelButton);
        buttons.add(saveButton);
        panel.add(buttons, BorderLayout.SOUTH);

        employeeComboBox.addActionListener(event -> showSelectedEmployee());
        scheduleComboBox.addActionListener(event -> showSelectedSchedule());
        shiftTypeComboBox.addActionListener(event -> updateTimes());
        updateTimes();
        listenForChanges(nameField);
        listenForChanges(usernameField);
        listenForChanges(passwordField);
        roleComboBox.addActionListener(event -> updateModifiedTabs());
        for (JSpinner spinner : List.of(vacationDaysSpinner, personalLeaveDaysSpinner)) {
            listenForChanges(((JSpinner.DefaultEditor) spinner.getEditor()).getTextField());
        }
        for (DatePicker picker : List.of(startDatePicker, endDatePicker)) {
            picker.addDateChangeListener(event -> updateModifiedTabs());
            listenForChanges(picker.getComponentDateTextField());
        }
        updateFormEnabled();
    }

    private DatePicker createDatePicker() {
        DatePickerSettings settings = new DatePickerSettings(Locale.forLanguageTag("es"));
        settings.setFormatForDatesCommonEra("dd/MM/yyyy");
        return new ThemeAwareDatePicker(settings);
    }

    private JPanel createSchedulePanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        ComboUtil.setComboBoxDisplay(scheduleComboBox, schedule ->
                schedule == newSchedule ? "Nueva jornada" : schedule.getStartDate() + " — " + schedule.getEndDate());
        ComboUtil.setComboBoxDisplay(shiftTypeComboBox, shift -> shift == ShiftType.FULL_TIME
                ? "Jornada completa (8 h/día - 40 h/semana)"
                : "Jornada parcial (4 h/día - 20 h/semana)");
        addRow(panel, 0, "Jornada:", scheduleComboBox);
        addRow(panel, 1, "Tipo de jornada:", shiftTypeComboBox);
        addRow(panel, 2, "Inicio de vigencia:", startDatePicker);
        addRow(panel, 3, "Fin de vigencia:", endDatePicker);

        JPanel week = new JPanel(new GridLayout(0, 3, 8, 6));
        week.setBorder(BorderFactory.createTitledBorder("Horario semanal"));
        week.add(new JLabel("Día"));
        week.add(new JLabel("Hora de entrada"));
        week.add(new JLabel("Hora de salida"));
        for (DayOfWeek day : DayOfWeek.values()) {
            if (day == DayOfWeek.SUNDAY) continue;
            JCheckBox check = new JCheckBox(day.getDisplayName(TextStyle.FULL, Locale.forLanguageTag("es")));
            JComboBox<LocalTime> start = new JComboBox<>();
            JLabel end = new JLabel("Descanso");
            workingDays.put(day, check);
            startTimes.put(day, start);
            endTimes.put(day, end);
            check.addActionListener(event -> updateEndTime(day));
            start.addActionListener(event -> updateEndTime(day));
            week.add(check);
            week.add(start);
            week.add(end);
        }
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridy = 4;
        constraints.gridwidth = 2;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.weightx = 1;
        constraints.insets = new Insets(10, 10, 10, 10);
        panel.add(week, constraints);
        resetScheduleButton.setMargin(new Insets(3, 8, 3, 8));
        resetScheduleButton.addActionListener(event -> showSelectedSchedule());
        constraints.gridy = 5;
        constraints.fill = GridBagConstraints.NONE;
        constraints.anchor = GridBagConstraints.WEST;
        panel.add(resetScheduleButton, constraints);
        return panel;
    }

    private void addRow(JPanel panel, int row, String label, JComponent field) {
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridy = row;
        constraints.anchor = GridBagConstraints.WEST;
        constraints.insets = new Insets(5, 10, 5, 10);
        panel.add(new JLabel(label), constraints);
        constraints.gridx = 1;
        constraints.weightx = 1;
        constraints.fill = field instanceof JButton ? GridBagConstraints.NONE : GridBagConstraints.HORIZONTAL;
        panel.add(field, constraints);
    }

    /** Actualiza el selector con los empleados recuperados del servicio. */
    public void setEmployees(List<Employee> employees) {
        ComboUtil.resetComboValues(employeeComboBox, employees.stream()
                .filter(employee -> employee.getRole() != Role.ADMIN).toList());
        employeeComboBox.setSelectedIndex(-1);
        showSelectedEmployee();
    }

    /** Supplies the schedules belonging to the selected employee. */
    public void setSchedules(List<Schedule> schedules) {
        ComboUtil.resetComboValues(scheduleComboBox, schedules.stream()
                .sorted(Comparator.comparing(Schedule::getStartDate))
                .toList());
        if (employeeComboBox.getSelectedItem() != null) scheduleComboBox.addItem(newSchedule);
        scheduleComboBox.setSelectedIndex(-1);
        showSelectedSchedule();
    }

    private void showSelectedEmployee() {
        Employee employee = (Employee) employeeComboBox.getSelectedItem();
        resetPersonalData();
        setSchedules(employee == null ? List.of() : schedulesByEmployee.getOrDefault(employee, List.of()));
        updateModifiedTabs();
    }

    private void resetPersonalData() {
        Employee employee = (Employee) employeeComboBox.getSelectedItem();
        loadedUsername = "";
        if (employee != null && employee.getId() != null) {
            try {
                loadedUsername = authService.findUsernameForEmployee(employee.getId()).orElse("");
            } catch (BusinessException exception) {
                // La vista sigue siendo utilizable aunque no se pueda consultar el usuario
                // (por ejemplo, en una base de datos de pruebas sin la tabla app_user).
                loadedUsername = "";
            }
        }
        nameField.setText(employee == null ? "" : employee.getName());
        usernameField.setText(loadedUsername);
        passwordField.setText("");
        roleComboBox.setSelectedItem(employee == null ? null : employee.getRole());
        resetSpinnerValue(vacationDaysSpinner, employee == null ? 0 : employee.getVacationDays());
        resetSpinnerValue(personalLeaveDaysSpinner, employee == null ? 0 : employee.getPersonalLeaveDays());
        updateModifiedTabs();
    }

    private void showSelectedSchedule() {
        Schedule schedule = (Schedule) scheduleComboBox.getSelectedItem();
        if (schedule == newSchedule) schedule = null;
        shiftTypeComboBox.setSelectedItem(schedule == null ? ShiftType.FULL_TIME : schedule.getShiftType());
        startDatePicker.setDate(schedule == null ? null : schedule.getStartDate());
        endDatePicker.setDate(schedule == null ? null : schedule.getEndDate());
        for (DayOfWeek day : workingDays.keySet()) {
            LocalTime start = schedule == null ? null : schedule.getStartTime(day);
            workingDays.get(day).setSelected(start != null);
            if (start != null) startTimes.get(day).setSelectedItem(start);
            updateEndTime(day);
        }
        updateModifiedTabs();
        updateFormEnabled();
    }

    private void updateFormEnabled() {
        boolean employeeSelected = employeeComboBox.getSelectedItem() != null;
        nameField.setEnabled(employeeSelected);
        usernameField.setEnabled(employeeSelected);
        passwordField.setEnabled(employeeSelected);
        roleComboBox.setEnabled(employeeSelected);
        vacationDaysSpinner.setEnabled(employeeSelected);
        personalLeaveDaysSpinner.setEnabled(employeeSelected);
        resetPersonalDataButton.setEnabled(employeeSelected);
        scheduleComboBox.setEnabled(employeeSelected);
        boolean scheduleSelected = employeeSelected && scheduleComboBox.getSelectedItem() != null;
        shiftTypeComboBox.setEnabled(scheduleSelected);
        startDatePicker.setEnabled(scheduleSelected);
        endDatePicker.setEnabled(scheduleSelected);
        resetScheduleButton.setEnabled(scheduleSelected);
        for (DayOfWeek day : workingDays.keySet()) {
            workingDays.get(day).setEnabled(scheduleSelected);
            startTimes.get(day).setEnabled(scheduleSelected && workingDays.get(day).isSelected());
        }
    }

    private void resetSpinnerValue(JSpinner spinner, Object value) {
        spinner.setValue(value);
        // Restaura también el texto escrito aunque todavía no se haya confirmado.
        ((JSpinner.DefaultEditor) spinner.getEditor()).getTextField().setValue(value);
    }

    private void updateModifiedTabs() {
        boolean anyModified = false;
        for (int index = 0; index < tabs.getTabCount(); index++) {
            boolean modified;
            try {
                modified = index == 0
                        ? hasPersonalDataChanges() || hasCredentialChanges()
                        : hasScheduleChanges();
            } catch (ParseException exception) {
                // Un número o fecha a medio escribir también es un cambio pendiente.
                modified = true;
            }
            String title = index == 0 ? "Datos personales" : "Jornadas laborales";
            tabs.setTitleAt(index, title + (modified ? " *" : ""));
            anyModified |= modified;
        }
        saveButton.setEnabled(anyModified);
    }

    private void listenForChanges(JTextField field) {
        field.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) { updateModifiedTabs(); }

            @Override
            public void removeUpdate(DocumentEvent event) { updateModifiedTabs(); }

            @Override
            public void changedUpdate(DocumentEvent event) { updateModifiedTabs(); }
        });
    }

    private boolean hasPersonalDataChanges() throws ParseException {
        Employee original = (Employee) employeeComboBox.getSelectedItem();
        if (original == null) return false;
        Employee edited = buildEmployee();
        return !Objects.equals(original.getName(), edited.getName())
                || original.getRole() != edited.getRole()
                || original.getVacationDays() != edited.getVacationDays()
                || original.getPersonalLeaveDays() != edited.getPersonalLeaveDays();
    }

    private boolean hasCredentialChanges() {
        if (employeeComboBox.getSelectedItem() == null) return false;
        String editedUsername = Credentials.normalizeUsername(usernameField.getText());
        boolean usernameChanged = !editedUsername.isEmpty()
                && !Objects.equals(loadedUsername, editedUsername);
        boolean passwordChanged = passwordField.getPassword().length > 0;
        return usernameChanged || passwordChanged;
    }

    private boolean hasScheduleChanges() throws ParseException {
        Employee employee = (Employee) employeeComboBox.getSelectedItem();
        Schedule original = (Schedule) scheduleComboBox.getSelectedItem();
        if (employee == null || original == null) return false;
        Schedule edited = buildSchedule(employee);
        if (original == newSchedule) {
            return edited.getShiftType() != ShiftType.FULL_TIME
                    || edited.getStartDate() != null || edited.getEndDate() != null
                    || !edited.getStartTimes().isEmpty();
        }
        return original.getShiftType() != edited.getShiftType()
                || !Objects.equals(original.getStartDate(), edited.getStartDate())
                || !Objects.equals(original.getEndDate(), edited.getEndDate())
                || !original.getStartTimes().equals(edited.getStartTimes());
    }

    private Object spinnerValue(JSpinner spinner) throws ParseException {
        JFormattedTextField field = ((JSpinner.DefaultEditor) spinner.getEditor()).getTextField();
        return field.getFormatter().stringToValue(field.getText());
    }

    private void saveChanges(AbstractSectionPanel<Employee> parent) {
        if (employeeComboBox.getSelectedItem() == null) {
            showError("Debes seleccionar un empleado.");
            return;
        }
        try {
            vacationDaysSpinner.commitEdit();
            personalLeaveDaysSpinner.commitEdit();
            boolean personalDataChanged = hasPersonalDataChanges();
            boolean scheduleChanged = hasScheduleChanges();
            boolean credentialsChanged = hasCredentialChanges();
            if (!personalDataChanged && !scheduleChanged && !credentialsChanged) {
                showNoChanges();
                return;
            }
            Employee selected = (Employee) employeeComboBox.getSelectedItem();
            Employee employee = personalDataChanged ? buildEmployee() : null;
            Schedule schedule = scheduleChanged ? buildSchedule(selected) : null;
            String username = credentialsChanged ? usernameField.getText() : null;
            String password = credentialsChanged
                    ? new String(passwordField.getPassword())
                    : null;
            employeeService.modificateEmployeeAndSchedule(
                    employee, schedule, selected.getId(), username, password);
        } catch (java.text.ParseException exception) {
            showError("Debes introducir números y fechas válidos (dd/MM/yyyy).");
            return;
        } catch (RuntimeException exception) {
            showError(exception.getMessage());
            return;
        }
        showSuccess();
        setEmployees(List.of());
        hostPanel.backToParent();
    }

    private Employee buildEmployee() throws ParseException {
        Employee selected = (Employee) employeeComboBox.getSelectedItem();
        Employee employee = new Employee();
        employee.setId(selected.getId());
        employee.setName(nameField.getText().trim());
        employee.setRole((Role) roleComboBox.getSelectedItem());
        employee.setVacationDays(((Number) spinnerValue(vacationDaysSpinner)).intValue());
        employee.setPersonalLeaveDays(((Number) spinnerValue(personalLeaveDaysSpinner)).intValue());
        employee.setActive(selected.isActive());
        employee.setTeam(selected.getTeam());
        return employee;
    }

    private Schedule buildSchedule(Employee employee) throws ParseException {
        Schedule selected = (Schedule) scheduleComboBox.getSelectedItem();
        Schedule schedule = new Schedule();
        schedule.setId(selected.getId());
        schedule.setEmployee(employee);
        schedule.setShiftType((ShiftType) shiftTypeComboBox.getSelectedItem());
        schedule.setStartDate(datePickerValue(startDatePicker));
        schedule.setEndDate(datePickerValue(endDatePicker));
        for (DayOfWeek day : workingDays.keySet()) {
            if (workingDays.get(day).isSelected()) {
                schedule.setStartTime(day, (LocalTime) startTimes.get(day).getSelectedItem());
            }
        }
        return schedule;
    }

    private LocalDate datePickerValue(DatePicker picker) throws ParseException {
        if (!picker.isTextFieldValid()) {
            throw new ParseException("La fecha debe tener el formato dd/MM/yyyy.", 0);
        }
        return picker.getDate();
    }

    protected void showSuccess() {
        JOptionPane.showMessageDialog(hostPanel.getParentWindow(), "Los cambios se han guardado correctamente.",
                "Empleado actualizado", JOptionPane.INFORMATION_MESSAGE);
    }

    protected void showNoChanges() {
        JOptionPane.showMessageDialog(hostPanel.getParentWindow(), "No hay cambios para guardar.",
                "Sin cambios", JOptionPane.INFORMATION_MESSAGE);
    }

    protected void showError(String message) {
        JOptionPane.showMessageDialog(hostPanel.getParentWindow(), message, "Error", JOptionPane.ERROR_MESSAGE);
    }

    private void updateTimes() {
        ShiftType shift = (ShiftType) shiftTypeComboBox.getSelectedItem();
        if (shift == null) return;
        LocalTime latestStart = Schedule.CLOSING_TIME.minusHours(shift.durationHours);
        for (DayOfWeek day : startTimes.keySet()) {
            JComboBox<LocalTime> combo = startTimes.get(day);
            LocalTime previous = (LocalTime) combo.getSelectedItem();
            combo.removeAllItems();
            for (LocalTime time : Schedule.getOpeningTimes()) {
                if (!time.isAfter(latestStart)) combo.addItem(time);
            }
            if (previous != null && !previous.isAfter(latestStart)) combo.setSelectedItem(previous);
            updateEndTime(day);
        }
    }

    private void updateEndTime(DayOfWeek day) {
        JComboBox<LocalTime> combo = startTimes.get(day);
        boolean working = workingDays.get(day).isSelected();
        combo.setEnabled(working && employeeComboBox.getSelectedItem() != null
                && scheduleComboBox.getSelectedItem() != null);
        LocalTime start = (LocalTime) combo.getSelectedItem();
        ShiftType shift = (ShiftType) shiftTypeComboBox.getSelectedItem();
        endTimes.get(day).setText(working && start != null && shift != null
                ? start.plusHours(shift.durationHours).toString() : "Descanso");
        updateModifiedTabs();
    }

    @Override
    public void onShow(Employee employee) {
        Window window = hostPanel.getParentWindow();
        if (window != null) window.setMinimumSize(new Dimension(900, 700));
        schedulesByEmployee = Map.of();
        setEmployees(List.of());
        tabs.setSelectedIndex(0);
        try {
            schedulesByEmployee = scheduleService.schedulesByEmployee();
            setEmployees(employeeService.findAllEmployees());
        } catch (RuntimeException exception) {
            showError(exception.getMessage());
        }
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
        return "Modificar empleado y sus jornadas";
    }
}
