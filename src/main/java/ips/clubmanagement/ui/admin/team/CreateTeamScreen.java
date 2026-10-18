package ips.clubmanagement.ui.admin.team;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Facility;
import ips.clubmanagement.model.service.FacilityService;
import ips.clubmanagement.model.service.ServiceFactory;
import ips.clubmanagement.model.service.team.TeamService;
import ips.clubmanagement.model.service.employee.EmployeeService;
import ips.clubmanagement.ui.contract.AbstractReturnScreen;
import ips.clubmanagement.ui.contract.ParentScreen;
import ips.clubmanagement.ui.util.DialogUtil;
import ips.clubmanagement.ui.util.GbcUtil;
import ips.clubmanagement.ui.util.PanelUtil;

import javax.swing.*;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.util.List;

public class CreateTeamScreen extends AbstractReturnScreen {

    private final EmployeeService employeeService;
    private final FacilityService facilityService;
    private final TeamService teamService;

    private List<Employee> employeesWithoutTeam;
    private List<Facility> facilitiesWithoutTeam;
    private TeamSelectedPane<Employee> employeesSelect;
    private TeamSelectedPane<Facility> facilitiesSelect;
    private JTextField teamNameField;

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


    public CreateTeamScreen(ParentScreen parent) {
        super(parent);
        ServiceFactory serviceFactory = Factories.service;
        this.employeeService = serviceFactory.createEmployeeService();
        this.facilityService = serviceFactory.createFacilityService();
        this.teamService = serviceFactory.createTeamService();
    }

    @Override
    public void onShow(Employee e) {
        this.facilitiesWithoutTeam = this.facilityService.facilitesWithoutTeam();
        this.employeesWithoutTeam = this.employeeService.employeesWithoutTeam();
        getEmployeesSelect().fill(this.employeesWithoutTeam, Employee::getName);
        getFacilitiesSelect().fill(this.facilitiesWithoutTeam, Facility::getName);
    }

    private JPanel getPanelNorth() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.add(new JLabel(), GbcUtil.hSplit(.2,0,0));
        JPanel center = PanelUtil.panelBoxY();
        JLabel labelName = new JLabel("Nombre del equipo:");
        labelName.setAlignmentX(JLabel.LEADING);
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
        JTabbedPane pane = new JTabbedPane();
        pane.addTab(
                TabView.EMPLOYEES.title,
                null,
                getEmployeesSelect(),
                TabView.EMPLOYEES.tooltip
        );
        pane.addTab(
                TabView.FACILITIES.title,
                null,
                getFacilitiesSelect(),
                TabView.FACILITIES.tooltip
        );
        return pane;
    }

    private TeamSelectedPane<Employee> getEmployeesSelect() {
        if(this.employeesSelect != null) return this.employeesSelect;
        this.employeesSelect = new TeamSelectedPane<>("Empleados sin equipo");
        return this.employeesSelect;
    }

    private TeamSelectedPane<Facility> getFacilitiesSelect() {
        if(this.facilitiesSelect != null) return this.facilitiesSelect;
        this.facilitiesSelect = new TeamSelectedPane<>("Instalaciones sin equipo");
        return this.facilitiesSelect;
    }

    private void onCreate() {
        List<Employee> employees = getEmployeesSelect().getSelectedChoices();
        List<Facility> facilities = getFacilitiesSelect().getSelectedChoices();
        try {
            teamService.createTeam(getTeamNameField().getText().trim(),
                    employees.stream().map(Employee::getId).toList(),
                    facilities
            );
        } catch(BusinessException e) {
            DialogUtil.showInfo(this, e.getMessage());
        }
    }

    @Override
    public String getScreenTitle() {
        return "Crear un nuevo equipo";
    }
}
