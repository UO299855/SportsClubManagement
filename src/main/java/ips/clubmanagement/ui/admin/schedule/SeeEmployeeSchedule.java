package ips.clubmanagement.ui.admin.schedule;

import com.github.lgooddatepicker.components.DatePicker;
import com.github.lgooddatepicker.components.DatePickerSettings;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Facility;
import ips.clubmanagement.model.entity.Schedule;
import ips.clubmanagement.model.entity.Team;
import ips.clubmanagement.model.service.employee.EmployeeService;
import ips.clubmanagement.model.service.facilty.FacilityService;
import ips.clubmanagement.model.service.schedule.ScheduleService;
import ips.clubmanagement.ui.admin.AdminPanel;
import ips.clubmanagement.ui.component.ThemeAwareDatePicker;
import ips.clubmanagement.ui.contract.AbstractTerminalScreen;
import ips.clubmanagement.ui.contract.HostPanel;
import ips.clubmanagement.ui.contract.TerminalScreen;
import ips.clubmanagement.ui.util.ComboUtil;
import ips.clubmanagement.ui.util.PanelUtil;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;

import javax.swing.*;
import java.awt.*;
import java.util.List;

public class SeeEmployeeSchedule extends AbstractTerminalScreen<Employee> {

    private ViewModePanel teamsPane;
    private ViewModePanel facilitiesPanel;
    private JPanel cardPanel;
    private CardLayout cardLayout;
    private JComboBox<ScheduleViewMode> viewModeCombo;
    private JComboBox<LocalTime> timeCombo;
    private DatePicker datePicker;
    private Map<Employee, List<Schedule>> schedulesByEmployee;
    private EmployeeScheduleDetails employeeScheduleDetails;
    private ScheduleViewMode lastViewMode;


    enum ScheduleViewMode {
        BY_TEAM("Agrupar por equipos"),
        BY_FACILITY("Agrupar por instalaciones");
        final String name;
        ScheduleViewMode(String name) {this.name = name;}
        @Override
        public String toString() {
            return this.name;
        }
    }

    final static String SCREEN_NAME = "Ver disponibilidad de los empleados";
    private Map<Team, List<Facility>> facilitiesByTeam;
    private Map<Team, List<Employee>> employeesByTeam;

    private final FacilityService facilityService = Factories.service.createFacilityService();
    private final EmployeeService employeeService = Factories.service.createEmployeeService();
    private final ScheduleService scheduleService = Factories.service.createScheduleService();

    public SeeEmployeeSchedule(HostPanel<Employee> adminPanel) {
        super(adminPanel);
    }

    @Override
    public String getScreenTitle() {
        return SCREEN_NAME;
    }

    @Override
    public JPanel getCenterPanel() {
        JPanel centerPanel = new JPanel(new BorderLayout());
        centerPanel.add(getConfigPanel(), BorderLayout.NORTH);
        centerPanel.add(getCardPanel(), BorderLayout.CENTER);
        return centerPanel;
    }

    @Override
    public void onLeave() {
        this.lastViewMode = ComboUtil.getSelected(getViewModeCombo());
    }

    private JPanel getCardPanel() {
        if(this.cardPanel != null) return this.cardPanel;
        this.cardPanel = new JPanel(this.cardLayout = new CardLayout());

        this.cardPanel.add(
                PanelUtil.scrollFromSpeed(getTeamsPanel(), 16),
                ScheduleViewMode.BY_TEAM.name);
        this.cardPanel.add(
                PanelUtil.scrollFromSpeed(getFacilitiesPanel(), 16),
                ScheduleViewMode.BY_FACILITY.name);
        this.cardPanel.add(
                getEmployeeScheduleDetails(),
                EmployeeScheduleDetails.VIEW_NAME);
        return this.cardPanel;
    }


    @Override
    public void onShow(Employee e) {
        this.facilitiesByTeam = facilityService.getFacilitiesByTeam();
        this.employeesByTeam = employeeService.getEmployeesByTeam(false, true);
        this.schedulesByEmployee = scheduleService.schedulesByEmployee();
        ComboUtil.deselectCombo(this.getTimeCombo());

        ScheduleViewMode view = this.lastViewMode == null ? ScheduleViewMode.BY_TEAM : this.lastViewMode;
        ComboUtil.selectCombo(getViewModeCombo(), view);
        this.cardLayout.show(this.cardPanel, view.name);
        getViewModeCombo().setEnabled(true);

        JPanel[] panels = {getTeamsPanel(), getFacilitiesPanel()};
        for(JPanel panel : panels) panel.removeAll();
        fillFacilities();
        fillTeamsPane();
        for(JPanel panel : panels) {
            panel.revalidate();
            panel.repaint();
        }
    }

    private JPanel getConfigPanel() {
        JPanel configPanel = new JPanel(new FlowLayout());
        configPanel.add(getViewModeCombo());
        configPanel.add(getTimeCombo());
        configPanel.add(getDatePicker());
        return configPanel;
    }

    private DatePicker getDatePicker() {
        if (this.datePicker != null) return this.datePicker;

        DatePickerSettings settings = new DatePickerSettings();
        settings.setFormatForDatesCommonEra("dd/MM/yyyy");
        this.datePicker = new ThemeAwareDatePicker(settings);
        datePicker.setDate(LocalDate.now());

        // Only allow dates for today or later
        settings.setVetoPolicy(date -> !date.isBefore(LocalDate.now()));

        // Listener to pick the date
        this.datePicker.addDateChangeListener(event -> {
            LocalDate date = event.getNewDate();
            getFacilitiesPanel().onDateChange(date);
            getTeamsPanel().onDateChange(date);
            getEmployeeScheduleDetails().onDateChange(date);
        });

        return this.datePicker;
    }

