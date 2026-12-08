package clubmanagement.ui;

import clubmanagement.model.entity.Employee;
import clubmanagement.ui.admin.AdminPanel;
import clubmanagement.ui.contract.AbstractAppWindow;
import clubmanagement.ui.contract.AbstractSectionPanel;
import clubmanagement.ui.employee.EmployeePanel;

import java.util.List;

public class ClubManagementWindow extends AbstractAppWindow<Employee> {

    public ClubManagementWindow(Employee employee, Runnable onClose) {
        super(employee, onClose);
    }

    @Override
    protected List<AbstractSectionPanel<Employee>> getSectionPanels() {
        return List.of(
                new AdminPanel(this),
                new EmployeePanel(this)
        );
    }

    @Override
    protected String initialScreenFor(Employee selectedEmployee) {
        return switch (selectedEmployee.getRole()) {
            case ADMIN -> AdminPanel.SCREEN_NAME;
            case EMPLOYEE, TRAINER, DATA_MANAGER -> EmployeePanel.SCREEN_NAME;
        };
    }
}
