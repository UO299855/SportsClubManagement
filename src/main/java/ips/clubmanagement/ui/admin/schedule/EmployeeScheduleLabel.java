package ips.clubmanagement.ui.admin.schedule;

import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Schedule;
import ips.clubmanagement.model.service.ScheduleService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class EmployeeScheduleLabel extends JLabel {

    private final Employee employee;
    private final ScheduleService scheduleService;
    private final List<Schedule> scheduleList;

    public EmployeeScheduleLabel(Employee employee, List<Schedule> scheduleList,
                                 ScheduleService scheduleService) {
        this.employee = employee;
        this.scheduleList = scheduleList;
        this.scheduleService = scheduleService;


        setFont(getFont().deriveFont(12.5f));
        setBorder(new EmptyBorder(3, 6, 3, 0));
        undeterminedStatus();
    }

    private void undeterminedStatus() {
        setText("• " + employee.getName());
        setToolTipText("");
        setForeground(new Color(90, 95, 105));
    }

    private void unavailableStatus(LocalDate date) {
        setToolTipText(String.format(
                "Employee %s is not available for day %s",
                this.employee.getName(), date
        ));
        setText("X " + employee.getName());
        setForeground(new Color(154, 10, 10));
    }

    private void availableStatus(LocalDate date, ScheduleService.TimeInterval interval) {
        setToolTipText(String.format(
                "Available %s-%s on %s",
                interval.startTime(),
                interval.endTime(),
                date
        ));
        setText("✓ " + employee.getName());
        setForeground(new Color(36, 131, 23));
    }

    public void onDateChange(LocalDate date) {
        if (date == null) {
            undeterminedStatus();
            return;
        }
        Optional<ScheduleService.TimeInterval> optInterval = scheduleService.shiftForDate(scheduleList, date);
        if(optInterval.isEmpty()) {
            unavailableStatus(date);
        } else {
            ScheduleService.TimeInterval interval = optInterval.get();
            availableStatus(date,interval);
        }
    }
}
