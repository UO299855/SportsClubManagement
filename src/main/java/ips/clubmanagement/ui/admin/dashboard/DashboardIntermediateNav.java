package ips.clubmanagement.ui.admin.dashboard;

import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.ui.admin.dashboard.comparison.ComparativeDashboardScreen;
import ips.clubmanagement.ui.admin.dashboard.single.DashboardScreen;
import ips.clubmanagement.ui.contract.AbstractIntermediateMenu;
import ips.clubmanagement.ui.contract.AbstractSectionPanel;
import ips.clubmanagement.ui.contract.NavMenuElement;

import java.util.List;

public class DashboardIntermediateNav extends AbstractIntermediateMenu<Employee> {
    public final static String SCREEN_NAME = "Paneles de estadísticas";

    public DashboardIntermediateNav(AbstractSectionPanel<Employee> panel) {
        super(panel);
    }

    @Override
    protected List<NavMenuElement<Employee>> getMenuElements(AbstractSectionPanel<Employee> panel) {
        return List.of(
                new DashboardScreen(panel),
                new ComparativeDashboardScreen(panel)
        );
    }

    @Override
    protected String getScreenTitle() {
        return SCREEN_NAME;
    }
}
