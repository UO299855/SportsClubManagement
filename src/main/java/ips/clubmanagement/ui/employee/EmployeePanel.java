package ips.clubmanagement.ui.employee;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.service.notification.NotificationService;
import ips.clubmanagement.ui.ClubManagementWindow;
import ips.clubmanagement.ui.contract.AbstractIntermediateScreen;
import ips.clubmanagement.ui.contract.ChildScreen;
import ips.clubmanagement.ui.employee.incident.AssignedIncidentsPanel;
import ips.clubmanagement.ui.employee.course.TrainerCoursesPanel;
import ips.clubmanagement.ui.employee.incident.CreateIncidentPanel;
import ips.clubmanagement.ui.employee.incident.MyIncidentsPanel;
import ips.clubmanagement.ui.employee.leave_request.CreateLeaveRequestPanel;
import ips.clubmanagement.ui.employee.leave_request.MyLeaveRequestsPanel;
import ips.clubmanagement.ui.employee.notification.NotificationsPanel;
import ips.clubmanagement.ui.employee.swimmingpool.SwimmingpoolFormWindow;

import java.util.ArrayList;
import java.util.List;

public class EmployeePanel extends AbstractIntermediateScreen<Employee> {

    public static final String SCREEN_NAME = "Panel de empleado";

    private List<ChildScreen<Employee>> menuScreens;
    private NotificationsPanel notificationsPanel;

    private final NotificationService notificationService =
            Factories.service.createNotificationService();

    public EmployeePanel(ClubManagementWindow window) {
        super(window);
    }

    @Override
    protected List<ChildScreen<Employee>> getMenuScreens() {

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
    public void onShow(Employee employee) {

        super.onShow(employee);

        if (employee == null) {
            return;
        }

        try {
            int unread = notificationService
                    .countUnreadNotifications(employee.getId());

            String title = unread > 0
                    ? "Notificaciones (" + unread + ")"
                    : "Notificaciones";

            setMenuButtonTitle(notificationsPanel, title);

        } catch (RuntimeException e) {
            setMenuButtonTitle(
                    notificationsPanel, "Notificaciones");
        }
    }

    @Override
    public String getScreenTitle() {
        return SCREEN_NAME;
    }
}
