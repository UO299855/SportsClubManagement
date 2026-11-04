package ips.clubmanagement.ui.admin.team;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Facility;
import ips.clubmanagement.model.entity.Team;
import ips.clubmanagement.model.service.facilty.FacilityService;
import ips.clubmanagement.model.service.ServiceFactory;
import ips.clubmanagement.model.service.team.TeamService;
import ips.clubmanagement.model.service.employee.EmployeeService;
import ips.clubmanagement.ui.contract.AbstractReturnScreen;
import ips.clubmanagement.ui.contract.ParentScreen;
import ips.clubmanagement.ui.util.DialogUtil;
import ips.clubmanagement.ui.util.GbcUtil;
import ips.clubmanagement.ui.util.PanelUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public class CreateTeamScreen extends AbstractReturnScreen<Employee> {

    private final EmployeeService employeeService;
    private final FacilityService facilityService;
    private final TeamService teamService;
    private final ParentScreen<Employee> parentWindow;

    private TeamSelectedPane<Employee> employeesSelect;
    private JTextField teamNameField;

    private final TeamMemberGrouping<Facility> facilityTeamMemberGrouping =
          new TeamMemberGrouping<>(
                    Team.MIN_FACILITIES,
                    "instalaciones",
                    Facility::getName);
    private JTabbedPane membersPanel;

    private enum TabView {
        EMPLOYEES("Empleados sin equipo", "Mostrar empleados que no tengan equipo asignado"),
        FACILITIES("Instalaciones", "Desvincular instalaciones de su equipo");

        final String title;
        final String tooltip;

        TabView(String title, String tooltip) {
            this.title = title;
            this.tooltip = tooltip;
        }
    }


    public CreateTeamScreen(ParentScreen<Employee> parent) {
        super(parent, true);
        this.parentWindow = parent;

        ServiceFactory serviceFactory = Factories.service;
        this.employeeService = serviceFactory.createEmployeeService();
        this.facilityService = serviceFactory.createFacilityService();
        this.teamService = serviceFactory.createTeamService();
    }

    @Override
    public void onShow(Employee e) {
        List<Employee> employeesWithoutTeam = this.employeeService.employeesWithoutTeam();
        getEmployeesSelect().fill(employeesWithoutTeam, Employee::getName);
        facilityTeamMemberGrouping.fillGroupings(this.facilityService.getFacilitiesByTeam());
        getTeamNameField().setText("");

        initCenterPanel();
        getMembersPanel().revalidate();
        getMembersPanel().repaint();
    }

    private JPanel getPanelNorth() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.add(new JLabel(), GbcUtil.hSplit(.2,0,0));
        JPanel center = PanelUtil.panelBoxY();
        JLabel labelName = new JLabel(" Nombre del equipo:");
        center.setBorder(new EmptyBorder(0,10,20,0));
        labelName.setAlignmentX(Component.LEFT_ALIGNMENT);
        center.add(Box.createVerticalStrut(10));
        labelName.setBackground(Color.WHITE);
        center.add(labelName);
        center.add(getTeamNameField());
        panel.add(center, GbcUtil.hSplit(.6,0,1));
        panel.add(new JLabel(), GbcUtil.hSplit(.2,0,2));
        return panel;
    }

    private JTextField getTeamNameField() {
        if(teamNameField != null) return teamNameField;
        this.teamNameField = new JTextField();
        teamNameField.setAlignmentX(Component.LEFT_ALIGNMENT);
        return teamNameField;
    }

    @Override
    protected JPanel getCenterPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.add(getPanelNorth(), BorderLayout.NORTH);
        panel.add(getMembersPanel(), BorderLayout.CENTER);
        JPanel south = new JPanel(new GridBagLayout());
        panel.add(south, BorderLayout.SOUTH);
        south.add(new JLabel(), GbcUtil.hSplit(.9,0,0));
        JButton button = new JButton("Crear equipo");
        button.addActionListener(e -> this.onCreate());
        south.add(button, GbcUtil.hSplit(.2,0,1));
        return panel;
    }

    private JTabbedPane getMembersPanel() {
        if(this.membersPanel != null) return membersPanel;
        membersPanel = new JTabbedPane();
        membersPanel.addTab(
                TabView.EMPLOYEES.title,
                null,
                getEmployeesSelect(),
                TabView.EMPLOYEES.tooltip
        );
        membersPanel.addTab(
                TabView.FACILITIES.title,
                null,
                PanelUtil.scrollFromSpeed(this.facilityTeamMemberGrouping,16),
                TabView.FACILITIES.tooltip
        );
        membersPanel.setBorder(new EmptyBorder(0,10,0,10));
        return membersPanel;
    }

    private TeamSelectedPane<Employee> getEmployeesSelect() {
        if(this.employeesSelect != null) return this.employeesSelect;
        this.employeesSelect = new TeamSelectedPane<>("Empleados sin equipo");
        return this.employeesSelect;
    }

    private void onCreate() {
        List<Employee> employees = getEmployeesSelect().getSelectedChoices();
        List<Facility> facilities = this.facilityTeamMemberGrouping.getSelected();
        try {
            teamService.createTeam(getTeamNameField().getText().trim(),
                    employees.stream().map(Employee::getId).toList(),
                    facilities
            );
            DialogUtil.showInfo(this, "Equipo creado adecuadamente");
            this.parentWindow.backToParent();
        } catch(BusinessException e) {
            DialogUtil.showInfo(this, e.getMessage());
        }
    }

    @Override
    public String getScreenTitle() {
        return "Crear un nuevo equipo";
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

            //setPreferredSize(new Dimension(200,200));
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        }

        private void fillGroupings(Map<Team, List<T>> map) {
            selectedPaneList.clear();
            removeAll();

            for(Map.Entry<Team, List<T>> entry : map.entrySet()) {
                if(entry.getValue().size() <= this.minLeftOut) continue;
                TeamSelectedPaneWithMinimum<T> selectedPane =
                        new TeamSelectedPaneWithMinimum<>(
                                entry.getKey().getName(),
                                this.minLeftOut);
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
