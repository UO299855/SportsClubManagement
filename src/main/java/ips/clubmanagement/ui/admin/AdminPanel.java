package ips.clubmanagement.ui.admin;

import java.util.ArrayList;
import java.util.List;

import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.ui.ClubManagementWindow;
import ips.clubmanagement.ui.admin.course.ManageCoursesPanel;
import ips.clubmanagement.ui.admin.dashboard.DashboardScreen;
import ips.clubmanagement.ui.admin.employee.AddEmployeePanel;
import ips.clubmanagement.ui.admin.employee.DeleteEmployeePanel;
import ips.clubmanagement.ui.admin.employee.ManageEmployeesPanel;
import ips.clubmanagement.ui.admin.employee.ModifyEmployeeAndSchedulesPanel;
import ips.clubmanagement.ui.admin.incident.ManageIncidentsPanel;
import ips.clubmanagement.ui.admin.leave_request.ManageLeaveRequestsPanel;
import ips.clubmanagement.ui.admin.map.EmployeeMapScreenAdapter;
import ips.clubmanagement.ui.admin.member.AddMemberPanel;
import ips.clubmanagement.ui.admin.memberData.DataManagerMenu;
import ips.clubmanagement.ui.admin.receipt.ConsultReceiptBatchesPanel;
import ips.clubmanagement.ui.admin.receipt.ConsultReceiptsPanel;
import ips.clubmanagement.ui.admin.receipt.CreateReceiptBatchPanel;
import ips.clubmanagement.ui.admin.receipt.GenerateReceiptsPanel;
import ips.clubmanagement.ui.admin.receipt.ReceiptManagementPanel;
import ips.clubmanagement.ui.admin.schedule.SeeEmployeeSchedule;
import ips.clubmanagement.ui.admin.team.CreateTeamScreen;
import ips.clubmanagement.ui.admin.team.DeselectTeamMembers;
import ips.clubmanagement.ui.admin.voucher.ConsultMemberVouchersPanel;
import ips.clubmanagement.ui.contract.AbstractSectionPanel;
import ips.clubmanagement.ui.contract.NavMenuElement;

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
        menuElements.add(new DataManagerMenu(this));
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
        if (element instanceof DataManagerMenu) return "Responsable de datos";
        if (element instanceof ManageCoursesPanel) return "Gestionar cursillos";
        if (element instanceof CreateTeamScreen) return "Crear equipo";
        if (element instanceof ManageLeaveRequestsPanel) return "Gestionar ausencias";
        if (element instanceof ManageIncidentsPanel) return "Gestionar incidencias";
        if (element instanceof GenerateReceiptsPanel) return "Generar recibos";
        if (element instanceof ConsultReceiptsPanel) return "Consultar recibos";
        if (element instanceof CreateReceiptBatchPanel) return "Crear remesa";
        if (element instanceof ConsultReceiptBatchesPanel) return "Consultar remesas";
        if (element instanceof DashboardScreen) return "Panel de control";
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
