package ips.clubmanagement.ui.admin.employee;

import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.ui.admin.AdminPanel;
import ips.clubmanagement.ui.contract.AbstractIntermediateScreen;
import ips.clubmanagement.ui.contract.ChildScreen;

import java.util.ArrayList;
import java.util.List;

public class ManageEmployeesPanel extends AbstractIntermediateScreen<Employee> {

    public static final String SCREEN_NAME = "Gestionar empleados";
    private List<ChildScreen<Employee>> menuScreens;

    public ManageEmployeesPanel(AdminPanel adminPanel) {
        super(adminPanel);
    }

    @Override
    protected List<ChildScreen<Employee>> getMenuScreens() {
        if (this.menuScreens != null) return this.menuScreens;
        menuScreens = new ArrayList<>();

        menuScreens.add(new AddEmployeePanel(this));
        menuScreens.add(new ModifyEmployeeAndSchedulesPanel(this));
        menuScreens.add(new DeleteEmployeePanel(this));
        return menuScreens;
    }

    @Override
    public String getScreenTitle() {
        return SCREEN_NAME;
    }
}
