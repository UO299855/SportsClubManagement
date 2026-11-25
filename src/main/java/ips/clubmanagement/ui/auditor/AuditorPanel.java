package ips.clubmanagement.ui.auditor;

import ips.clubmanagement.model.entity.Auditor;
import ips.clubmanagement.ui.auditor.facilities.FacilityUseScreen;
import ips.clubmanagement.ui.auditor.incident.IncidentAuditorScreen;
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
                // new IncidentAuditorScreen(this),
                // new FacilityUseScreen(this)
                // TODO wrap in actual screen
        );
        return this.screens;
    }

    @Override
    public String getScreenName() {
        return SCREEN_NAME;
    }

    @Override
    public boolean useSidebarNavigation() {
        return true;
    }

    @Override
    public String getSidebarUserName(Auditor selected) {
        return selected == null ? "Sin sesión" : selected.name();
    }
}
