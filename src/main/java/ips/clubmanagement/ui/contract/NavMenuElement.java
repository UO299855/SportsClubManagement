package ips.clubmanagement.ui.contract;

import javax.swing.*;
import java.util.Optional;

/**
 * For navigation between screens of a same host panel
 */
public interface NavMenuElement<T> {
    JMenuItem getMenuItem();
    boolean isAvailable(T selected);
}
