package ips.clubmanagement.ui.admin.memberData;

import java.util.List;

import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.ui.contract.AbstractIntermediateMenu;
import ips.clubmanagement.ui.contract.AbstractSectionPanel;
import ips.clubmanagement.ui.contract.NavMenuElement;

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
