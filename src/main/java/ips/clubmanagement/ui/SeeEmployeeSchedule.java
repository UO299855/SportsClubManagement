package ips.clubmanagement.ui;

import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Facility;
import ips.clubmanagement.model.entity.Schedule;
import ips.clubmanagement.model.entity.Team;
import ips.clubmanagement.model.service.TeamService;
import ips.clubmanagement.ui.contract.AbstractReturnScreen;
import ips.clubmanagement.ui.util.ComboUtil;

import java.time.LocalTime;
import java.util.Arrays;
import java.util.List;

import javax.swing.*;
import java.awt.*;
import java.util.Map;

public class SeeEmployeeSchedule extends AbstractReturnScreen {

    private JScrollPane teamsPane;
    private JScrollPane facilitiesPane;
    private JPanel cardPanel;
    private CardLayout cardLayout;
    private JComboBox<ScheduleViewMode> viewModeCombo;
    private JComboBox<LocalTime> timeCombo;

    enum ScheduleViewMode {
        BY_TEAM("Agrupar por equipos"),
        BY_FACILITY("Agrupar por instalaciones");
        final String name;
        private ScheduleViewMode(String name) {this.name = name;}
        @Override
        public String toString() {
            return this.name;
        }
    }

    final static String SCREEN_NAME = "Ver disponibilidad de los empleados";
    private Map<Team, List<Facility>> facilitiesByTeam;
    private Map<Team, List<Employee>> employeesByTeam;

    // TODO refactor once implemented
    private TeamService teamService;

    public SeeEmployeeSchedule(AdminPanel adminPanel) {
        super(adminPanel);
    }

    @Override
    public String getScreenTitle() {
        return SCREEN_NAME;
    }

    @Override
    protected JPanel getCenterPanel() {
        JPanel centerPanel = new JPanel(new BorderLayout());
        centerPanel.add(getConfigPanel(), BorderLayout.NORTH);
        centerPanel.add(getCardPanel(), BorderLayout.CENTER);
        return centerPanel;
    }

    private JPanel getCardPanel() {
        if(this.cardPanel != null) return this.cardPanel;
        this.cardPanel = new JPanel(this.cardLayout = new CardLayout());
        this.cardPanel.add(getTeamsPane(), ScheduleViewMode.BY_TEAM.name);
        this.cardPanel.add(getFacilitiesPane(), ScheduleViewMode.BY_FACILITY.name);
        return this.cardPanel;
    }

    @Override
    public void onShow(Employee e) {
        // TODO remake once implemented
        //this.facilitiesByTeam = teamService.getFacilitiesByTeam();
        //this.employeesByTeam = teamService.getEmployeesByTeam();
    }

    private JPanel getConfigPanel() {
        JPanel configPanel = new JPanel(new FlowLayout());
        configPanel.add(getViewModeCombo());
        configPanel.add(getTimeCombo());
        return configPanel;
    }

    private void checkForFillInfo() {
        fillFacilities();
        fillTeamsPane();
    }

    private JComboBox<ScheduleViewMode> getViewModeCombo() {
        if (this.viewModeCombo != null) return this.viewModeCombo;
        this.viewModeCombo = ComboUtil.comboFromValues(
                Arrays.stream(ScheduleViewMode.values()).toList(),
                ScheduleViewMode.BY_TEAM);
        viewModeCombo.setModel(new DefaultComboBoxModel<ScheduleViewMode>(ScheduleViewMode.values()));
        ComboUtil.onSelect(viewModeCombo, (viewMode) -> {
            this.cardLayout.show(this.cardPanel, viewMode.name);
        });
        return viewModeCombo;
    }

    private JComboBox<LocalTime> getTimeCombo() {
        if(this.timeCombo != null) return this.timeCombo;
        this.timeCombo = ComboUtil.comboFromValues(Schedule.getOpeningTimes());
        ComboUtil.onSelect(this.timeCombo, hour -> checkForFillInfo());
        return this.timeCombo;
    }

    private JScrollPane getTeamsPane() {
        if(this.teamsPane != null) return this.teamsPane;
        this.teamsPane = new JScrollPane();
        return this.teamsPane;
    }

    private void fillTeamsPane() {
        JScrollPane pane = this.getTeamsPane();
        for (Map.Entry<Team, List<Employee>> entry : this.employeesByTeam.entrySet()) {
            pane.add(new EmployeeGroupingPanel(entry.getKey().getName(), entry.getValue()));
        }
    }

    private void fillFacilities() {
        JScrollPane pane = this.getFacilitiesPane();
        for (Map.Entry<Team, List<Employee>> entry : this.employeesByTeam.entrySet()) {
            List<Facility> facilities = this.facilitiesByTeam.get(entry.getKey());
            for(Facility facility : facilities) {
                pane.add(new EmployeeGroupingPanel(facility.getName(), entry.getValue()));
            }
        }
    }

    private JScrollPane getFacilitiesPane() {
        if(this.facilitiesPane != null) return this.facilitiesPane;
        this.facilitiesPane = new JScrollPane();
        return this.facilitiesPane;
    }

    private static class EmployeeGroupingPanel extends JPanel {
        private EmployeeGroupingPanel(String groupingName, List<Employee> employees) {
            setLayout(new BorderLayout());
            add(new JLabel(groupingName), BorderLayout.NORTH);
            add(employeesSchedulesPanel(employees));
        }

        private JPanel employeesSchedulesPanel(List<Employee> employees) {
            JPanel panel = new JPanel();
            panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
            for(Employee employee : employees) {
                panel.add(new JLabel(employee.getName()));
            }
            return panel;
        }
    }

}