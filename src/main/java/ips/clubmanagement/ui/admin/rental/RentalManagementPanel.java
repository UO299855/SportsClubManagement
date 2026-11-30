package ips.clubmanagement.ui.admin.rental;

import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.ui.contract.AbstractIntermediateMenu;
import ips.clubmanagement.ui.contract.AbstractSectionPanel;
import ips.clubmanagement.ui.contract.NavMenuElement;

import java.util.ArrayList;
import java.util.List;

public class RentalManagementPanel extends AbstractIntermediateMenu<Employee> {

    public static final String SCREEN_NAME = "Alquiler a terceros";

    private List<NavMenuElement<Employee>> menuScreens;

    public RentalManagementPanel(AbstractSectionPanel<Employee> parent) {
        super(parent);
    }

    @Override
    protected List<NavMenuElement<Employee>> getMenuElements(
            AbstractSectionPanel<Employee> panel) {

        if (menuScreens != null) {
            return menuScreens;
        }

        ManageRentalsPanel managePanel = new ManageRentalsPanel(panel);

        menuScreens = new ArrayList<>();
        menuScreens.add(new CreateRentalPanel(panel, managePanel));
        menuScreens.add(managePanel);
        menuScreens.add(new InspectRentalsPanel(panel, managePanel));
        menuScreens.add(new RentalRefundsPanel(panel));

        return menuScreens;
    }

    @Override
    protected String getScreenTitle() {
        return SCREEN_NAME;
    }
}