    private JComboBox<ScheduleViewMode> getViewModeCombo() {
        if (this.viewModeCombo != null) return this.viewModeCombo;
        this.viewModeCombo = ComboUtil.comboFromValues(
                Arrays.stream(ScheduleViewMode.values()).toList(),
                ScheduleViewMode.BY_TEAM);
        viewModeCombo.setModel(new DefaultComboBoxModel<>(ScheduleViewMode.values()));
        ComboUtil.onSelect(viewModeCombo, (viewMode) ->
            this.cardLayout.show(this.cardPanel, viewMode.name)
        );
        return viewModeCombo;
    }

    private JComboBox<LocalTime> getTimeCombo() {
        if(this.timeCombo != null) return this.timeCombo;
        this.timeCombo = ComboUtil.comboFromValues(Schedule.getOpeningTimes());
        ComboUtil.onSelect(this.timeCombo, time -> {
            getTeamsPanel().onTimeChange(time);
            getFacilitiesPanel().onTimeChange(time);
        });
        return this.timeCombo;
    }

    private ViewModePanel getTeamsPanel() {
        if(this.teamsPane != null) return this.teamsPane;
        this.teamsPane = new ViewModePanel();
        return this.teamsPane;
    }

    private void fillTeamsPane() {
        ViewModePanel panel = this.getTeamsPanel();
        List<Employee> noTeamEmployees = employeesByTeam.getOrDefault(null, List.of());
        if(!noTeamEmployees.isEmpty()) {
            panel.addGrouping(new EmployeeGroupingPanel(
                    "Sin equipo",
                    noTeamEmployees,
                    this.scheduleService.schedulesByEmployee(),
                    this.scheduleService,
                    this::seeDetailsView
            ));
        }

        for (Map.Entry<Team, List<Employee>> entry : this.employeesByTeam.entrySet()) {
            if(entry.getKey() == null) continue;
            panel.addGrouping(new EmployeeGroupingPanel(entry.getKey().getName(),
                    entry.getValue(), this.schedulesByEmployee, this.scheduleService,
                    this::seeDetailsView
            ));
        }
    }

    private void fillFacilities() {
        ViewModePanel panel = this.getFacilitiesPanel();
        List<Employee> noTeamEmployees = employeesByTeam.getOrDefault(null, List.of());
        if(!noTeamEmployees.isEmpty()) {
            panel.addGrouping(new EmployeeGroupingPanel(
                    "Sin instalaciones asociadas",
                    noTeamEmployees,
                    this.scheduleService.schedulesByEmployee(),
                    this.scheduleService,
                    this::seeDetailsView
            ));
        }

        for (Map.Entry<Team, List<Employee>> entry : this.employeesByTeam.entrySet()) {
            List<Facility> facilities = this.facilitiesByTeam.get(entry.getKey());
            if(entry.getKey() == null) continue;
            for(Facility facility : facilities) {
                panel.addGrouping(new EmployeeGroupingPanel(
                        facility.getName(),
                        entry.getValue(),
                        this.scheduleService.schedulesByEmployee(),
                        this.scheduleService,
                        this::seeDetailsView));
            }
        }
    }

    private ViewModePanel getFacilitiesPanel() {
        if(this.facilitiesPanel != null) return this.facilitiesPanel;
        this.facilitiesPanel = new ViewModePanel();
        return this.facilitiesPanel;
    }

    private EmployeeScheduleDetails getEmployeeScheduleDetails() {
        if(this.employeeScheduleDetails != null) return this.employeeScheduleDetails;
        this.employeeScheduleDetails = new EmployeeScheduleDetails(this);
        return this.employeeScheduleDetails;
    }

    void seeDetailsView(Employee employee, List<Schedule> schedules) {
        this.lastViewMode = ComboUtil.getSelected(getViewModeCombo());
        getViewModeCombo().setEnabled(false);
        this.getEmployeeScheduleDetails().updateEmployee(employee, schedules);
        this.cardLayout.show(this.cardPanel,EmployeeScheduleDetails.VIEW_NAME);
        this.getEmployeeScheduleDetails().onDateChange(getDatePicker().getDate());
    }

    void returnToGeneralView() {
        getViewModeCombo().setEnabled(true);
        this.cardLayout.show(this.cardPanel,this.lastViewMode.name);
    }

    private static class ViewModePanel extends JPanel {
        private final List<EmployeeGroupingPanel> groupings = new ArrayList<>();

        private ViewModePanel() {
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        }

        private void onDateChange(LocalDate date) {
            for(EmployeeGroupingPanel grouping : groupings) {
                grouping.onDateChange(date);
            }
        }

        private void onTimeChange(LocalTime time) {
            for(EmployeeGroupingPanel grouping : groupings) {
                grouping.onTimeChange(time);
            }
        }

        @Override
        public void removeAll() {
            this.groupings.clear();
            super.removeAll();
        }

        private void addGrouping(EmployeeGroupingPanel grouping) {
            super.add(grouping);
            groupings.add(grouping);
        }
    }
}