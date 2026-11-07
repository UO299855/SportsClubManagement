package ips.clubmanagement.ui.admin.schedule;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Schedule;
import ips.clubmanagement.model.service.schedule.ScheduleService;
import ips.clubmanagement.model.type.TimeInterval;
import ips.clubmanagement.ui.component.SchedulePanel;
import ips.clubmanagement.ui.util.*;
import ips.clubmanagement.util.DateUtil;

import java.time.LocalDate;
import java.util.List;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.Optional;

public class EmployeeScheduleDetails  extends JPanel {

    final static String VIEW_NAME = "DETAILS";
    private final ScheduleService scheduleService;
    private final SeeEmployeeSchedule screen;

    private SchedulePanel schedulePanel;

    private List<Schedule> employeeSchedules;
    private JLabel labelName;
    private JLabel labelInterval;

    public EmployeeScheduleDetails(SeeEmployeeSchedule screen) {
        this.scheduleService = Factories.service.createScheduleService();
        this.screen = screen;

        setLayout(new BorderLayout());
        add(getPanelNorth(), BorderLayout.NORTH);
        add(getPanelCenter(), BorderLayout.CENTER);
    }

    void updateEmployee(Employee employee, List<Schedule> schedules) {
        this.employeeSchedules = schedules;
        getLabelName().setText(employee.getName());
    }

    void onDateChange(LocalDate date) {
        if(this.employeeSchedules == null) return;
        Optional<TimeInterval> optInterval = this.scheduleService.shiftForDate(employeeSchedules, date);
        if(optInterval.isEmpty()) {
            getLabelInterval().setText(date == null ? "" : "No trabaja el día " + date.format(DateUtil.SPAIN_DATE));
            getSchedulePanel().updateSchedules(List.of());
        } else {
            TimeInterval interval = optInterval.get();
            getLabelInterval().setText(String.format(
                    "%s-%s", interval.startTime(), interval.endTime()
            ));
            getSchedulePanel().updateSchedules(
                    List.of(interval)
            );
        }
    }

    private JPanel getPanelNorth() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton button = new JButton("X");
        button.addActionListener(e -> this.screen.returnToGeneralView());
        panel.add(button);
        return panel;
    }

    private JPanel getPanelCenter() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.add(getPanelLeft(), GbcUtil.hSplit(.2,0,0));
        panel.add(getPanelRight(),GbcUtil.hSplit(.8,0,1));
        return panel;
    }

    private JPanel getPanelRight() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(new EmptyBorder(0,0,0,20));
        panel.add(new JLabel(), GbcUtil.vSplit(.2,0,0));
        panel.add(getSchedulePanel(), GbcUtil.vSplit(.8,1,0));
        panel.add(new JLabel(), GbcUtil.vSplit(.2,2,0));
        return panel;
    }

    private JPanel getPanelLeft() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setPreferredSize(new Dimension(65, 0));
        panel.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 1));

        JPanel contentPanel = PanelUtil.panelBoxY();
        contentPanel.setOpaque(false);
        contentPanel.setBorder(BorderFactory.createEmptyBorder(40, 25, 40, 25));

        JLabel nameLabel = getLabelName();
        JLabel intervalLabel = getLabelInterval();

        contentPanel.add(nameLabel);
        contentPanel.add(intervalLabel);

        panel.add(contentPanel, BorderLayout.CENTER);
        return panel;
    }

    private JLabel getLabelInterval() {
        if(this.labelInterval == null) this.labelInterval = LabelUtil.createStyledLabel(new JLabel(), 14, false);
        return this.labelInterval;
    }

    private JLabel getLabelName() {
        if(this.labelName == null) this.labelName=  LabelUtil.createStyledLabel(new JLabel(), 14, false);
        return this.labelName;
    }

    private SchedulePanel getSchedulePanel() {
        if(this.schedulePanel != null) return this.schedulePanel;
        this.schedulePanel = new SchedulePanel();
        return this.schedulePanel;
    }
}
