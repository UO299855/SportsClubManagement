package ips.clubmanagement.ui.util;


import ips.clubmanagement.ui.contract.GuestPanel;
import ips.clubmanagement.ui.contract.HostPanel;
import ips.clubmanagement.ui.contract.TerminalScreen;

import java.awt.Component;
import javax.swing.JOptionPane;

public class DialogUtil {

    private static Component defaultParentComponent;

    private DialogUtil() {}

    public static void setDefaultParent(Component parent) {
        defaultParentComponent = parent;
    }

    // INFORMATION
    public static void showInfo(HostPanel<?> panel, TerminalScreen<?> screen, String message) {
        showInfo(panel.getParentWindow(), message, screen.getScreenTitle());
    }

    public static void showInfo(Component parent, String message, String title) {
        JOptionPane.showMessageDialog(parent != null ? parent : defaultParentComponent, message, title, JOptionPane.INFORMATION_MESSAGE);
    }

    public static void showInfo(String message, String title) {
        showInfo(defaultParentComponent, message, title);
    }

    public static void showInfo(String message) {
        showInfo(defaultParentComponent, message, "Information");
    }

    // WARNING
    public static void showWarning(HostPanel<?> panel, TerminalScreen<?> screen, String message) {
        showWarning(panel.getParentWindow(), message, screen.getScreenTitle());
    }

    public static void showWarning(Component parent, String message, String title) {
        JOptionPane.showMessageDialog(parent != null ? parent : defaultParentComponent, message, title, JOptionPane.WARNING_MESSAGE);
    }

    public static void showWarning(String message, String title) {
        showWarning(defaultParentComponent, message, title);
    }

    public static void showWarning(String message) {
        showWarning(defaultParentComponent, message, "Warning");
    }

    // ERROR
    public static void showError(HostPanel<?> panel, TerminalScreen<?> screen, String message) {
        showError(panel.getParentWindow(), message, screen.getScreenTitle());
    }

    public static void showError(Component parent, String message, String title) {
        JOptionPane.showMessageDialog(parent != null ? parent : defaultParentComponent, message, title, JOptionPane.ERROR_MESSAGE);
    }

    public static void showError(String message, String title) {
        showError(defaultParentComponent, message, title);
    }

    public static void showError(String message) {
        showError(defaultParentComponent, message, "Error");
    }

    public static String readString(HostPanel<?> panel, TerminalScreen<?> screen, String message) {
        return readString(panel.getParentWindow(), message, screen.getScreenTitle());
    }

    public static String readString(Component parent, String message, String title) {
        return JOptionPane.showInputDialog(
                parent != null ? parent : defaultParentComponent,
                message,
                title,
                JOptionPane.QUESTION_MESSAGE
        );
    }

    public static String readString(String message, String title) {
        return readString(defaultParentComponent, message, title);
    }

    public static String readString(String message) {
        return readString(defaultParentComponent, message, "Input");
    }
}