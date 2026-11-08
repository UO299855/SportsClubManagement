package ips.clubmanagement.util;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class DateUtil {
    public final static DateTimeFormatter SPAIN_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    /**
     * Start and end count as being included in the interval
     */
    public static boolean isBetweenDates(LocalDate relevant, LocalDate start, LocalDate end) {
        return !relevant.isBefore(start) && !relevant.isAfter(end);
    }
}
