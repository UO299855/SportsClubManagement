package ips.clubmanagement.ui.auditor.incident;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Auditor;
import ips.clubmanagement.model.entity.incident.Incident;
import ips.clubmanagement.model.service.incident.IncidentService;
import ips.clubmanagement.ui.auditor.AuditableScreen;
import ips.clubmanagement.ui.contract.AbstractTerminalScreen;
import ips.clubmanagement.ui.contract.HostPanel;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.util.List;

public class IncidentAuditorScreen implements AuditableScreen {
    public static final String SCREEN_NAME = "Auditoría de incidencias";
    private final IncidentService incidentService = Factories.service.forIncident();

    private JPanel centerPanel;
    private IncidentListPanel listPanel;
    private IncidentDetailPanel detailPanel;
    private List<Incident> relevantIncidents;

    @Override
    public String getScreenTitle() {
        return SCREEN_NAME;
    }

    @Override
    public String getResultsFileName() {
        return "incidents.json";
    }

    @Override
    public Object getResults() {
        return this.relevantIncidents;
    }

    @Override
    public JPanel getCenterPanel() {
        if (this.centerPanel != null) {
            return this.centerPanel;
        }
        initializeLayout();
        return this.centerPanel;
    }

    private void initializeLayout() {
        this.centerPanel = new JPanel(new BorderLayout());

        this.detailPanel = new IncidentDetailPanel();
        this.listPanel = new IncidentListPanel(this::onIncidentSelected);

        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, listPanel, detailPanel);
        splitPane.setResizeWeight(0.45);
        splitPane.setDividerLocation(450);
        splitPane.setContinuousLayout(true);

        this.centerPanel.add(splitPane, BorderLayout.CENTER);
    }

    private void onIncidentSelected(Incident selectedIncident) {
        if (selectedIncident == null) {
            detailPanel.clearSelection();
        } else {
            detailPanel.displayIncident(selectedIncident);
        }
    }

    @Override
    public void updateInfo(LocalDate start, LocalDate end) {
        getCenterPanel(); // Ensure components are initialized
        detailPanel.clearSelection();
        this.relevantIncidents = this.incidentService.findIncidentsDuring(start, end);
        listPanel.setIncidents(relevantIncidents);
    }
}