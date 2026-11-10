package ips.clubmanagement.ui.admin.dashboard.periodicity;

import java.time.DayOfWeek;
import java.time.Month;
import java.time.format.TextStyle;
import java.util.Locale;

final class DisplayNames {

    private static final Locale SPANISH = Locale.forLanguageTag("es-ES");

    private DisplayNames() {}

    static String of(Month month) {
        return capitalize(month.getDisplayName(TextStyle.FULL, SPANISH));
    }

    static String of(DayOfWeek day) {
        return capitalize(day.getDisplayName(TextStyle.FULL, SPANISH));
    }

    private static String capitalize(String text) {
        return text.substring(0, 1).toUpperCase(SPANISH) + text.substring(1);
    }

}