package ips.clubmanagement.ui.admin.receipt;

import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.ui.ClubManagementWindow;
import ips.clubmanagement.ui.contract.AbstractIntermediateMenu;
import ips.clubmanagement.ui.contract.AbstractSectionPanel;
import ips.clubmanagement.ui.contract.NavMenuElement;
import ips.clubmanagement.ui.contract.TerminalScreen;

import java.util.ArrayList;
import java.util.List;

public class ReceiptManagementPanel extends AbstractIntermediateMenu<Employee> {

    public static final String SCREEN_NAME = "Gestión de recibos";

    private List<NavMenuElement<Employee>> menuScreens;


    public ReceiptManagementPanel(AbstractSectionPanel<Employee> parent) {
        super(parent);
    }

    @Override
    protected List<NavMenuElement<Employee>> getMenuElements(AbstractSectionPanel<Employee> panel) {
        if (this.menuScreens != null) {
            return this.menuScreens;
        }

        menuScreens = new ArrayList<>();
        menuScreens.add(new GenerateReceiptsPanel(panel));
        menuScreens.add(new ConsultReceiptsPanel(panel));
        menuScreens.add(new CreateReceiptBatchPanel(panel));
        menuScreens.add(new ConsultReceiptBatchesPanel(panel));
        return menuScreens;
    }

    @Override
    public String getScreenTitle() {
        return SCREEN_NAME;
    }
}
