package ips.clubmanagement.ui.admin;

import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.ui.ClubManagementWindow;
import ips.clubmanagement.ui.admin.dashboard.DashboardScreen;
import ips.clubmanagement.ui.admin.incident.ManageIncidentsPanel;
import ips.clubmanagement.ui.admin.map.EmployeeMapScreenAdapter;
import ips.clubmanagement.ui.admin.voucher.ConsultMemberVouchersPanel;
import ips.clubmanagement.ui.admin.course.ManageCoursesPanel;
import ips.clubmanagement.ui.admin.leave_request.ManageLeaveRequestsPanel;
import ips.clubmanagement.ui.admin.receipt.ReceiptManagementPanel;
import ips.clubmanagement.ui.admin.schedule.SeeEmployeeSchedule;
import ips.clubmanagement.ui.admin.employee.ManageEmployeesPanel;
import ips.clubmanagement.ui.admin.member.AddMemberPanel;
import ips.clubmanagement.ui.admin.team.CreateTeamScreen;
import ips.clubmanagement.ui.admin.team.DeselectTeamMembers;
import ips.clubmanagement.ui.contract.AbstractAppWindow;
import ips.clubmanagement.ui.contract.AbstractSectionPanel;
import ips.clubmanagement.ui.contract.NavMenuElement;

import java.util.ArrayList;
import java.util.List;

public class AdminPanel extends AbstractSectionPanel<Employee> {

    public static final String SCREEN_NAME = "Panel de administrador";

    private List<NavMenuElement<Employee>> menuElements;

    public AdminPanel(ClubManagementWindow window) {
        super(window);
    }

    @Override
    protected List<NavMenuElement<Employee>> getMenuElements() {

        if (this.menuElements != null) {
            return this.menuElements;
        }

        menuElements = new ArrayList<>();

        menuElements.add(new DeselectTeamMembers(this));
        menuElements.add(new ManageEmployeesPanel(this));
        menuElements.add(new AddMemberPanel(this));
        menuElements.add(new ManageCoursesPanel(this));
        menuElements.add(new CreateTeamScreen(this));
        menuElements.add(new ManageLeaveRequestsPanel(this));
        menuElements.add(new ManageIncidentsPanel(this));
        menuElements.add(new ReceiptManagementPanel(this));
        menuElements.add(new DashboardScreen(this));
        menuElements.add(new ConsultMemberVouchersPanel(this));
        menuElements.add(new EmployeeMapScreenAdapter(this));

        return menuElements;
    }

    @Override
    public String getScreenName() {
        return SCREEN_NAME;
    }
}
