package ips.clubmanagement.ui.auditor;

import ips.clubmanagement.model.entity.Auditor;
import ips.clubmanagement.ui.auditor.incident.IncidentAuditoringScreen;
import ips.clubmanagement.ui.contract.AbstractAppWindow;
import ips.clubmanagement.ui.contract.AbstractSectionPanel;
import ips.clubmanagement.ui.contract.NavMenuElement;

import java.util.List;

public class AuditorPanel extends AbstractSectionPanel<Auditor> {
    public final static String SCREEN_NAME = "Panel de auditor";
    private List<NavMenuElement<Auditor>> screens;

    public AuditorPanel(AbstractAppWindow<Auditor> parentWindow) {
        super(parentWindow);
    }

    @Override
    protected List<NavMenuElement<Auditor>> getMenuElements() {
        if(this.screens != null) return this.screens;
        this.screens = List.of(
                new IncidentAuditoringScreen(this)
        );
        return this.screens;
    }

    @Override
    public String getScreenName() {
        return SCREEN_NAME;
    }
}
