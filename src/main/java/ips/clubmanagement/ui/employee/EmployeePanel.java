package ips.clubmanagement.ui.employee;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.service.notification.NotificationService;
import ips.clubmanagement.ui.ClubManagementWindow;
import ips.clubmanagement.ui.contract.AbstractSectionPanel;
import ips.clubmanagement.ui.contract.NavMenuElement;
import ips.clubmanagement.ui.contract.TerminalScreen;
import ips.clubmanagement.ui.contract.AbstractIntermediateScreen;
import ips.clubmanagement.ui.contract.ChildScreen;
import ips.clubmanagement.ui.employee.course.TrainerCoursesPanel;
import ips.clubmanagement.ui.employee.incident.AssignedIncidentsPanel;
import ips.clubmanagement.ui.employee.incident.CreateIncidentPanel;
import ips.clubmanagement.ui.employee.incident.MyIncidentsPanel;
import ips.clubmanagement.ui.employee.leave_request.CreateLeaveRequestPanel;
import ips.clubmanagement.ui.employee.leave_request.MyLeaveRequestsPanel;
import ips.clubmanagement.ui.employee.notification.NotificationsPanel;
import ips.clubmanagement.ui.employee.swimmingpool.SwimmingpoolFormWindow;

import java.util.ArrayList;
import java.util.List;

public class EmployeePanel extends AbstractSectionPanel<Employee> {

    public static final String SCREEN_NAME = "Panel de empleado";

    private List<NavMenuElement<Employee>> menuScreens;
    private NotificationsPanel notificationsPanel;

    private final NotificationService notificationService =
            Factories.service.createNotificationService();

    public EmployeePanel(ClubManagementWindow window) {
        super(window);
    }

    @Override
    protected List<NavMenuElement<Employee>> getMenuElements() {

        if (menuScreens != null) {
            return menuScreens;
        }

        menuScreens = new ArrayList<>();

        menuScreens.add(new CreateIncidentPanel(this));
        menuScreens.add(new MyIncidentsPanel(this));
        menuScreens.add(new SwimmingpoolFormWindow(this));
        menuScreens.add(new AssignedIncidentsPanel(this));
        menuScreens.add(new CreateLeaveRequestPanel(this));
        menuScreens.add(new MyLeaveRequestsPanel(this));
        menuScreens.add(new TrainerCoursesPanel(this));

        // Pantalla de notificaciones
        notificationsPanel = new NotificationsPanel(this);
        menuScreens.add(notificationsPanel);

        return menuScreens;
    }

    @Override
    public String getScreenName() {
        return SCREEN_NAME;
    }
}
