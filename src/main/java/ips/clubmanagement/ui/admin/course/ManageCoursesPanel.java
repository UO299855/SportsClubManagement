package ips.clubmanagement.ui.admin.course;

import com.github.lgooddatepicker.components.TimePicker;
import com.github.lgooddatepicker.components.TimePickerSettings;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Course;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Facility;
import ips.clubmanagement.model.entity.Member;
import ips.clubmanagement.model.entity.Role;
import ips.clubmanagement.model.service.ClubOpeningHours;
import ips.clubmanagement.model.service.course.CourseService;
import ips.clubmanagement.ui.component.ThemeAwareDatePicker;
import ips.clubmanagement.ui.contract.AbstractTerminalScreen;
import ips.clubmanagement.ui.contract.HostPanel;
import ips.clubmanagement.ui.util.ComboUtil;
import ips.clubmanagement.ui.util.PanelUtil;


import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.NumberFormatter;
import java.awt.*;
import java.time.DayOfWeek;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.EnumSet;

public class ManageCoursesPanel extends AbstractTerminalScreen<Employee> {

    public static final String SCREEN_NAME = "Gestionar cursillos";
    private static final String NEW_COURSE = "Nuevo cursillo";

    private JPanel centerPanel;
    private JPanel courseInformationPanel;
    private final Course newCourse = new Course();
    private final JComboBox<Course> courseComboBox = new JComboBox<>();
    private final JTextField nameField = new JTextField(20);
    private final JComboBox<String> sportComboBox = new JComboBox<>(new String[]{
            "Aquagym", "Baloncesto", "Entrenamiento funcional", "Fútbol", "Natación",
            "Pádel", "Pilates", "Tenis", "Voleibol", "Yoga"
    });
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
    private final JScrollPane waitingListScroll = new JScrollPane(waitingList);
    private final JLabel waitingListLabel = new JLabel("Lista de espera:");
    private final JLabel availablePlacesLabel = new JLabel(" ");
    private final JButton saveButton = new JButton("Guardar");
    private final JButton enrolledMembersButton = new JButton("Ver socios inscritos");
    private final CourseService courseService = Factories.service.createCourseService();
    private boolean loadingData;
    private List<Employee> availableTrainers = List.of();
    private List<Facility> availableFacilities = List.of();

    public ManageCoursesPanel(HostPanel<Employee> parent) {
        super(parent);
        initializePanel();
        initializeListeners();
        updateFormState();
    }

    private void initializePanel() {
        JPanel panel = getCenterPanel();
        panel.setLayout(new BorderLayout(0, 20));
        panel.setBorder(new EmptyBorder(20, 20, 20, 20));

        JPanel content = new JPanel(new BorderLayout(0, 20)) {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(700, super.getPreferredSize().height);
            }
        };

        JPanel selector = new JPanel(new BorderLayout(0, 8));
        selector.add(new JLabel("Cursillo:"), BorderLayout.NORTH);
        newCourse.setName(NEW_COURSE);
        courseComboBox.addItem(newCourse);
        ComboUtil.setComboBoxDisplay(courseComboBox, Course::getName);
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
        addDetail(details, "Deporte:", sportComboBox);
        sportComboBox.setToolTipText("Selecciona un deporte");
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
        getPlacesField().setHorizontalAlignment(JTextField.LEFT);
        NumberFormatter placesFormatter = (NumberFormatter) getPlacesField().getFormatter();
        placesFormatter.setAllowsInvalid(true);
        placesFormatter.setCommitsOnValidEdit(true);
        addDetail(details, "Número de plazas:", placesSpinner);
        addDetail(details, "Entrenador:", trainerComboBox);
        addDetail(details, "Instalación:", facilityComboBox);
        ComboUtil.setComboBoxDisplay(trainerComboBox, Employee::getName);
        ComboUtil.setComboBoxDisplay(facilityComboBox,
                facility -> facility.getName() + " (aforo: " + facility.getCapacity() + ")");

        JPanel formActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        saveButton.setEnabled(false);
        formActions.add(saveButton);
        addDetail(details, "", formActions);

        JPanel information = new JPanel(new BorderLayout(0, 20));
        information.add(details, BorderLayout.NORTH);
        information.add(createWaitingListPanel(), BorderLayout.CENTER);
        content.add(information, BorderLayout.CENTER);

