package ips.clubmanagement.ui.admin.team;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Facility;
import ips.clubmanagement.model.entity.Team;
import ips.clubmanagement.model.service.FacilityService;
import ips.clubmanagement.model.service.employee.EmployeeService;
import ips.clubmanagement.ui.contract.AbstractReturnScreen;
import ips.clubmanagement.ui.contract.ParentScreen;
import ips.clubmanagement.ui.util.GbcUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public class DeselectTeamMembers extends AbstractReturnScreen {

    private final FacilityService facilityService = Factories.service.createFacilityService();
    private final EmployeeService employeeService = Factories.service.createEmployeeService();
    private TabView lastView;

    private final TeamMemberGrouping<Facility> facilityTeamMemberGrouping =
            new TeamMemberGrouping<>(1,"instalaciones",Facility::getName);
    private final TeamMemberGrouping<Employee> employeeTeamMemberGrouping =
            new TeamMemberGrouping<>(2,"empleados",Employee::getName);

    private enum TabView {
        EMPLOYEES("Empleados", "Desvincular empleados de su equipo"),
        FACILITIES("Instalaciones", "Desvincular instalaciones de su equipo");

        final String title;
        final String tooltip;

        TabView(String title, String tooltip) {
            this.title = title;
            this.tooltip = tooltip;
        }
    }

    @Override
    public void onShow(Employee employee) {
        initCenterPanel();
        this.facilityTeamMemberGrouping.fillGroupings(
                this.facilityService.getFacilitiesByTeam(false)
        );

        this.employeeTeamMemberGrouping.fillGroupings(
                this.employeeService.getEmployeesByTeam(false, false)
        );
    }

    public DeselectTeamMembers(ParentScreen parent) {
        super(parent, true);
    }

    @Override
    protected JPanel getCenterPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.add(getPanelSouth(), BorderLayout.SOUTH);
        panel.add(getTabbedPane(), BorderLayout.CENTER);
        return panel;
    }

    private JPanel getPanelSouth() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(new EmptyBorder(0,0,0,20));
        panel.add(new JLabel(),GbcUtil.hSplit(.95,0,0));
        JButton button = new JButton("Desvincular");
        panel.add(button,GbcUtil.hSplit(.001,0,1));
        button.addActionListener(e->{}); //TODO con funcionalidad
        return panel;
    }

    private JTabbedPane getTabbedPane() {
        JTabbedPane pane = new JTabbedPane();
        pane.addTab(
                TabView.EMPLOYEES.title,
                null,
                this.employeeTeamMemberGrouping,
                TabView.EMPLOYEES.tooltip
        );
        pane.addTab(
                TabView.FACILITIES.title,
                null,
                this.facilityTeamMemberGrouping,
                TabView.FACILITIES.tooltip
        );
        return pane;
    }

    @Override
    public String getScreenTitle() {
        return "Desvincular empleados o instalaciones";
    }

    private static class TeamMemberGrouping<T> extends JPanel {
        private final int minLeftOut;
        private final String categoryName;
        private final Function<T, String> namer;
        private final List<TeamSelectedPaneWithMinimum<T>> selectedPaneList = new ArrayList<>();

        private TeamMemberGrouping(int minLeftOut, String categoryName, Function<T,String> namer) {
            this.minLeftOut = minLeftOut;
            this.namer = namer;
            this.categoryName = categoryName;
            setPreferredSize(new Dimension(200,200));

            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        }

        private void fillGroupings(Map<Team, List<T>> map) {
            selectedPaneList.clear();
            removeAll();

            for(Map.Entry<Team, List<T>> entry : map.entrySet()) {
                if(entry.getValue().size() <= this.minLeftOut) continue;
                TeamSelectedPaneWithMinimum<T> selectedPane =
                        new TeamSelectedPaneWithMinimum<>(entry.getKey().getName(), this.minLeftOut);
                this.selectedPaneList.add(selectedPane);
                selectedPane.fill(entry.getValue(), namer);
                this.add(selectedPane);
            }

            if(selectedPaneList.isEmpty()) {
                add(new JLabel(String.format("Ningún equipo tiene %s de más para desvincular.\n" +
                        "Todos tienen el número mínimo para formar un equipo (%d)",
                        this.categoryName,this.minLeftOut)));
            }

            revalidate();
            repaint();
        }

        private List<T> getSelected() {
            List<T> allSelected = new ArrayList<>();
            for(var pane : this.selectedPaneList) {
                allSelected.addAll(pane.getSelectedChoices());
            }
            return allSelected;
        }
    }
}
