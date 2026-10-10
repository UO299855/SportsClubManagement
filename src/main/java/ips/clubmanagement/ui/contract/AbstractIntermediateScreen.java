package ips.clubmanagement.ui.contract;

import ips.clubmanagement.ui.ClubManagementWindow;

import javax.swing.*;
import java.awt.*;
import java.util.List;

public abstract class AbstractIntermediateScreen extends AbstractReturnScreen implements ParentScreen {

    private final ClubManagementWindow managementWindow;
    private JPanel centerPanel;


    public AbstractIntermediateScreen(ClubManagementWindow window) {
        super(window);
        this.managementWindow = window;
        fillCenterPanel();
    }

    protected abstract  List<ChildScreen> getMenuScreens();
    private void fillCenterPanel() {
        List<ChildScreen> menuScreens = getMenuScreens();
        for(ChildScreen screen : menuScreens) {
            centerPanel.add(screenAccessButton(screen));
        }
    }

    @Override
    protected JPanel getCenterPanel() {
        if(this.centerPanel == null) {
            this.centerPanel = new JPanel(new FlowLayout());
        }
        return this.centerPanel;
    }

    private JButton screenAccessButton(ChildScreen menuScreen) {
        JButton button = new JButton(menuScreen.getScreenTitle());
        button.addActionListener((event) -> {
            this.managementWindow.switchScreen(menuScreen.getScreenTitle());
        });
        return button;
    }

    @Override
    public void backToParent() {
        this.managementWindow.switchScreen(getScreenTitle());
    }

    @Override
    public void registerScreen(AbstractReturnScreen screen) {
        this.managementWindow.registerScreen(screen);
    }
}