        JPanel wrapper = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        wrapper.add(content);
        panel.add(PanelUtil.scrollFromSpeed(wrapper, 48), BorderLayout.CENTER);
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
        settings.generatePotentialMenuTimes(TimePickerSettings.TimeIncrement.OneHour,
                ClubOpeningHours.OPENING_TIME, ClubOpeningHours.CLOSING_TIME);
        TimePicker picker = new TimePicker(settings);
        settings.setVetoPolicy(time -> !time.isBefore(ClubOpeningHours.OPENING_TIME)
                && !time.isAfter(ClubOpeningHours.CLOSING_TIME)
                && time.getMinute() == 0 && time.getSecond() == 0 && time.getNano() == 0);
        return picker;
    }

    private JFormattedTextField getPlacesField() {
        return ((JSpinner.NumberEditor) placesSpinner.getEditor()).getTextField();
    }

    private JPanel createWaitingListPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        courseInformationPanel = panel;
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("Inscripciones"),
                new EmptyBorder(10, 10, 10, 10)));
        panel.setVisible(false);
        JPanel enrolledControls = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        enrolledControls.add(enrolledMembersButton);
        JPanel controls = new JPanel(new GridLayout(0, 1, 0, 8));
        controls.add(availablePlacesLabel);
        controls.add(enrolledControls);
        controls.add(waitingListLabel);
        panel.add(controls, BorderLayout.NORTH);

        waitingList.setVisibleRowCount(5);
        waitingList.setEnabled(false);
        waitingListScroll.getVerticalScrollBar().setUnitIncrement(48);
        panel.add(waitingListScroll, BorderLayout.CENTER);
        return panel;
    }

    private void addDetail(JPanel panel, String label, JComponent field) {
        panel.add(new JLabel(label));
        panel.add(field);
    }

    private void initializeListeners() {
        saveButton.addActionListener(event -> saveCourse());
        enrolledMembersButton.addActionListener(event -> showEnrolledMembers());
        courseComboBox.addActionListener(event -> updateFormState());
        sportComboBox.addActionListener(event -> updateSaveButton());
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
        if (loadingData) return;
        Course selected = (Course) courseComboBox.getSelectedItem();
        enrolledMembersButton.setEnabled(selected != null && selected.getId() != null);
        courseInformationPanel.setVisible(selected != null && selected.getId() != null);
        boolean newCourse = selected == this.newCourse;
        if (newCourse) clearForm();
        loadingData = true;
        try {
            if (newCourse) {
                ComboUtil.resetComboValues(trainerComboBox, availableTrainers);
                ComboUtil.resetComboValues(facilityComboBox, availableFacilities);
                trainerComboBox.setSelectedIndex(-1);
                facilityComboBox.setSelectedIndex(-1);
            } else if (selected != null) {
                nameField.setText(selected.getName());
                sportComboBox.setSelectedItem(selected.getSport());
                descriptionField.setText(selected.getDescription());
                startDatePicker.setDate(selected.getStartDate());
                endDatePicker.setDate(selected.getEndDate());
                startTimePicker.setTime(selected.getStartTime());
                endTimePicker.setTime(selected.getEndTime());
                placesSpinner.setValue(selected.getMaxPlaces());
                for (int i = 0; i < dayCheckBoxes.size(); i++) {
                    dayCheckBoxes.get(i).setSelected(selected.getDaysOfWeek().contains(DayOfWeek.of(i + 1)));
                }
                ComboUtil.resetComboValues(trainerComboBox, List.of(selected.getTrainer()));
                ComboUtil.resetComboValues(facilityComboBox, List.of(selected.getFacility()));
                trainerComboBox.setSelectedItem(selected.getTrainer());
                facilityComboBox.setSelectedItem(selected.getFacility());
            }
        } finally {
            loadingData = false;
        }
        nameField.setEnabled(newCourse);
        sportComboBox.setEnabled(newCourse);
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
        loadWaitingList();
        updateSaveButton();
    }

    private void loadWaitingList() {
        if (loadingData) return;
        waitingList.setListData(new String[0]);
        waitingListScroll.setVisible(false);
        waitingListLabel.setText("Lista de espera:");
        availablePlacesLabel.setText(" ");
        Course selected = (Course) courseComboBox.getSelectedItem();
        if (selected == null || selected.getId() == null) {
            waitingList.setEnabled(false);
            return;
        }
        try {
            CourseService.WaitingList state = courseService.getWaitingList(selected.getId());
            availablePlacesLabel.setText("Plazas libres: " + state.availablePlaces());
            waitingList.setEnabled(true);
            DateTimeFormatter format = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
            String[] rows = state.members().stream()
                    .map(member -> member.position() + ". " + member.memberName()
                            + " — Solicitud: " + member.requestedAt().format(format))
                    .toArray(String[]::new);
            waitingList.setListData(rows);
            waitingListLabel.setText(rows.length == 0
                    ? "Lista de espera: No hay socios en espera" : "Lista de espera:");
            waitingListScroll.setVisible(rows.length > 0);
        } catch (RuntimeException exception) {
            waitingList.setEnabled(false);
            waitingListLabel.setText("Lista de espera: No disponible");
            JOptionPane.showMessageDialog(hostPanel.getParentWindow(), exception.getMessage(), "Error al cargar la lista de espera",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showEnrolledMembers() {
        Course selected = (Course) courseComboBox.getSelectedItem();
        if (selected == null || selected.getId() == null) return;
        try {
            List<Member> members = courseService.findEnrolledMembers(selected.getId());
            if (members.isEmpty()) {
                JOptionPane.showMessageDialog(hostPanel.getParentWindow(), "No hay socios inscritos en este cursillo.",
                        "Socios inscritos", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            String[] names = members.stream()
                    .map(member -> member.getName() + (member.getNif() == null || member.getNif().isBlank()
                            ? "" : " — NIF: " + member.getNif()))
                    .toArray(String[]::new);
            JList<String> list = new JList<>(names);
            list.setVisibleRowCount(Math.min(names.length, 10));
            JScrollPane scroll = new JScrollPane(list);
            scroll.getVerticalScrollBar().setUnitIncrement(48);
            scroll.setPreferredSize(new Dimension(350, Math.min(names.length, 10) * 24 + 10));
            JOptionPane.showMessageDialog(hostPanel.getParentWindow(), scroll,
                    "Socios inscritos en " + selected.getName(), JOptionPane.PLAIN_MESSAGE);
        } catch (RuntimeException exception) {
            JOptionPane.showMessageDialog(hostPanel.getParentWindow(), exception.getMessage(),
                    "Error al consultar socios inscritos", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void updateSaveButton() {
        if (loadingData) {
            saveButton.setEnabled(false);
            return;
        }
        boolean ready = courseComboBox.getSelectedItem() == newCourse
                && !nameField.getText().isBlank()
                && sportComboBox.getSelectedItem() != null
                && dayCheckBoxes.stream().anyMatch(JCheckBox::isSelected)
                && !startTimePicker.getComponentTimeTextField().getText().isBlank()
                && !endTimePicker.getComponentTimeTextField().getText().isBlank()
                && !startDatePicker.getComponentDateTextField().getText().isBlank()
                && !endDatePicker.getComponentDateTextField().getText().isBlank()
                && !getPlacesField().getText().isBlank()
                && trainerComboBox.getSelectedItem() != null
                && facilityComboBox.getSelectedItem() != null;
        saveButton.setEnabled(ready);
    }

    private void saveCourse() {
        updateSaveButton();
        if (!saveButton.isEnabled()) return;
        saveButton.setEnabled(false);
        try {
            validateInputFormat();
            Course course = getCapacityRequest();
            course.setName(nameField.getText().trim());
            course.setSport((String) sportComboBox.getSelectedItem());
            course.setDescription(descriptionField.getText().trim());
            course.setTrainer((Employee) trainerComboBox.getSelectedItem());
            courseService.createCourse(course);
            loadCourses();
            clearForm();
            JOptionPane.showMessageDialog(hostPanel.getParentWindow(), "El cursillo se ha creado correctamente.",
                    "Cursillo creado", JOptionPane.INFORMATION_MESSAGE);
        } catch (RuntimeException exception) {
            JOptionPane.showMessageDialog(hostPanel.getParentWindow(), exception.getMessage(), "Error al crear el cursillo",
                    JOptionPane.ERROR_MESSAGE);
        } finally {
            updateSaveButton();
        }
    }

    private void clearForm() {
        loadingData = true;
        try {
            nameField.setText("");
            sportComboBox.setSelectedIndex(-1);
            descriptionField.setText("");
            for (JCheckBox checkBox : dayCheckBoxes) {
                checkBox.setSelected(false);
            }
            startDatePicker.clear();
            endDatePicker.clear();
            startTimePicker.clear();
            endTimePicker.clear();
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
            availableFacilities = Factories.service.createFacilityService().getAllFacilities();
            availableTrainers = Factories.service.createEmployeeService().findAllEmployees().stream()
                    .filter(trainer -> trainer.isActive() && trainer.getRole() == Role.TRAINER).toList();
            loadCourses();
        } catch (RuntimeException exception) {
            saveButton.setEnabled(false);
            JOptionPane.showMessageDialog(hostPanel.getParentWindow(), exception.getMessage(), "Error al cargar los datos",
                    JOptionPane.ERROR_MESSAGE);
        } finally {
            loadingData = false;
            updateFormState();
        }
    }

    private void loadCourses() {
        boolean wasLoading = loadingData;
        loadingData = true;
        try {
            List<Course> courses = courseService.findAllCourses();
            courseComboBox.removeAllItems();
            courseComboBox.addItem(newCourse);
            for (Course course : courses) {
                courseComboBox.addItem(course);
                String sport = course.getSport();
                if (sport != null && !sport.isBlank()
                        && ((DefaultComboBoxModel<String>) sportComboBox.getModel()).getIndexOf(sport) < 0) {
                    sportComboBox.addItem(sport);
                }
            }
            courseComboBox.setSelectedItem(newCourse);
        } finally {
            loadingData = wasLoading;
        }
    }

    private void validateInputFormat() {
        if (!startDatePicker.isTextFieldValid() || !endDatePicker.isTextFieldValid()
                || startDatePicker.getDate() == null || endDatePicker.getDate() == null) {
            throw new BusinessException("Introduce fechas de inicio y fin válidas.");
        }
        if (!startTimePicker.isTextFieldValid() || !endTimePicker.isTextFieldValid()
                || startTimePicker.getTime() == null || endTimePicker.getTime() == null) {
            throw new BusinessException("Introduce horas en punto entre las " + ClubOpeningHours.OPENING_TIME
                    + " y las " + ClubOpeningHours.CLOSING_TIME + ".");
        }
        try {
            Integer.parseInt(getPlacesField().getText());
        } catch (NumberFormatException exception) {
            throw new BusinessException("El número de plazas debe ser un número entero válido.");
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
        return SCREEN_NAME;
    }
}
