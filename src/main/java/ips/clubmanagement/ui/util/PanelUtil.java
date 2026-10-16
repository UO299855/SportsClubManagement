package ips.clubmanagement.ui.util;

import javax.swing.*;
import java.awt.*;

public class PanelUtil {

    public static JPanel panelBoxX() {
        JPanel panel = new JPanel();
        setBoxX(panel);
        return panel;
    }

    public static JPanel panelBoxY() {
        JPanel panel = new JPanel();
        setBoxY(panel);
        return panel;
    }

    public static void setBoxX(JPanel panel) {
        panel.setLayout(new BoxLayout(panel, BoxLayout.X_AXIS));
    }

    public static void setBoxY(JPanel panel) {
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
    }

    public static JScrollPane scrollFromSpeed(JPanel content, int verticalSpeed) {
        JScrollPane pane = new JScrollPane(content);
        pane.getVerticalScrollBar().setUnitIncrement(verticalSpeed);
        return pane;
    }
}
