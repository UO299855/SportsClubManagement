package ips.clubmanagement.ui.contract;

import javax.swing.*;

public interface TerminalScreen<T> {
    /**
     * @return Descriptive title that states what the screen does
     */
    String getScreenTitle();

    void onShow(T loggedIn);

    void onLeave();

    JPanel getCenterPanel();
}