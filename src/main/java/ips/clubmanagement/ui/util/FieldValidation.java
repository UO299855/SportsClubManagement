package ips.clubmanagement.ui.util;

import javax.swing.*;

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

    public static String getFieldText(JFormattedTextField field) {
        return field.getText().trim();
    }
}
