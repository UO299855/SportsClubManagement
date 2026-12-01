package ips.clubmanagement.ui.auditor;

import ips.clubmanagement.model.entity.Auditor;
import ips.clubmanagement.ui.auditor.facilities.FacilityUseScreen;
import ips.clubmanagement.ui.auditor.incident.IncidentAuditorScreen;
import ips.clubmanagement.ui.auditor.income.IncomeAuditingPanel;
import ips.clubmanagement.ui.auditor.cancellation.CancellationAuditorScreen;
import ips.clubmanagement.ui.auditor.memberdata.MemberDataAuditorScreen;
import ips.clubmanagement.ui.contract.AbstractAppWindow;
import ips.clubmanagement.ui.contract.AbstractSectionPanel;
import ips.clubmanagement.ui.contract.NavMenuElement;

import java.util.List;
import java.util.stream.Collectors;

public class AuditorPanel extends AbstractSectionPanel<Auditor> {
    public final static String SCREEN_NAME = "Panel de auditor";
    private List<NavMenuElement<Auditor>> screens;

    public AuditorPanel(AbstractAppWindow<Auditor> parentWindow) {
        super(parentWindow);
    }

    @Override
    protected List<NavMenuElement<Auditor>> getMenuElements() {
        if(this.screens != null) return this.screens;
        var content = List.of(
                new IncidentAuditorScreen(),
                new FacilityUseScreen(),
                new IncomeAuditingPanel(),
                new CancellationAuditorScreen(),
                new MemberDataAuditorScreen()
        );
        this.screens = content.stream()
                .map(c -> new AuditableScreenWrapper(this, c))
                .collect(Collectors.toList());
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
