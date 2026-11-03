package ips.clubmanagement.ui.member.map;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Facility;
import ips.clubmanagement.model.entity.Member;
import ips.clubmanagement.model.service.facilty.FacilityService;
import ips.clubmanagement.ui.component.SearchableCombo;
import ips.clubmanagement.ui.contract.AbstractReturnScreen;
import ips.clubmanagement.ui.contract.ParentScreen;
import ips.clubmanagement.ui.util.ComboUtil;
import ips.clubmanagement.ui.util.DialogUtil;
import javafx.embed.swing.JFXPanel;

import javax.swing.*;
import java.awt.*;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class MapScreen extends AbstractReturnScreen<Member> {

    private final JavaBridge javaBridge = new JavaBridge(this);
    private final FacilityService facilityService = Factories.service.createFacilityService();

    private Map<String, Facility> facilitiesWithSupport;

    private JPanel mainPanel;
    private JFXPanel fxPanel;
    private SearchableCombo<Facility> facilityCombo;
    private FacilitySidePanel facilitySidePanel;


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
        JButton button = new JButton("Cargar instalaciones");
        button.addActionListener(e -> {
            String name = DialogUtil.readString("Instalación a mostrar");
            this.javaBridge.highlight(name);
        });
        mainPanel.add(button, BorderLayout.SOUTH);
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
        return panel;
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
        Set<String> supportedAliases = GeoJsonFetcher.fetchFacilityData().keySet();
        this.facilitiesWithSupport = this.facilityService.getAllFacilities()
                .stream()
                .filter(f -> supportedAliases.contains(f.getAlias()))
                .collect(Collectors.toMap(
                        Facility::getAlias, // Key function
                        f -> f      // Value function
                ));
        this.getFacilityCombo().setChoices(facilitiesWithSupport.values());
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