package ips.clubmanagement.ui.admin.schedule;

import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Schedule;
import ips.clubmanagement.model.service.schedule.ScheduleService;
import ips.clubmanagement.model.service.schedule.ScheduleService.TimeInterval;
import ips.clubmanagement.ui.util.ColorUtil;
import ips.clubmanagement.ui.util.DateUtil;
import ips.clubmanagement.ui.util.LabelUtil;

import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;

public class EmployeeScheduleLabel extends JLabel {

    private static final Color COLOR_RED = new Color(154, 10, 10);
    private static final Color COLOR_GREEN = new Color(36, 131, 23);

    private static final Border LABEL_BORDER = new EmptyBorder(3, 6, 3, 0);

    private final Employee employee;
    private final ScheduleService scheduleService;
    private final List<Schedule> scheduleList;

    // Pre-computed label texts to avoid String allocations on state updates
    private final String textUndetermined;
    private final String textUnavailable;
    private final String textAvailable;

    private LocalDate selectedDate;
    private LocalTime selectedTime;

    // Cached interval for selectedDate to avoid repeating lookup queries on time changes
    private TimeInterval cachedInterval;

    public EmployeeScheduleLabel(Employee employee, List<Schedule> scheduleList,
                                 ScheduleService scheduleService,
                                 BiConsumer<Employee, List<Schedule>> action) {
        this.employee = employee;
        this.scheduleList = scheduleList;
        this.scheduleService = scheduleService;

        // Pre-build display strings once during initialization
        String name = employee.getName();
        this.textUndetermined = "• " + name;
        this.textUnavailable = "X " + name;
        this.textAvailable = "✓ " + name;

        setFont(getFont().deriveFont(12.5f));
        setBorder(LABEL_BORDER);
        updateVisualState();

        LabelUtil.registerOnClick(this, () -> action.accept(employee, scheduleList));
    }

    private static Color colorUndetermined() {
        return ColorUtil.getFromLaf(
                "Label.foreground",
                new Color(90, 95, 105)
        );
    }

    public void onDateChange(LocalDate date) {
        // Skip processing if date hasn't changed
        if (Objects.equals(this.selectedDate, date)) {
            return;
        }

        this.selectedDate = date;

        // Fetch and cache the interval only when selectedDate actually changes
        if (date == null) {
            this.cachedInterval = null;
            setToolTipText(null);
        } else {
            this.cachedInterval = scheduleService.shiftForDate(scheduleList, date).orElse(null);
            updateToolTipText(date, this.cachedInterval);
        }

        updateVisualState();
    }

    public void onTimeChange(LocalTime time) {
        // Skip processing if time hasn't changed
        if (Objects.equals(this.selectedTime, time)) {
            return;
        }

        this.selectedTime = time;
        updateVisualState();
    }

    /**
     * Updates label text and color based on cached interval and current selections.
     */
    private void updateVisualState() {
        if (selectedDate == null) {
            applyStyle(textUndetermined, colorUndetermined());
            return;
        }

        // Employee does not work on this date
        if (cachedInterval == null) {
            applyStyle(textUnavailable, COLOR_RED);
            return;
        }

        // Employee works on this date; status depends on selectedTime
        if (selectedTime == null) {
            applyStyle(textUndetermined, colorUndetermined());
        } else if (cachedInterval.containsNotLast(selectedTime)) {
            applyStyle(textAvailable, COLOR_GREEN);
        } else {
            applyStyle(textUnavailable, COLOR_RED);
        }
    }

    /**
     * Updates tooltip text only when selectedDate or shift interval changes.
     */
    private void updateToolTipText(LocalDate date, TimeInterval interval) {
        if (interval == null) {
            setToolTipText(employee.getName() + " no está disponible el día " + date);
        } else {
            setToolTipText("Disponible " + interval.startTime() + "-" + interval.endTime()
                    + " el día " + date.format(DateUtil.SPAIN_DATE));
        }
    }

    /**
     * Prevents triggering Swing repaints/revalidations if text or color haven't changed.
     */
    private void applyStyle(String text, Color color) {
        if (!text.equals(getText())) {
            setText(text);
        }
        if (!color.equals(getForeground())) {
            setForeground(color);
        }
    }
}