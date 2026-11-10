package ips.clubmanagement.ui.member.map;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Course;
import ips.clubmanagement.model.entity.Facility;
import ips.clubmanagement.model.entity.Member;
import ips.clubmanagement.model.entity.Reservation;
import ips.clubmanagement.model.service.course.CourseService;
import ips.clubmanagement.model.service.facilty.FacilityService;
import ips.clubmanagement.model.service.reservation.ReservationService;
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

    private final static FacilityService facilityService = Factories.service.createFacilityService();
    private final static ReservationService reservationService = Factories.service.createReservationService();
    private final static CourseService courseService = Factories.service.createCourseService();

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
        this.facilitySidePanel = new FacilitySidePanel(f -> this.javaBridge.highlight(f.getAlias()));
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
        return "Plano interactivo de las instalaciones";
    }

    @Override
    public void onShow(Member m) {
        refresh(m);
    }

    /**
     * For hosts that have no member (e.g. employees): same map, but without
     * the "reserved for today" filter, which only makes sense for a member.
     */
    public void showWithoutMember() {
        refresh(null);
    }

    /**
     * @param m Member whose reservations feed the "reserved for today" filter, or null for no filter
     */
    private void refresh(Member m) {
        // The UI is lazy: make sure it exists before touching its components
        getCenterPanel();

        setFacilitiesWithSupport(GeoJsonFetcher.fetchFacilityData().keySet());
        setReservedForToday(m);
        setCoursesByFacility();
        setReservationsByFacility();

        getReservedCheckBox().setVisible(m != null);

        this.getFacilityCombo().setChoices(facilitiesWithSupport.values());
        getReservedCheckBox().setSelected(false);
        toggleReservedForToday(false);
        getFacilitySidePanel().setVisible(false);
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
        // No member -> no reservations to look up (and nothing to filter by)
        if(m == null) {
            this.facilitiesForToday = Map.of();
            return;
        }

        var reservedForToday =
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