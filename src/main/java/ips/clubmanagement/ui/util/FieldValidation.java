package ips.clubmanagement.ui.util;

public class FieldValidation {
    public static boolean isDouble(String num) {
        if (num == null) {
            return false;
        }
        try {
            Double.parseDouble(num);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }
}
