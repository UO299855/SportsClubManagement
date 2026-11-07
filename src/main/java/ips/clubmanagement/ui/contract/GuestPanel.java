package ips.clubmanagement.ui.contract;

import javax.swing.*;

/**
 * The app window includes guest panels
 * @param <T> Type of info that the panel references: Employee, Member...
 */
public interface GuestPanel<T> {
    void notifySelection(T selected);
    JPanel getContentPanel();
    String getScreenName();
}
