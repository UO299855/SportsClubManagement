package ips.clubmanagement.ui.contract;

import javax.swing.*;

/**
 * A host panel houses specific screens
 * @param <T> The type of relevant information: Employee, Member...
 */
public interface HostPanel<T> {
    JFrame getParentWindow();
    void requestShow(TerminalScreen<T> screen, NavMenuElement<T> menuElement);
    void backToParent();
}
