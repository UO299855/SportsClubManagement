package ips.clubmanagement.ui.util;

import javax.swing.*;

public class PanelUtil {

    public static JPanel panelBoxX() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.X_AXIS));
        return panel;
    }

    public static JPanel panelBoxY() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        return panel;
    }

    public static JScrollPane scrollFromSpeed(JPanel content, int verticalSpeed) {
        JScrollPane pane = new JScrollPane(content);
        pane.getVerticalScrollBar().setUnitIncrement(verticalSpeed);
        return pane;
    }
}
