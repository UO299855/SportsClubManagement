package ips.clubmanagement.ui.employee;

import ips.clubmanagement.ui.*;
import ips.clubmanagement.ui.contract.AbstractIntermediateScreen;
import ips.clubmanagement.ui.contract.ChildScreen;
import ips.clubmanagement.ui.employee.incident.AssignedIncidentsPanel;
import ips.clubmanagement.ui.employee.incident.CreateIncidentPanel;
import ips.clubmanagement.ui.employee.incident.MyIncidentsPanel;
import ips.clubmanagement.ui.employee.leave_request.CreateLeaveRequestPanel;
import ips.clubmanagement.ui.employee.leave_request.MyLeaveRequestsPanel;
import ips.clubmanagement.ui.employee.swimmingpool.SwimmingpoolFormWindow;

import java.util.ArrayList;
import java.util.List;

public class EmployeePanel extends AbstractIntermediateScreen  {

    public final static String SCREEN_NAME = "Panel de empleado";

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
