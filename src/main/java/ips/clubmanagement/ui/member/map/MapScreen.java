package ips.clubmanagement.ui.member.map;

import ips.clubmanagement.db.tdg.incident.RepairOrderGateway;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Course;
import ips.clubmanagement.model.entity.Facility;
import ips.clubmanagement.model.entity.Member;
import ips.clubmanagement.model.entity.Reservation;
import ips.clubmanagement.model.entity.Schedule;
import ips.clubmanagement.model.service.course.CourseService;
import ips.clubmanagement.model.service.facilty.FacilityService;
import ips.clubmanagement.model.service.reservation.ReservationService;
import ips.clubmanagement.model.service.incident.IncidentService;
import ips.clubmanagement.model.service.rental.RentalService;
import ips.clubmanagement.model.entity.rental.RentalStatus;
import ips.clubmanagement.model.type.TimeInterval;
import ips.clubmanagement.ui.component.SearchableCombo;
import ips.clubmanagement.ui.contract.AbstractTerminalScreen;
import ips.clubmanagement.ui.contract.HostPanel;
import ips.clubmanagement.ui.util.ComboUtil;
import ips.clubmanagement.ui.util.GbcUtil;
import ips.clubmanagement.util.CollectionsUtil;
import javafx.embed.swing.JFXPanel;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class MapScreen extends AbstractTerminalScreen<Member> {

    public static final String SCREEN_NAME = "Plano interactivo de las instalaciones";

    private final static FacilityService facilityService = Factories.service.createFacilityService();
    private final static ReservationService reservationService = Factories.service.createReservationService();
    private final static CourseService courseService = Factories.service.createCourseService();
    private final static RentalService rentalService = Factories.service.createRentalService();
    private final static IncidentService incidentService = Factories.service.forIncident();

    private final JavaBridge javaBridge = new JavaBridge(this);
    private Map<String, Facility> facilitiesWithSupport;
    private Map<String, Facility> facilitiesForToday;
    private Map<String, List<Course>> coursesByFacility;
    private Map<String, List<Reservation>> reservationsByFacility;


    private JPanel mainPanel;
    private JFXPanel fxPanel;
    private SearchableCombo<Facility> facilityCombo;
    private FacilitySidePanel facilitySidePanel;
    private JCheckBox reservedCheckBox;


    public MapScreen(HostPanel<Member> parent) {
        super(parent);
        getCenterPanel();
    }

    private boolean isDummy(Member m) {
        return m == null || m.getId() == null;
    }

    @Override
    public JPanel getCenterPanel() {
        if (mainPanel != null) return mainPanel;

        mainPanel = new JPanel(new BorderLayout());
        fxPanel = new JFXPanel();
        fxPanel.setPreferredSize(new Dimension(800, 600));

        this.javaBridge.loadWebView(fxPanel);

        mainPanel.add(getWrapperPanel(), BorderLayout.CENTER);
        mainPanel.add(getPanelNorth(), BorderLayout.NORTH);
        return mainPanel;
    }

    private JPanel getWrapperPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.add(
                fxPanel,
                GbcUtil.hSplit(.75, 0,0)
        );
        panel.add(
                getFacilitySidePanel(),
                GbcUtil.hSplit(.25, 0, 1)
        );
        return panel;
    }

    private FacilitySidePanel getFacilitySidePanel() {
        if(this.facilitySidePanel != null) return this.facilitySidePanel;
        this.facilitySidePanel = new FacilitySidePanel(
                f -> this.javaBridge.highlight(f.getAlias()), this::externalOccupiedIntervals);
        return this.facilitySidePanel;
    }

    private JPanel getPanelNorth() {
        JPanel panel = new JPanel();
        JButton button = new JButton("Resetear vista");
        button.addActionListener( e ->
                this.javaBridge.zoomToBounds()
        );
        panel.add(button);
        panel.add(getFacilityCombo());
        panel.add(getReservedCheckBox());
        return panel;
    }

    private JCheckBox getReservedCheckBox() {
        if(this.reservedCheckBox != null) return this.reservedCheckBox;
        this.reservedCheckBox = new JCheckBox("Solo instalaciones reservadas para hoy");
        this.reservedCheckBox.addActionListener(e ->
                toggleReservedForToday(this.reservedCheckBox.isSelected())
        );
        return this.reservedCheckBox;
    }

    private SearchableCombo<Facility> getFacilityCombo() {
        if(this.facilityCombo != null) return this.facilityCombo;
        this.facilityCombo = new SearchableCombo<>(Facility::getName);
        ComboUtil.onSelect(facilityCombo, f -> {
            if (f != null) {
                ComboUtil.deselectCombo(getFacilityCombo());
                this.javaBridge.highlight(f.getAlias());
                showSideInfo(f);
            }
        });
        return  this.facilityCombo;
    }

    @Override
    public String getScreenTitle() {
        return SCREEN_NAME;
    }

    @Override
    public void onShow(Member m) {
        setFacilitiesWithSupport(GeoJsonFetcher.fetchFacilityData().keySet());
        setReservedForToday(m);
        setCoursesByFacility();
        setReservationsByFacility();

        this.getFacilityCombo().setChoices(facilitiesWithSupport.values());
        this.reservedCheckBox.setSelected(false);
        toggleReservedForToday(false);
        getFacilitySidePanel().setVisible(false);
        getReservedCheckBox().setVisible(!isDummy(m));
    }

    private void setReservationsByFacility() {
        this.reservationsByFacility =
                CollectionsUtil.toMap(
                        this.facilitiesWithSupport.values().stream(),
                        Facility::getAlias,
                        f -> reservationService.reservationsForFacility(f.getId())
                );
    }

    private void setCoursesByFacility() {
        this.coursesByFacility = CollectionsUtil.toMap(
                courseService
                        .findAllCourses()
                        .stream()
                        .filter(c ->
                                c.getFacility() != null
                                        && this.facilitiesWithSupport.containsKey(c.getFacility().getAlias())
                        ).collect(Collectors.groupingBy(
                                c -> c.getFacility().getAlias()
                        )).entrySet()
                        .stream()
                        .filter(e -> this.facilitiesWithSupport.containsKey(e.getKey()))
        );
    }

    private void setFacilitiesWithSupport(Set<String> supportedAliases) {
        this.facilitiesWithSupport = CollectionsUtil.toMap(
                facilityService.getAllFacilities()
                        .stream()
                        .filter(f -> supportedAliases.contains(f.getAlias())),
                Facility::getAlias
        );
    }

    private void toggleReservedForToday(boolean onlyToday) {
        Map<String,Facility> referenceFacilityMap = onlyToday ? this.facilitiesForToday : this.facilitiesWithSupport;
        this.javaBridge.jsMapLoadFacilities(referenceFacilityMap.keySet());
        this.getFacilityCombo().setChoices(referenceFacilityMap.values());

        var sideSelected = this.getFacilitySidePanel().getSelectedFacility();
        if(sideSelected == null || !referenceFacilityMap.containsKey(sideSelected.getAlias())) {
            getFacilitySidePanel().setVisible(false);
        }
    }

    private void setReservedForToday(Member m) {
        var reservedForToday =
            isDummy(m)  ? Set.of() :
                reservationService.reservationsForMember(m.getId())
                        .stream()
                        .filter(r -> r.getStart().toLocalDate().equals(LocalDate.now()))
                        .map(r -> r.getFacility().getId())
                        .collect(Collectors.toSet());

        this.facilitiesForToday = CollectionsUtil.toMap(
                this.facilitiesWithSupport.entrySet().stream()
                        .filter(e -> reservedForToday.contains(e.getValue().getId()))
        );
    }

    private void showSideInfo(Facility f) {
        this.facilitySidePanel.showInfo(
                f,
                coursesByFacility.get(f.getAlias()),
                reservationsByFacility.get(f.getAlias())
        );
    }

    private List<TimeInterval> externalOccupiedIntervals(Facility facility, LocalDate date) {
        var rentals = rentalService.findRentals(facility.getId(), date, null).stream()
                .filter(r -> r.status() == RentalStatus.CONFIRMED
                        || r.status() == RentalStatus.PENDING_INSPECTION)
                .map(r -> new TimeInterval(r.start().toLocalTime(), r.end().toLocalTime()))
                .toList();

        var repairs = incidentService.findOpenRepairsForFacilityOn(facility.getId(), date).stream()
                .map(r -> displayedRepairInterval(r, date))
                .filter(java.util.Objects::nonNull)
                .toList();

        return java.util.stream.Stream.concat(rentals.stream(), repairs.stream()).toList();
    }

    private TimeInterval displayedRepairInterval(
            RepairOrderGateway.FacilityRepairDto repair,
            LocalDate date) {
        var start = repair.startsAt().toLocalDate().isBefore(date)
                ? Schedule.OPENING_TIME : repair.startsAt().toLocalTime();
        var end = repair.estimatedEndAt() == null || repair.estimatedEndAt().toLocalDate().isAfter(date)
                ? Schedule.CLOSING_TIME : repair.estimatedEndAt().toLocalTime();
        var clippedStart = start.isBefore(Schedule.OPENING_TIME) ? Schedule.OPENING_TIME : start;
        var clippedEnd = end.isAfter(Schedule.CLOSING_TIME) ? Schedule.CLOSING_TIME : end;
        return clippedStart.isBefore(clippedEnd) ? new TimeInterval(clippedStart, clippedEnd) : null;
    }


    void repaintMap() {
        this.fxPanel.repaint();
    }

    void onFacilityClick(String facilityAlias) {
        var clickedFacility = this.facilitiesWithSupport.getOrDefault(facilityAlias, null);
        if(clickedFacility != null) {
            showSideInfo(clickedFacility);
        }
    }
}
