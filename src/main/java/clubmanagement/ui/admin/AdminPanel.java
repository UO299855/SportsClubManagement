package clubmanagement.ui.admin;

import java.util.ArrayList;
import java.util.List;

import clubmanagement.model.entity.Employee;
import clubmanagement.ui.ClubManagementWindow;
import clubmanagement.ui.admin.course.ManageCoursesPanel;
import clubmanagement.ui.admin.dashboard.DashboardIntermediateNav;
import clubmanagement.ui.admin.dashboard.single.DashboardScreen;
import clubmanagement.ui.admin.employee.AddEmployeePanel;
import clubmanagement.ui.admin.employee.DeleteEmployeePanel;
import clubmanagement.ui.admin.employee.ManageEmployeesPanel;
import clubmanagement.ui.admin.employee.ModifyEmployeeAndSchedulesPanel;
import clubmanagement.ui.admin.incident.ManageIncidentsPanel;
import clubmanagement.ui.admin.leave_request.ManageLeaveRequestsPanel;
import clubmanagement.ui.admin.map.EmployeeMapScreenAdapter;
import clubmanagement.ui.admin.member.AddMemberPanel;
import clubmanagement.ui.admin.receipt.ConsultReceiptBatchesPanel;
import clubmanagement.ui.admin.receipt.ConsultReceiptsPanel;
import clubmanagement.ui.admin.receipt.GenerateReceiptsPanel;
import clubmanagement.ui.admin.receipt.ReceiptManagementPanel;
import clubmanagement.ui.admin.rental.RentalManagementPanel;
import clubmanagement.ui.admin.schedule.SeeEmployeeSchedule;
import clubmanagement.ui.admin.team.CreateTeamScreen;
import clubmanagement.ui.admin.team.DeselectTeamMembers;
import clubmanagement.ui.admin.voucher.ConsultMemberVouchersPanel;
import clubmanagement.ui.contract.AbstractSectionPanel;
import clubmanagement.ui.contract.NavMenuElement;

public class AdminPanel extends AbstractSectionPanel<Employee> {

    public static final String SCREEN_NAME = "Panel de administrador";

    private List<NavMenuElement<Employee>> menuElements;

    public AdminPanel(ClubManagementWindow window) {
        super(window);
    }

    @Override
    protected List<NavMenuElement<Employee>> getMenuElements() {
        if (menuElements != null) {
            return menuElements;
        }

        menuElements = new ArrayList<>();

        // Conservar todas las pantallas y los dos submenus originales.
        menuElements.add(new DeselectTeamMembers(this));
        menuElements.add(new ManageEmployeesPanel(this));
        menuElements.add(new AddMemberPanel(this));
        menuElements.add(new ManageCoursesPanel(this));
        menuElements.add(new CreateTeamScreen(this));
        menuElements.add(new ManageLeaveRequestsPanel(this));
        menuElements.add(new ManageIncidentsPanel(this));
        menuElements.add(new ReceiptManagementPanel(this));
        menuElements.add(new RentalManagementPanel(this));
        menuElements.add(new DashboardIntermediateNav(this));
        menuElements.add(new ConsultMemberVouchersPanel(this));
        menuElements.add(new EmployeeMapScreenAdapter(this));

        return menuElements;
    }

    @Override
    protected boolean useSidebarNavigation() {
        return true;
    }

    @Override
    protected String getSidebarSectionTitle() {
        return "Área de administración";
    }

    @Override
    protected String getSidebarMenuLabel(NavMenuElement<Employee> element) {
        if (element instanceof DeselectTeamMembers) return "Desvincular empleados";
        if (element instanceof AddEmployeePanel) return "Crear empleado";
        if (element instanceof ModifyEmployeeAndSchedulesPanel) return "Modificar empleados";
        if (element instanceof DeleteEmployeePanel) return "Eliminar empleados";
        if (element instanceof SeeEmployeeSchedule) return "Horarios de empleados";
        if (element instanceof AddMemberPanel) return "Crear socio";
        if (element instanceof ManageCoursesPanel) return "Gestionar cursillos";
        if (element instanceof CreateTeamScreen) return "Crear equipo";
        if (element instanceof ManageLeaveRequestsPanel) return "Gestionar ausencias";
        if (element instanceof ManageIncidentsPanel) return "Gestionar incidencias";
        if (element instanceof GenerateReceiptsPanel) return "Generar recibos";
        if (element instanceof ConsultReceiptsPanel) return "Consultar recibos";
        if (element instanceof ConsultReceiptBatchesPanel) return "Consultar remesas";
        if (element instanceof DashboardIntermediateNav || element instanceof DashboardScreen) return "Panel de control";
        if (element instanceof ConsultMemberVouchersPanel) return "Consultar bonos";
        if (element instanceof EmployeeMapScreenAdapter) return "Plano de instalaciones";
        return super.getSidebarMenuLabel(element);
    }

    @Override
    protected String getSidebarUserName(Employee employee) {
        return employee == null ? "Sin sesión" : employee.getName();
    }

    @Override
    protected String getSidebarUserDetail(Employee employee) {
        return employee == null || employee.getId() == null
                ? "Administrador"
                : "Administrador · ID " + employee.getId();
    }

    @Override
    public String getScreenName() {
        return SCREEN_NAME;
    }
}
