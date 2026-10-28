package ips.clubmanagement.ui.member.map;

import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.ui.ClubManagementWindow;
import ips.clubmanagement.ui.contract.AbstractIntermediateScreen;
import ips.clubmanagement.ui.contract.ChildScreen;

import java.util.List;

public class MemberScreen extends AbstractIntermediateScreen {

    public MemberScreen(ClubManagementWindow window) {
        super(window);
    }

    @Override
    protected List<ChildScreen> getMenuScreens() {
        return List.of();
    }

    @Override
    public String getScreenTitle() {
        return "Panel de socio";
    }
}
