package ips.clubmanagement.ui.member.map;

import com.github.lgooddatepicker.components.DatePicker;
import com.github.lgooddatepicker.components.DatePickerSettings;
import ips.clubmanagement.model.entity.Course;
import ips.clubmanagement.model.entity.Facility;
import ips.clubmanagement.model.entity.Reservation;
import ips.clubmanagement.model.entity.Schedule;
import ips.clubmanagement.model.type.TimeInterval;
import ips.clubmanagement.ui.component.SchedulePanel;
import ips.clubmanagement.ui.component.ThemeAwareDatePicker;
import ips.clubmanagement.ui.util.LabelUtil;
import ips.clubmanagement.ui.util.PanelUtil;
import ips.clubmanagement.util.DateUtil;

import javax.swing.*;
import java.awt.*;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.function.Consumer;
import java.util.function.BiFunction;
import java.util.List;
import java.util.stream.Stream;

class FacilitySidePanel extends JPanel {

    private final static String EMPTY_SCREEN = "EMPTY";
    private final static String INFO_SCREEN = "INFO";

    private final FacilityScheduleSplitter splitter = new FacilityScheduleSplitter();
    private final BiFunction<Facility, LocalDate, List<TimeInterval>> externalIntervalsProvider;

    private JLabel facilityNameLabel;
    private JLabel facilityCapacityLabel;
    private final CardLayout cardLayout;
    private Facility selectedFacility;
    private List<Course> courses = List.of();
    private List<Reservation> reservations = List.of();
    private DatePicker datePicker;
    private SchedulePanel schedulePanel;

    public FacilitySidePanel(Consumer<Facility> showInMap,
                             BiFunction<Facility, LocalDate, List<TimeInterval>> externalIntervalsProvider) {
        this.externalIntervalsProvider = externalIntervalsProvider;
        this.cardLayout = new CardLayout();
        setLayout(cardLayout);
        add(getContent(showInMap), INFO_SCREEN);
        add(new JPanel(), EMPTY_SCREEN);
    }

    private JPanel getContent(Consumer<Facility> showInMap) {
        var panel = new JPanel(new BorderLayout());
        panel.add(getInfoPanel(), BorderLayout.NORTH);
        panel.add(getCenterPanel(), BorderLayout.CENTER);
        panel.add(getPanelSouth(showInMap), BorderLayout.SOUTH);
        return panel;
    }

    private JPanel getCenterPanel() {
        JPanel mainPanel = new JPanel(new BorderLayout());

        JPanel north = PanelUtil.panelBoxY();
        mainPanel.add(north, BorderLayout.NORTH);
        north.add(new JLabel("Mostrar disponibilidad para el día: "));
        north.add(getDatePicker());

        mainPanel.add(getSchedulePanel(), BorderLayout.CENTER);

        return mainPanel;
    }

    private SchedulePanel getSchedulePanel() {
        if(this.schedulePanel != null) return this.schedulePanel;
        this.schedulePanel = new SchedulePanel();
        return this.schedulePanel;
    }

    private DatePicker getDatePicker() {
        if(this.datePicker != null) return this.datePicker;
        this.datePicker = new ThemeAwareDatePicker();

        DatePickerSettings settings = new DatePickerSettings();
        settings.setFormatForDatesCommonEra("dd/MM/yyyy");
        this.datePicker = new ThemeAwareDatePicker(settings);
        datePicker.setDate(LocalDate.now());

        // Only allow dates for today or later
        settings.setVetoPolicy(date -> !date.isBefore(LocalDate.now()));
        // No 'Delete' button
        settings.setAllowEmptyDates(false);

        // Listener to pick the date
        this.datePicker.addDateChangeListener(event -> {
            onDateSelect(event.getNewDate());

        });
        return this.datePicker;
    }

    private void onDateSelect(LocalDate date) {
        getSchedulePanel().updateSchedules(this.splitter.facilityAvailableOn(date));
    }

    private JPanel getInfoPanel() {
        JPanel panel = PanelUtil.panelBoxY();
        panel.add(getFacilityNameLabel());
        panel.add(getFacilityCapacityLabel());
        return panel;
    }

    private JLabel getFacilityCapacityLabel() {
        if(this.facilityCapacityLabel != null) return this.facilityCapacityLabel;
        facilityCapacityLabel = LabelUtil.createStyled("", 12);
        return this.facilityCapacityLabel;
    }

    private JLabel getFacilityNameLabel() {
        if(this.facilityNameLabel != null) return this.facilityNameLabel;
        facilityNameLabel = LabelUtil.centerLabel(
                LabelUtil.createStyledLabel(new JLabel(), 15, true)
        );
        return this.facilityNameLabel;
    }

    private JPanel getPanelSouth(Consumer<Facility> showInMap) {
        JPanel panel = new JPanel();
        JButton showInMapButton = new JButton("Mostrar en el mapa");
        showInMapButton.addActionListener(e -> showInMap.accept(this.selectedFacility));
        panel.add(showInMapButton);
        return panel;
    }

    void showInfo(Facility facility, List<Course> courses, List<Reservation> reservations) {
        this.selectedFacility = facility;
        this.courses = courses;
        this.reservations = reservations;


        getFacilityNameLabel().setText(selectedFacility.getName());
        getFacilityCapacityLabel().setText(String.format(
                "Aforo: %d personas", facility.getCapacity()
        ));

        onDateSelect(getDatePicker().getDate());

        setVisible(true);
    }

    Facility getSelectedFacility() {
        return this.selectedFacility;
    }

    @Override
    public void setVisible(boolean visible) {
        this.cardLayout.show(this,
            visible ? INFO_SCREEN : EMPTY_SCREEN
        );
    }

    private class FacilityScheduleSplitter {

        public List<TimeInterval> facilityAvailableOn(LocalDate date) {
            // Not opened on Sundays
            if(date.getDayOfWeek().equals(DayOfWeek.SUNDAY)) return List.of();

            return new TimeInterval(
                    Schedule.OPENING_TIME,
                    Schedule.CLOSING_TIME
            ).getFreeIntervals(getOccupiedIntervals(date));
        }

        private List<TimeInterval> getOccupiedIntervals(LocalDate date) {
            var relevantCourses = courses
                    .stream()
                    .filter(c -> DateUtil.isBetweenDates(date, c.getStartDate(), c.getEndDate()))
                    .filter(c -> c.getDaysOfWeek().contains(date.getDayOfWeek()));

            var relevantReservations = reservations
                    .stream()
                    .filter(r -> r.getStart().toLocalDate().equals(date));

            var externalIntervals = externalIntervalsProvider.apply(selectedFacility, date);
            return Stream.concat(getIntervalsFromStreams(relevantCourses, relevantReservations).stream(),
                    externalIntervals.stream()).toList();
        }

        private List<TimeInterval> getIntervalsFromStreams(Stream<Course> courseStream,
                   Stream<Reservation> reservationStream) {

            var intervalsFromCourses = courseStream
                    .map(c -> new TimeInterval(c.getStartTime(), c.getEndTime()));

            var intervalsFromReservations = reservationStream
                    .map(r -> new TimeInterval(
                            r.getStart().toLocalTime(),
                            r.getStart().toLocalTime().plusHours(r.getDurationHours()))
                    );

            return Stream.concat(
                    intervalsFromCourses,
                    intervalsFromReservations
            ).toList();
        }
    }
}
