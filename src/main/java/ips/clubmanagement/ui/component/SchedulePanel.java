package ips.clubmanagement.ui.component;

import ips.clubmanagement.model.entity.Schedule;
import ips.clubmanagement.model.type.TimeInterval;
import ips.clubmanagement.ui.util.ColorUtil;
import lombok.Builder;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class SchedulePanel extends JPanel {

    @Builder
    private record DrawingConfig(
            int totalHours,
            int availableHeight,
            int marginTop,
            double heightPerHour,
            int lineWidth,
            int leftPadding
    ) {}

    private final int openingTime;
    private final int closingTime;

    private List<TimeInterval> intervalList;

    public SchedulePanel() {
        this.openingTime = Schedule.OPENING_TIME.getHour();
        this.closingTime = Schedule.CLOSING_TIME.getHour();


        this.intervalList = new ArrayList<>();
    }


    public void updateSchedules(List<TimeInterval> intervals) {
        this.intervalList = new ArrayList<>(intervals);

        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g;
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int totalHours = closingTime - openingTime;
        if (totalHours <= 0) return;

        int marginTop = 20;
        int leftPadding = 50;
        int rightPadding = 20;
        int availableHeight = getHeight() - (2 * marginTop);

        var drawingConfig = DrawingConfig
                .builder()
                .totalHours(totalHours)
                .availableHeight(availableHeight)
                .marginTop(marginTop)
                .heightPerHour((double) availableHeight / totalHours)
                .lineWidth(getWidth() - leftPadding - rightPadding)
                .leftPadding(50)
                .build();

        // Draw shady background if there is a valid shift
        // Draw shady background with gradient
        for(TimeInterval interval : this.intervalList) {
            drawInterval(interval, g2d, drawingConfig);
        }

        // Dividers and time labels
        drawDividersTimeLabels(g2d, drawingConfig);
    }

    private void drawDividersTimeLabels(Graphics2D g2d, DrawingConfig config) {
        g2d.setColor(ColorUtil.getFromLaf("Label.disabledForeground", Color.DARK_GRAY));
        g2d.setFont(new Font("Sans Seriff", Font.PLAIN, 14));
        g2d.setStroke(new BasicStroke(1));
        for (int i = 0; i <= config.totalHours; i++) {
            int currentTime = openingTime + i;
            int yPos = (int) (config.marginTop + (i * config.heightPerHour));

            // Time number
            String timeStr = String.format("%s%d", currentTime<10 ? "0":"" ,currentTime);
            g2d.drawString(timeStr, 15, yPos + 5);

            // Horizontal line
            g2d.drawLine(
                    config.leftPadding,
                    yPos,
                config.leftPadding + config.lineWidth,
                    yPos);
        }
    }

    private void drawInterval(TimeInterval interval, Graphics2D g2d, DrawingConfig config) {
        int intervalStart = interval.startTime().getHour();
        int intervalEnd = interval.endTime().getHour();
        if (intervalStart < openingTime || intervalEnd > closingTime || intervalStart >= intervalEnd) return;

        double yStart = config.marginTop + (intervalStart - openingTime) * config.heightPerHour;
        double shadowHeight = (intervalEnd - intervalStart) * config.heightPerHour;

        int xFill = config.leftPadding + 30;
        int filledWidth = config.lineWidth - 60;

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
}