package ips.clubmanagement.ui.admin;

import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.ui.ClubManagementWindow;
import ips.clubmanagement.ui.admin.incident.ManageIncidentsPanel;
import ips.clubmanagement.ui.admin.course.ManageCoursesPanel;
import ips.clubmanagement.ui.admin.course.ManageCoursesPanel;
import ips.clubmanagement.ui.admin.leave_request.ManageLeaveRequestsPanel;
import ips.clubmanagement.ui.admin.receipt.ReceiptManagementPanel;
import ips.clubmanagement.ui.admin.schedule.SeeEmployeeSchedule;
import ips.clubmanagement.ui.admin.employee.ManageEmployeesPanel;
import ips.clubmanagement.ui.admin.member.AddMemberPanel;
import ips.clubmanagement.ui.admin.team.CreateTeamScreen;
import ips.clubmanagement.ui.admin.team.DeselectTeamMembers;
import ips.clubmanagement.ui.contract.AbstractIntermediateScreen;
import ips.clubmanagement.ui.contract.ChildScreen;

import java.util.ArrayList;
import java.util.List;

public class AdminPanel extends AbstractIntermediateScreen<Employee> {

    public static final String SCREEN_NAME = "Panel de administrador";

    private List<ChildScreen<Employee>> menuScreens;

    public AdminPanel(ClubManagementWindow window) {
        super(window);
    }

    @Override
    protected List<ChildScreen<Employee>> getMenuScreens() {

        if (this.menuScreens != null) {
            return this.menuScreens;
        }

        menuScreens = new ArrayList<>();

        menuScreens.add(new SeeEmployeeSchedule(this));
        menuScreens.add(new DeselectTeamMembers(this));
        menuScreens.add(new ManageEmployeesPanel(this));
        menuScreens.add(new AddMemberPanel(this));
        menuScreens.add(new ManageCoursesPanel(this));
        menuScreens.add(new CreateTeamScreen(this));
        menuScreens.add(new ManageLeaveRequestsPanel(this));
        menuScreens.add(new ManageIncidentsPanel(this));
        menuScreens.add(new ReceiptManagementPanel(this));

        return menuScreens;
    }

    @Override
    public String getScreenTitle() {
        return SCREEN_NAME;
    }
}
