package ips.clubmanagement.ui.member;

import ips.clubmanagement.ui.ClubManagementWindow;
import ips.clubmanagement.ui.contract.AbstractIntermediateScreen;
import ips.clubmanagement.ui.contract.ChildScreen;
import ips.clubmanagement.ui.member.map.MapScreen;

import java.util.List;

public class MemberPanel extends AbstractIntermediateScreen {

    public static final String SCREEN_NAME = "Panel de socio";

    public MemberPanel(ClubManagementWindow window) {
        super(window);
    }

    @Override
    protected List<ChildScreen> getMenuScreens() {
        return List.of(new MapScreen(this));
    }

    @Override
    public String getScreenTitle() {
        return SCREEN_NAME;
    }
}
