package clubmanagement.ui.employee;

import java.util.ArrayList;
import java.util.List;

import clubmanagement.factory.Factories;
import clubmanagement.model.entity.Employee;
import clubmanagement.model.service.notification.NotificationService;
import clubmanagement.ui.ClubManagementWindow;
import clubmanagement.ui.admin.memberData.DataManagerMenu;
import clubmanagement.ui.contract.AbstractSectionPanel;
import clubmanagement.ui.contract.NavMenuElement;
import clubmanagement.ui.employee.course.TrainerCoursesPanel;
import clubmanagement.ui.employee.incident.AssignedIncidentsPanel;
import clubmanagement.ui.employee.incident.CreateIncidentPanel;
import clubmanagement.ui.employee.incident.MyIncidentsPanel;
import clubmanagement.ui.employee.leave_request.CreateLeaveRequestPanel;
import clubmanagement.ui.employee.leave_request.MyLeaveRequestsPanel;
import clubmanagement.ui.employee.notification.NotificationsPanel;
import clubmanagement.ui.employee.swimmingpool.SwimmingpoolFormWindow;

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
        menuScreens.add(new AssignedIncidentsPanel(this));
        menuScreens.add(new SwimmingpoolFormWindow(this));
        menuScreens.add(new CreateLeaveRequestPanel(this));
        menuScreens.add(new MyLeaveRequestsPanel(this));
        menuScreens.add(new TrainerCoursesPanel(this));
        menuScreens.add(new DataManagerMenu(this));

        notificationsPanel = new NotificationsPanel(this);
        menuScreens.add(notificationsPanel);

        return menuScreens;
    }

    // Activar la barra lateral para empleados y entrenadores.
    @Override
    protected boolean useSidebarNavigation() {
        return true;
    }

    @Override
    protected String getSidebarSectionTitle() {
        return "Área de empleados";
    }

    @Override
    protected String getSidebarMenuLabel(
            NavMenuElement<Employee> element) {

        if (element instanceof CreateIncidentPanel) {
            return "Abrir incidencia";
        }

        if (element instanceof MyIncidentsPanel) {
            return "Mis incidencias";
        }

        if (element instanceof AssignedIncidentsPanel) {
            return "Gestionar incidencias asignadas";
        }

        if (element instanceof SwimmingpoolFormWindow) {
            return "Mediciones de piscina";
        }

        if (element instanceof CreateLeaveRequestPanel) {
            return "Solicitar ausencia";
        }

        if (element instanceof MyLeaveRequestsPanel) {
            return "Mis solicitudes";
        }

        if (element instanceof TrainerCoursesPanel) {
            return "Mis cursillos";
        }

        if (element instanceof DataManagerMenu) {
            return "Responsable de datos";
        }

        if (element instanceof NotificationsPanel) {
            return "Notificaciones";
        }

        return super.getSidebarMenuLabel(element);
    }

    @Override
    protected String getSidebarUserName(Employee employee) {
        return employee == null
                ? "Sin sesión"
                : employee.getName();
    }

    @Override
    protected String getSidebarUserDetail(Employee employee) {

        if (employee == null) {
            return "Empleado";
        }

        String role = employee.getRole() == null
                ? "Empleado"
                : employee.getRole().name;

        String team = employee.getTeam() == null
                ? ""
                : employee.getTeam().getName();

        return team == null || team.isBlank()
                ? role
                : role + " · " + team;
    }

    @Override
    public String getScreenName() {
        return SCREEN_NAME;
    }
}
