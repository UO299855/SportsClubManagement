package clubmanagement.ui.admin.memberData;

import java.util.List;

import clubmanagement.model.entity.Employee;
import clubmanagement.ui.contract.AbstractIntermediateMenu;
import clubmanagement.ui.contract.AbstractSectionPanel;
import clubmanagement.ui.contract.NavMenuElement;

public class DataManagerMenu extends AbstractIntermediateMenu<Employee> {

    public DataManagerMenu(AbstractSectionPanel<Employee> panel) {
        super(panel);
    }

    @Override
    protected String getScreenTitle() {
        return "Responsable de datos";
    }

    @Override
    protected List<NavMenuElement<Employee>> getMenuElements(AbstractSectionPanel<Employee> panel) {
        return List.of(new MemberDataManagementPanel(panel), new ModificationRequestsPanel(panel));
    }
}
