package ips.clubmanagement.ui.contract;

import ips.clubmanagement.ui.ClubManagementWindow;
import ips.clubmanagement.ui.util.PanelUtil;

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

    public AbstractIntermediateScreen(AbstractIntermediateScreen parent) {
        super(parent);
        this.managementWindow = parent.managementWindow;
        fillCenterPanel();
    }

    protected abstract  List<ChildScreen> getMenuScreens();

    private void fillCenterPanel() {
        this.centerPanel.add(createMenuButtonsPanel(), new GridBagConstraints());
    }

    protected JPanel createMenuButtonsPanel() {
        List<ChildScreen> menuScreens = getMenuScreens();
        JPanel buttonsPanel = new JPanel(new GridLayout(0, 1, 0, 10));
        for (ChildScreen screen : menuScreens) {
            buttonsPanel.add(screenAccessButton(screen));
        }
        return buttonsPanel;
    }

    @Override
    protected JPanel getCenterPanel() {
        if(this.centerPanel == null) {
            this.centerPanel = new JPanel(new GridBagLayout());
        }
        return this.centerPanel;
    }

    private JButton screenAccessButton(ChildScreen menuScreen) {
        JButton button = new JButton(menuScreen.getScreenTitle());
        button.setMargin(new Insets(10, 20, 10, 20));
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
