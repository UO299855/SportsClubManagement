package ips.clubmanagement.ui.util;

import javax.swing.*;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;
import java.util.function.Consumer;

public class TabbedPaneUtil {

    public static void onTabChange(JTabbedPane tabbedPane, Consumer<String> tabTitleFunction) {
        tabbedPane.addChangeListener(new ChangeListener() {
            @Override
            public void stateChanged(ChangeEvent e) {
                String tabTitle = tabbedPane.getTitleAt(
                        tabbedPane.getSelectedIndex()
                );
                tabTitleFunction.accept(tabTitle);
            }
        });
    }
}
