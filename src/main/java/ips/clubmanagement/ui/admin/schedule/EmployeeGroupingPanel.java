package ips.clubmanagement.ui.admin.schedule;

import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Schedule;
import ips.clubmanagement.model.service.schedule.ScheduleService;
import ips.clubmanagement.ui.util.ColorUtil;
import ips.clubmanagement.ui.util.PanelUtil;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import java.awt.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

public class EmployeeGroupingPanel extends JPanel {

    private final List<EmployeeScheduleLabel> labels = new ArrayList<>();
    private final BiConsumer<Employee, List<Schedule>> labelAction;

    public EmployeeGroupingPanel(
            String groupingName,
            List<Employee> employees,
            Map<Employee, List<Schedule>> schedulesByEmployee,
            ScheduleService scheduleService,
            BiConsumer<Employee, List<Schedule>> action) {

        this.labelAction = action;

        setLayout(new BorderLayout());

        setBorder(new EmptyBorder(12, 15, 12, 15));
        add(getPanelNorth(groupingName), BorderLayout.NORTH);

        add(employeesSchedulesPanel(employees, schedulesByEmployee, scheduleService), BorderLayout.CENTER);
    }

    public void onDateChange(LocalDate date) {
        for(EmployeeScheduleLabel label : labels) {
            label.onDateChange(date);
        }
    }

    public void onTimeChange(LocalTime time) {
        for(EmployeeScheduleLabel label : labels) {
            label.onTimeChange(time);
        }
    }

    private JPanel getPanelNorth(String groupingName) {
        // Header
        JLabel titleLabel = new JLabel(groupingName);
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 14f));

        JPanel panelNorth = new JPanel(new BorderLayout());
        panelNorth.add(titleLabel, BorderLayout.CENTER);
        Color borderColor = ColorUtil.getFromLaf(
                "Separator.foreground",
                new Color(235,238,242));
        panelNorth.setBorder(new MatteBorder(0, 0, 1, 0, borderColor));
        return panelNorth;
    }

    private JPanel employeesSchedulesPanel(List<Employee> employees, Map<Employee,
            List<Schedule>> schedulesByEmployee, ScheduleService scheduleService) {

        JPanel panel = PanelUtil.panelBoxY();
        panel.setBorder(new EmptyBorder(8, 0, 0, 0));

        if (employees == null || employees.isEmpty()) {
            JLabel emptyLabel = new JLabel("No hay empleados en esta agrupación");
            emptyLabel.setFont(emptyLabel.getFont().deriveFont(Font.ITALIC, 12f));
            Color emptyColor = ColorUtil.getFromLaf(
                    "Label.disabledForeground",
                    new Color(128, 134, 139));

            emptyLabel.setForeground(emptyColor);
            panel.add(emptyLabel);
        } else {
            for (Employee employee : employees) {
                // Vignette for name clarity
                List<Schedule> employeeSchedules = schedulesByEmployee.getOrDefault(employee, new ArrayList<>());

                EmployeeScheduleLabel empLabel = new EmployeeScheduleLabel(
                        employee, employeeSchedules, scheduleService,labelAction
                );
                labels.add(empLabel);
                panel.add(empLabel);
            }
        }
        return panel;
    }
}