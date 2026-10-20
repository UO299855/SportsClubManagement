package ips.clubmanagement.ui.component;

import com.github.lgooddatepicker.components.DatePicker;
import com.github.lgooddatepicker.components.DatePickerSettings;
import com.github.lgooddatepicker.components.DatePickerSettings.DateArea;
import com.github.lgooddatepicker.optionalusertools.DateChangeListener;
import com.github.lgooddatepicker.zinternaltools.DateChangeEvent;

import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.awt.Color;

/**
 * A DatePicker whose colors follow the current Swing look and feel.
 * Colors are read from UIManager, so they update when the theme changes.
 */
public class ThemeAwareDatePicker extends DatePicker {

    private static final long serialVersionUID = 1L;

    public ThemeAwareDatePicker() {
        this(new DatePickerSettings());
    }

    public ThemeAwareDatePicker(DatePickerSettings settings) {
        super(settings);

        // The picker rewrites the text field color on every date change,
        // so we set it again right after each change.
        addDateChangeListener(new DateChangeListener() {
            @Override
            public void dateChanged(DateChangeEvent event) {
                SwingUtilities.invokeLater(ThemeAwareDatePicker.this::applyTextFieldColors);
            }
        });

        applyAllColors();
    }

    @Override
    public void updateUI() {
        // Swing calls this when the look and feel changes.
        // The superclass constructor also calls it before our settings exist,
        // so the apply methods check for null.
        super.updateUI();
        applyAllColors();
    }

    private void applyAllColors() {
        applyCalendarColors();
        applyTextFieldColors();
    }

    /**
     * Colors of the calendar popup: panel, navigation, Today and Clear labels,
     * weekday header, dates and selection.
     */
    private void applyCalendarColors() {
        DatePickerSettings settings = getSettings();
        if (settings == null) {
            return;
        }

        Color panelBackground = getThemeColor("Panel.background", Color.WHITE);
        Color textForeground = getThemeColor("TextField.foreground", Color.BLACK);
        Color disabledForeground = getThemeColor("Label.disabledForeground", Color.GRAY);
        Color selectionBackground = getThemeColor("Table.selectionBackground", Color.BLUE);
        Color borderColor = getThemeColor("Component.borderColor", Color.GRAY);
        Color unavailableBackground = blend(panelBackground, textForeground, 0.10f);

        // Overall panel, header and month/year navigation
        settings.setColor(DateArea.BackgroundOverallCalendarPanel, panelBackground);
        settings.setColor(DateArea.BackgroundMonthAndYearMenuLabels, panelBackground);
        settings.setColor(DateArea.TextMonthAndYearMenuLabels, textForeground);
        settings.setColor(DateArea.BackgroundMonthAndYearNavigationButtons, panelBackground);
        settings.setColor(DateArea.TextMonthAndYearNavigationButtons, textForeground);

        // Clear and Today labels
        settings.setColor(DateArea.BackgroundClearLabel, panelBackground);
        settings.setColor(DateArea.TextClearLabel, textForeground);
        settings.setColor(DateArea.BackgroundTodayLabel, panelBackground);
        settings.setColor(DateArea.TextTodayLabel, textForeground);

        // Hover over labels and buttons of the calendar
        settings.setColor(DateArea.BackgroundCalendarPanelLabelsOnHover, getThemeColor("Button.hoverBackground", selectionBackground));
        settings.setColor(DateArea.TextCalendarPanelLabelsOnHover, textForeground);

        // Weekday names and week numbers
        settings.setColor(DateArea.BackgroundTopLeftLabelAboveWeekNumbers, panelBackground);
        settings.setColor(DateArea.CalendarTextWeekdays, disabledForeground);
        settings.setColor(DateArea.CalendarTextWeekNumbers, disabledForeground);

        // Dates
        settings.setColor(DateArea.CalendarBackgroundNormalDates, panelBackground);
        settings.setColor(DateArea.CalendarTextNormalDates, textForeground);
        settings.setColor(DateArea.CalendarBackgroundVetoedDates, unavailableBackground);
        settings.setColor(DateArea.CalendarBackgroundSelectedDate, selectionBackground);
        settings.setColor(DateArea.CalendarBorderSelectedDate, borderColor);
        settings.setColor(DateArea.CalendarDefaultBackgroundHighlightedDates, selectionBackground);
        settings.setColor(DateArea.CalendarDefaultTextHighlightedDates, textForeground);
    }

    /**
     * Colors of the text field where the date is typed or shown.
     */
    private void applyTextFieldColors() {
        DatePickerSettings settings = getSettings();
        JTextField textField = getComponentDateTextField();
        if (settings == null || textField == null) {
            return;
        }

        Color textForeground = getThemeColor("TextField.foreground", Color.BLACK);
        Color textBackground = getThemeColor("TextField.background", Color.WHITE);
        Color disabledBackground = getThemeColor("TextField.disabledBackground", Color.LIGHT_GRAY);
        Color disabledForeground = getThemeColor("Label.disabledForeground", Color.GRAY);
        Color errorColor = getThemeColor("Component.error.borderColor", Color.RED);
        Color selectionBackground = getThemeColor("TextField.selectionBackground", Color.BLUE);
        Color selectionForeground = getThemeColor("TextField.selectionForeground", Color.WHITE);

        settings.setColor(DateArea.TextFieldBackgroundValidDate, textBackground);
        settings.setColor(DateArea.TextFieldBackgroundInvalidDate, textBackground);
        settings.setColor(DateArea.TextFieldBackgroundVetoedDate, textBackground);
        settings.setColor(DateArea.TextFieldBackgroundDisallowedEmptyDate, textBackground);
        settings.setColor(DateArea.TextFieldBackgroundDisabled, disabledBackground);

        settings.setColor(DateArea.DatePickerTextValidDate, textForeground);
        settings.setColor(DateArea.DatePickerTextInvalidDate, errorColor);
        settings.setColor(DateArea.DatePickerTextVetoedDate, disabledForeground);
        settings.setColor(DateArea.DatePickerTextDisabled, disabledForeground);

        textField.setForeground(textForeground);
        textField.setBackground(textBackground);
        textField.setCaretColor(textForeground);
        textField.setSelectionColor(selectionBackground);
        textField.setSelectedTextColor(selectionForeground);
    }

    /**
     * Mixes two colors. A ratio of 0 returns first, a ratio of 1 returns second.
     */
    private Color blend(Color first, Color second, float ratio) {
        float inverse = 1f - ratio;
        return new Color(
                Math.round(first.getRed() * inverse + second.getRed() * ratio),
                Math.round(first.getGreen() * inverse + second.getGreen() * ratio),
                Math.round(first.getBlue() * inverse + second.getBlue() * ratio));
    }

    /**
     * Returns a color from UIManager, or the fallback if the current look and feel
     * does not define that key.
     */
    private Color getThemeColor(String key, Color fallback) {
        Color color = UIManager.getColor(key);
        return color != null ? color : fallback;
    }
}