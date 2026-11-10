package ips.clubmanagement.ui.admin.employee;

import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.ui.admin.AdminPanel;
import ips.clubmanagement.ui.admin.schedule.SeeEmployeeSchedule;
import ips.clubmanagement.ui.contract.AbstractIntermediateMenu;
import ips.clubmanagement.ui.contract.AbstractSectionPanel;
import ips.clubmanagement.ui.contract.NavMenuElement;
import ips.clubmanagement.ui.contract.TerminalScreen;

import java.util.ArrayList;
import java.util.List;

public class ManageEmployeesPanel extends AbstractIntermediateMenu<Employee> {

    public static final String SCREEN_NAME = "Gestionar empleados";
    private List<NavMenuElement<Employee>> menuScreens;

    public ManageEmployeesPanel(AbstractSectionPanel<Employee> panel) {
        super(panel);
    }

    @Override
    protected String getScreenTitle() {
        return SCREEN_NAME;
    }


    @Override
    protected List<NavMenuElement<Employee>> getMenuElements(AbstractSectionPanel<Employee> panel) {
        if (this.menuScreens != null) return this.menuScreens;
        menuScreens = new ArrayList<>();

        menuScreens.add(new AddEmployeePanel(panel));
        menuScreens.add(new ModifyEmployeeAndSchedulesPanel(panel));
        menuScreens.add(new DeleteEmployeePanel(panel));
        menuScreens.add(new SeeEmployeeSchedule(panel));
        return menuScreens;
    }
}
