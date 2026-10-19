package ips.clubmanagement.ui;

import ips.clubmanagement.ui.contract.AbstractIntermediateScreen;
import ips.clubmanagement.ui.contract.ChildScreen;
import java.util.ArrayList;
import java.util.List;

public class EmployeePanel extends AbstractIntermediateScreen  {

    final static String SCREEN_NAME = "Panel de empleado";

    private List<ChildScreen> menuScreens;

    public EmployeePanel(ClubManagementWindow window) {
        super(window);
    }

    @Override
    protected List<ChildScreen> getMenuScreens() {
        if (this.menuScreens != null) return this.menuScreens;
        menuScreens = new ArrayList<>();
        menuScreens.add(new CreateIncidentPanel(this));
        menuScreens.add(new MyIncidentsPanel(this));
        menuScreens.add(new SwimmingpoolFormWindow(this));
        menuScreens.add(new AssignedIncidentsPanel(this));
        menuScreens.add(new CreateLeaveRequestPanel(this));
        menuScreens.add(new MyLeaveRequestsPanel(this));
        return menuScreens;
    }

    @Override
    public String getScreenTitle() {
        return SCREEN_NAME;
    }
}
