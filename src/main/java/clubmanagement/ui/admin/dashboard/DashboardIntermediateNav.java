package clubmanagement.ui.admin.dashboard;

import clubmanagement.model.entity.Employee;
import clubmanagement.ui.admin.dashboard.comparison.ComparativeDashboardScreen;
import clubmanagement.ui.admin.dashboard.single.DashboardScreen;
import clubmanagement.ui.contract.AbstractIntermediateMenu;
import clubmanagement.ui.contract.AbstractSectionPanel;
import clubmanagement.ui.contract.NavMenuElement;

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
