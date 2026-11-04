package ips.clubmanagement.ui.member.map;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Facility;
import ips.clubmanagement.model.entity.Member;
import ips.clubmanagement.model.service.facilty.FacilityService;
import ips.clubmanagement.model.service.reservation.ReservationService;
import ips.clubmanagement.ui.component.SearchableCombo;
import ips.clubmanagement.ui.contract.AbstractReturnScreen;
import ips.clubmanagement.ui.contract.ParentScreen;
import ips.clubmanagement.ui.util.ComboUtil;
import ips.clubmanagement.ui.util.DialogUtil;
import ips.clubmanagement.util.CollectionsUtil;
import javafx.embed.swing.JFXPanel;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class MapScreen extends AbstractReturnScreen<Member> {

    private final static FacilityService facilityService = Factories.service.createFacilityService();
    private final static ReservationService reservationService = Factories.service.createReservationService();

    private final JavaBridge javaBridge = new JavaBridge(this);
    private Map<String, Facility> facilitiesWithSupport;
    private Map<String, Facility> facilitiesForToday;


    private JPanel mainPanel;
    private JFXPanel fxPanel;
    private SearchableCombo<Facility> facilityCombo;
    private FacilitySidePanel facilitySidePanel;
    private JCheckBox reservedCheckBox;


    public MapScreen(ParentScreen<Member> parent) {
        super(parent,true); initCenterPanel();
    }

    @Override
    protected JPanel getCenterPanel() {
        if (mainPanel != null) return mainPanel;

        mainPanel = new JPanel(new BorderLayout());
        fxPanel = new JFXPanel();
        fxPanel.setPreferredSize(new Dimension(800, 600));

        this.javaBridge.loadWebView(fxPanel);

        mainPanel.add(fxPanel, BorderLayout.CENTER);
        mainPanel.add(getPanelNorth(), BorderLayout.NORTH);
        mainPanel.add(
                getFacilitySidePanel(),
                BorderLayout.EAST
        );
        return mainPanel;
    }

    private FacilitySidePanel getFacilitySidePanel() {
        if(this.facilitySidePanel != null) return this.facilitySidePanel;
        this.facilitySidePanel = new FacilitySidePanel(f -> this.javaBridge.highlight(f.getAlias()));
        return this.facilitySidePanel;
    }

    private JPanel getPanelNorth() {
        JPanel panel = new JPanel();
        JButton button = new JButton("Resetear vista");
        button.addActionListener( e -> {
            this.javaBridge.zoomToBounds();
        });
        panel.add(button);
        panel.add(getFacilityCombo());
        panel.add(getReservedCheckBox());
        return panel;
    }

    private JCheckBox getReservedCheckBox() {
        if(this.reservedCheckBox != null) return this.reservedCheckBox;
        this.reservedCheckBox = new JCheckBox("Solo instalaciones reservadas para hoy");
        this.reservedCheckBox.addActionListener(e -> {
            toggleReservedForToday(this.reservedCheckBox.isSelected());
        });
        return this.reservedCheckBox;
    }

    private SearchableCombo<Facility> getFacilityCombo() {
        if(this.facilityCombo != null) return this.facilityCombo;
        this.facilityCombo = new SearchableCombo<>(Facility::getName);
        ComboUtil.onSelect(facilityCombo, f -> {
            if (f != null) {
                ComboUtil.deselectCombo(getFacilityCombo());
                this.javaBridge.highlight(f.getAlias());
                this.getFacilitySidePanel().showInfo(f);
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
        setFacilitiesWithSupport(GeoJsonFetcher.fetchFacilityData().keySet());
        setReservedForToday(m);

        this.getFacilityCombo().setChoices(facilitiesWithSupport.values());
        this.reservedCheckBox.setSelected(false);
        toggleReservedForToday(false);
        getFacilitySidePanel().setVisible(false);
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

    void repaintMap() {
        this.fxPanel.repaint();
    }

    void onFacilityClick(String facilityAlias) {
        var clickedFacility = this.facilitiesWithSupport.getOrDefault(facilityAlias, null);
        if(clickedFacility != null) {
            this.facilitySidePanel.showInfo(clickedFacility);
        }
    }
}