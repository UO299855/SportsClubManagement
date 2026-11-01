package ips.clubmanagement.ui.admin.course;

import com.github.lgooddatepicker.components.TimePicker;
import com.github.lgooddatepicker.components.TimePickerSettings;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Course;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Facility;
import ips.clubmanagement.model.entity.Role;
import ips.clubmanagement.model.service.ClubOpeningHours;
import ips.clubmanagement.model.service.course.CourseService;
import ips.clubmanagement.model.service.course.InsufficientCourseCapacityException;
import ips.clubmanagement.ui.component.ThemeAwareDatePicker;
import ips.clubmanagement.ui.util.ComboUtil;
import ips.clubmanagement.ui.contract.AbstractReturnScreen;
import ips.clubmanagement.ui.contract.ParentScreen;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.NumberFormatter;
import java.awt.*;
import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.List;
import java.util.EnumSet;

public class ManageCoursesPanel extends AbstractReturnScreen {

    public static final String SCREEN_NAME = "Gestionar cursillos";
    private static final String NEW_COURSE = "Nuevo cursillo";

    private JPanel centerPanel;
    private final JComboBox<String> courseComboBox = new JComboBox<>(new String[]{NEW_COURSE});
    private final JTextField nameField = new JTextField(20);
    private final JTextField descriptionField = new JTextField(20);
    private final List<JCheckBox> dayCheckBoxes = new ArrayList<>();
    private final TimePicker startTimePicker = createTimePicker();
    private final TimePicker endTimePicker = createTimePicker();
    private final ThemeAwareDatePicker startDatePicker = createDatePicker();
    private final ThemeAwareDatePicker endDatePicker = createDatePicker();
    private final JSpinner placesSpinner = new JSpinner(new SpinnerNumberModel(1, 1, null, 1));
    private final JComboBox<Employee> trainerComboBox = new JComboBox<>();
    private final JComboBox<Facility> facilityComboBox = new JComboBox<>();
    private final JList<String> waitingList = new JList<>();
    private final JButton saveButton = new JButton("Guardar");
    private final CourseService courseService = Factories.service.createCourseService();
    private String lastCapacityError;
    private boolean loadingData;
    private boolean updatingCapacityLimit;
    private final JLabel availablePlacesLabel = new JLabel(" ");

    public ManageCoursesPanel(ParentScreen parent) {
        super(parent);
        initializePanel();
        initializeListeners();
        updateFormState();
    }

