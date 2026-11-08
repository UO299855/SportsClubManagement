package ips.clubmanagement.ui.util;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

public class LabelUtil {
    public static void registerOnClick(JLabel label, Runnable action) {
        label.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                action.run();
            }
        });
        label.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    public static JLabel createStyledLabel(JLabel label, int fontSize, boolean bold) {
        label.setFont(new Font("SansSerif", bold ? Font.BOLD : Font.PLAIN, fontSize));
        return label;
    }

    public static JLabel centerLabel(JLabel label) {
        label.setHorizontalAlignment(SwingConstants.CENTER);
        label.setVerticalAlignment(SwingConstants.CENTER);
        label.setAlignmentX(Component.CENTER_ALIGNMENT);
        return label;
    }

    public static JLabel createStyled(String text, int fontSize, boolean bold) {
        return centerLabel(
                createStyledLabel(new JLabel(text), fontSize, bold)
        );
    }

    public static JLabel createStyled(String text, int fontSize) {
        return createStyled(text, fontSize, false);
    }
}
