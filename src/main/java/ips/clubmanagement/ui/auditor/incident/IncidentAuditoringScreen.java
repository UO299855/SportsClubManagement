package ips.clubmanagement.ui.auditor.incident;

import ips.clubmanagement.model.entity.Auditor;
import ips.clubmanagement.ui.contract.AbstractTerminalScreen;
import ips.clubmanagement.ui.contract.HostPanel;

import javax.swing.*;

public class IncidentAuditoringScreen extends AbstractTerminalScreen<Auditor> {
    public final String SCREEN_NAME = "Auditoría de incidencias";

    public IncidentAuditoringScreen(HostPanel<Auditor> hostPanel) {
        super(hostPanel);
    }

    @Override
    public String getScreenTitle() {
        return SCREEN_NAME;
    }

    @Override
    public JPanel getCenterPanel() {
        return null;
    }
}