    private void initializePanel() {
        JPanel panel = getCenterPanel();
        panel.setLayout(new BorderLayout(0, 20));
        panel.setBorder(new EmptyBorder(20, 20, 20, 20));

        JPanel content = new JPanel(new BorderLayout(0, 20));
        content.setPreferredSize(new Dimension(700, 640));

        JPanel selector = new JPanel(new BorderLayout(0, 8));
        selector.add(new JLabel("Cursillo:"), BorderLayout.NORTH);
        courseComboBox.setPreferredSize(new Dimension(320, 28));
        JPanel comboPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        comboPanel.add(courseComboBox);
        selector.add(comboPanel, BorderLayout.CENTER);
        content.add(selector, BorderLayout.NORTH);

        JPanel details = new JPanel(new GridLayout(0, 2, 10, 10));
        details.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("Datos del cursillo"),
                new EmptyBorder(10, 10, 10, 10)));
        addDetail(details, "Nombre:", nameField);
        nameField.setToolTipText("Nombre obligatorio (máximo 100 caracteres)");
        addDetail(details, "Descripción (opcional):", descriptionField);
        addDetail(details, "Días de la semana:", createDaysOfWeekPanel());
        JPanel dates = new JPanel(new GridLayout(1, 2, 10, 0));
        dates.add(startDatePicker);
        dates.add(endDatePicker);
        addDetail(details, "Fechas (inicio / fin):", dates);
        JPanel hours = new JPanel(new GridLayout(1, 2, 10, 0));
        hours.add(startTimePicker);
        hours.add(endTimePicker);
        startTimePicker.setToolTipText("Hora de inicio (HH:mm)");
        endTimePicker.setToolTipText("Hora de fin (HH:mm)");
        addDetail(details, "Horario (inicio / fin):", hours);
        placesSpinner.setEditor(new JSpinner.NumberEditor(placesSpinner, "0"));
        NumberFormatter placesFormatter = (NumberFormatter) getPlacesField().getFormatter();
        placesFormatter.setAllowsInvalid(true);
        placesFormatter.setCommitsOnValidEdit(true);
        JPanel places = new JPanel(new GridLayout(1, 2, 10, 0));
        places.add(placesSpinner);
        places.add(availablePlacesLabel);
        addDetail(details, "Número de plazas:", places);
        addDetail(details, "Entrenador:", trainerComboBox);
        addDetail(details, "Instalación:", facilityComboBox);
        ComboUtil.setComboBoxDisplay(trainerComboBox, Employee::getName);
        ComboUtil.setComboBoxDisplay(facilityComboBox,
                facility -> facility.getName() + " (aforo: " + facility.getCapacity() + ")");

        JPanel information = new JPanel(new BorderLayout(0, 20));
        information.add(details, BorderLayout.NORTH);
        information.add(createWaitingListPanel(), BorderLayout.CENTER);
        content.add(information, BorderLayout.CENTER);

        JPanel wrapper = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        wrapper.add(content);
        panel.add(new JScrollPane(wrapper), BorderLayout.CENTER);
    }

    private JPanel createDaysOfWeekPanel() {
        JPanel panel = new JPanel(new GridLayout(2, 3, 5, 5));
        for (String day : new String[]{"Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado"}) {
            JCheckBox checkBox = new JCheckBox(day);
            dayCheckBoxes.add(checkBox);
            panel.add(checkBox);
        }
        return panel;
    }

    private ThemeAwareDatePicker createDatePicker() {
        ThemeAwareDatePicker picker = new ThemeAwareDatePicker();
        // Reserva el ancho del botón cuando las dos fechas comparten una fila.
        picker.setLayout(new BorderLayout(4, 0));
        picker.add(picker.getComponentDateTextField(), BorderLayout.CENTER);
        picker.add(picker.getComponentToggleCalendarButton(), BorderLayout.EAST);
        return picker;
    }

    private TimePicker createTimePicker() {
        TimePickerSettings settings = new TimePickerSettings();
        settings.use24HourClockFormat();
        settings.setFormatForDisplayTime("HH:mm");
        settings.setFormatForMenuTimes("HH:mm");
        settings.generatePotentialMenuTimes(TimePickerSettings.TimeIncrement.ThirtyMinutes,
                ClubOpeningHours.OPENING_TIME, ClubOpeningHours.CLOSING_TIME);
        TimePicker picker = new TimePicker(settings);
        settings.setVetoPolicy(time -> !time.isBefore(ClubOpeningHours.OPENING_TIME)
                && !time.isAfter(ClubOpeningHours.CLOSING_TIME));
        return picker;
    }

    private JFormattedTextField getPlacesField() {
        return ((JSpinner.NumberEditor) placesSpinner.getEditor()).getTextField();
    }

    private JPanel createWaitingListPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        JPanel header = new JPanel(new BorderLayout(10, 0));
        header.add(new JLabel("Lista de espera:"), BorderLayout.WEST);
        saveButton.setEnabled(false);
        header.add(saveButton, BorderLayout.EAST);
        panel.add(header, BorderLayout.NORTH);

        waitingList.setVisibleRowCount(5);
        waitingList.setEnabled(false);
        panel.add(new JScrollPane(waitingList), BorderLayout.CENTER);
        return panel;
    }

    private void addDetail(JPanel panel, String label, JComponent field) {
        panel.add(new JLabel(label));
        panel.add(field);
    }

    private void initializeListeners() {
        saveButton.addActionListener(event -> saveCourse());
        courseComboBox.addActionListener(event -> updateFormState());
        trainerComboBox.addActionListener(event -> updateSaveButton());
        facilityComboBox.addActionListener(event -> updateSaveButton());
        startTimePicker.addTimeChangeListener(event -> updateSaveButton());
        endTimePicker.addTimeChangeListener(event -> updateSaveButton());
        startDatePicker.addDateChangeListener(event -> updateSaveButton());
        endDatePicker.addDateChangeListener(event -> updateSaveButton());
        placesSpinner.addChangeListener(event -> updateSaveButton());
        for (JCheckBox checkBox : dayCheckBoxes) {
            checkBox.addItemListener(event -> updateSaveButton());
        }

        DocumentListener listener = new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                SwingUtilities.invokeLater(() -> updateSaveButton());
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                SwingUtilities.invokeLater(() -> updateSaveButton());
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                SwingUtilities.invokeLater(() -> updateSaveButton());
            }
        };
        startTimePicker.getComponentTimeTextField().getDocument().addDocumentListener(listener);
        endTimePicker.getComponentTimeTextField().getDocument().addDocumentListener(listener);
        startDatePicker.getComponentDateTextField().getDocument().addDocumentListener(listener);
        endDatePicker.getComponentDateTextField().getDocument().addDocumentListener(listener);
        getPlacesField().getDocument().addDocumentListener(listener);
        nameField.getDocument().addDocumentListener(listener);
    }

    private void updateFormState() {
        boolean newCourse = NEW_COURSE.equals(courseComboBox.getSelectedItem());
        nameField.setEnabled(newCourse);
        descriptionField.setEnabled(newCourse);
        startTimePicker.setEnabled(newCourse);
        endTimePicker.setEnabled(newCourse);
        startDatePicker.setEnabled(newCourse);
        endDatePicker.setEnabled(newCourse);
        placesSpinner.setEnabled(newCourse);
        trainerComboBox.setEnabled(newCourse);
        facilityComboBox.setEnabled(newCourse);
        for (JCheckBox checkBox : dayCheckBoxes) {
            checkBox.setEnabled(newCourse);
        }
        updateSaveButton();
    }

    private void updateSaveButton() {
        if (updatingCapacityLimit) return;
        if (loadingData) {
            saveButton.setEnabled(false);
            return;
        }
        boolean ready = NEW_COURSE.equals(courseComboBox.getSelectedItem())
                && dayCheckBoxes.stream().anyMatch(JCheckBox::isSelected)
                && startTimePicker.isTextFieldValid()
                && endTimePicker.isTextFieldValid()
                && startTimePicker.getTime() != null
                && endTimePicker.getTime() != null
                && startTimePicker.getTime().isBefore(endTimePicker.getTime())
                && startDatePicker.isTextFieldValid() && endDatePicker.isTextFieldValid()
                && startDatePicker.getDate() != null && endDatePicker.getDate() != null
                && !startDatePicker.getDate().isAfter(endDatePicker.getDate())
                && hasValidPlaces()
                && facilityComboBox.getSelectedItem() != null;
        saveButton.setEnabled(false);
        if (!ready) {
            lastCapacityError = null;
            placesSpinner.setToolTipText(null);
            availablePlacesLabel.setText(" ");
            return;
        }
        try {
            int available = courseService.validateCapacity(getCapacityRequest());
            updateCapacityLimit(available);
            lastCapacityError = null;
            saveButton.setEnabled(trainerComboBox.getSelectedItem() != null
                    && !nameField.getText().isBlank() && nameField.getText().trim().length() <= 100);
        } catch (BusinessException exception) {
            if (exception instanceof InsufficientCourseCapacityException capacityError) {
                updateCapacityLimit(capacityError.getAvailablePlaces());
            }
            placesSpinner.setToolTipText(exception.getMessage());
            if (!exception.getMessage().equals(lastCapacityError)) {
                lastCapacityError = exception.getMessage();
                showCapacityError(exception.getMessage());
            }
        }
    }

    private void updateCapacityLimit(int available) {
        updatingCapacityLimit = true;
        try {
            SpinnerNumberModel model = (SpinnerNumberModel) placesSpinner.getModel();
            Integer maximum = Math.max(1, available);
            if (!maximum.equals(model.getMaximum())) {
                model.setMaximum(maximum);
            }
            placesSpinner.setToolTipText("Plazas disponibles: " + available);
            availablePlacesLabel.setText("Disponibles: " + available);
        } finally {
            updatingCapacityLimit = false;
        }
    }

    protected void showCapacityError(String message) {
        JOptionPane.showMessageDialog(this, message, "Capacidad del cursillo", JOptionPane.ERROR_MESSAGE);
    }

    private void saveCourse() {
        updateSaveButton();
        if (!saveButton.isEnabled()) return;
        saveButton.setEnabled(false);
        try {
            Course course = getCapacityRequest();
            course.setName(nameField.getText().trim());
            course.setDescription(descriptionField.getText().trim());
            course.setTrainer((Employee) trainerComboBox.getSelectedItem());
            courseService.createCourse(course);
            clearForm();
            JOptionPane.showMessageDialog(this, "El cursillo se ha creado correctamente.",
                    "Cursillo creado", JOptionPane.INFORMATION_MESSAGE);
        } catch (RuntimeException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage(), "Error al crear el cursillo",
                    JOptionPane.ERROR_MESSAGE);
        } finally {
            updateSaveButton();
        }
    }

    private void clearForm() {
        loadingData = true;
        try {
            nameField.setText("");
            descriptionField.setText("");
            for (JCheckBox checkBox : dayCheckBoxes) {
                checkBox.setSelected(false);
            }
            startDatePicker.clear();
            endDatePicker.clear();
            startTimePicker.clear();
            endTimePicker.clear();
            ((SpinnerNumberModel) placesSpinner.getModel()).setMaximum(null);
            placesSpinner.setValue(1);
            trainerComboBox.setSelectedIndex(-1);
            facilityComboBox.setSelectedIndex(-1);
        } finally {
            loadingData = false;
        }
    }

    private Course getCapacityRequest() {
        Course course = new Course();
        course.setFacility((Facility) facilityComboBox.getSelectedItem());
        course.setStartDate(startDatePicker.getDate());
        course.setEndDate(endDatePicker.getDate());
        course.setStartTime(startTimePicker.getTime());
        course.setEndTime(endTimePicker.getTime());
        course.setMaxPlaces(Integer.parseInt(getPlacesField().getText()));
        EnumSet<DayOfWeek> days = EnumSet.noneOf(DayOfWeek.class);
        for (int i = 0; i < dayCheckBoxes.size(); i++) {
            if (dayCheckBoxes.get(i).isSelected()) days.add(DayOfWeek.of(i + 1));
        }
        course.setDaysOfWeek(days);
        return course;
    }

    @Override
    public void onShow(Employee employee) {
        loadingData = true;
        try {
            ComboUtil.resetComboValues(facilityComboBox,
                    Factories.service.createFacilityService().getAllFacilities());
            facilityComboBox.setSelectedIndex(-1);
            ComboUtil.resetComboValues(trainerComboBox,
                    Factories.service.createEmployeeService().findAllEmployees().stream()
                            .filter(trainer -> trainer.isActive() && trainer.getRole() == Role.TRAINER).toList());
            trainerComboBox.setSelectedIndex(-1);
        } catch (RuntimeException exception) {
            saveButton.setEnabled(false);
            JOptionPane.showMessageDialog(this, exception.getMessage(), "Error al cargar los datos",
                    JOptionPane.ERROR_MESSAGE);
        } finally {
            loadingData = false;
            updateSaveButton();
        }
    }

    private boolean hasValidPlaces() {
        try {
            return Integer.parseInt(getPlacesField().getText()) > 0;
        } catch (NumberFormatException exception) {
            return false;
        }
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
        return SCREEN_NAME;
    }
}
