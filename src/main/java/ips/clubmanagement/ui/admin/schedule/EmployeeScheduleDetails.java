package ips.clubmanagement.ui.admin.schedule;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Schedule;
import ips.clubmanagement.model.service.schedule.ScheduleService;
import ips.clubmanagement.model.service.schedule.ScheduleService.TimeInterval;
import ips.clubmanagement.ui.util.*;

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
            getSchedulePanel().updateSchedule(-1,-1);
        } else {
            TimeInterval interval = optInterval.get();
            getLabelInterval().setText(String.format(
                    "%s-%s", interval.startTime(), interval.endTime()
            ));
            getSchedulePanel().updateSchedule(
                    interval.startTime().getHour(),
                    interval.endTime().getHour()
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

    private static class SchedulePanel extends JPanel {

        private final int openingTime;
        private final int closingTime;

        private int employeeStart;
        private int employeeEnd;

        public SchedulePanel() {
            this.openingTime = Schedule.OPENING_TIME.getHour();
            this.closingTime = Schedule.CLOSING_TIME.getHour();


            this.employeeStart = -1;
            this.employeeEnd = -1;

        }


        public void updateSchedule(int employeeStart, int employeeEnd) {
            this.employeeStart = employeeStart;
            this.employeeEnd = employeeEnd;

            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2d = (Graphics2D) g;
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int totalHoras = closingTime - openingTime;
            if (totalHoras <= 0) return;

            int leftPadding = 50;
            int rightPadding = 20;
            int marginTop = 20;
            int availableHeight = getHeight() - (2 * marginTop);

            double heightPerHour = (double) availableHeight / totalHoras;
            int lineWidth = getWidth() - leftPadding - rightPadding;

            // Draw shady background if there is a valid shift
            // Draw shady background with gradient
            if (employeeStart >= 0 && employeeEnd >= 0 &&
                    employeeStart >= openingTime && employeeEnd <= closingTime &&
                    employeeStart < employeeEnd) {

                double yStart = marginTop + (employeeStart - openingTime) * heightPerHour;
                double shadowHeight = (employeeEnd - employeeStart) * heightPerHour;

                int xFill = leftPadding + 30;
                int filledWidth = lineWidth - 60;

                Color accent = ColorUtil.accent(new Color(70, 130, 180));
                Color background = UIManager.getColor("Panel.background");
                if (background == null) background = Color.WHITE;

                // Lower corner
                Color top = ColorUtil.withAlpha(accent, 220);
                Color bottom = ColorUtil.withAlpha(
                        ColorUtil.blend(accent, background, 0.35f), 220);

                GradientPaint gradient = new GradientPaint(
                        0, (int) yStart, top,
                        0, (int) (yStart + shadowHeight), bottom
                );
                g2d.setPaint(gradient);
                g2d.fillRoundRect(xFill, (int) yStart, filledWidth, (int) shadowHeight, 15, 15);

                // Border
                g2d.setColor(ColorUtil.withAlpha(accent, 255));
                g2d.setStroke(new BasicStroke(2));
                g2d.drawRoundRect(xFill, (int) yStart, filledWidth, (int) shadowHeight, 15, 15);
            }

            // Dividers and time labels
            g2d.setColor(ColorUtil.getFromLaf("Label.disabledForeground", Color.DARK_GRAY));
            g2d.setFont(new Font("Sans Seriff", Font.PLAIN, 14));
            g2d.setStroke(new BasicStroke(1));
            for (int i = 0; i <= totalHoras; i++) {
                int currentTime = openingTime + i;
                int yPos = (int) (marginTop + (i * heightPerHour));

                // Time number
                String timeStr = String.format("%s%d", currentTime<10 ? "0":"" ,currentTime);
                g2d.drawString(timeStr, 15, yPos + 5);

                // Horizontal line
                g2d.drawLine(leftPadding, yPos, leftPadding + lineWidth, yPos);
            }
        }
    }
}
