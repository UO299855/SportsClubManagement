package ips.clubmanagement.ui.contract;

import ips.clubmanagement.ui.AbstractAppWindow;
import ips.clubmanagement.ui.ClubManagementWindow;

import javax.swing.*;
import java.awt.*;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public abstract class AbstractIntermediateScreen<T> extends AbstractReturnScreen<T> implements ParentScreen<T> {

    private final AbstractAppWindow<T> managementWindow;
    private JPanel centerPanel;
    private final Map<ChildScreen<T>, JButton> screenJButtonMap = new HashMap<>();

    public AbstractIntermediateScreen(AbstractAppWindow<T> window) {
        super(window);
        this.managementWindow = window;
        fillCenterPanel();
    }

    public AbstractIntermediateScreen(AbstractIntermediateScreen<T> parent) {
        super(parent);
        this.managementWindow = parent.managementWindow;
        fillCenterPanel();
    }

    protected abstract  List<ChildScreen<T>> getMenuScreens();

    private void fillCenterPanel() {
        this.centerPanel.add(createMenuButtonsPanel(), new GridBagConstraints());
    }

    protected JPanel createMenuButtonsPanel() {
        List<ChildScreen<T>> menuScreens = getMenuScreens();
        JPanel buttonsPanel = new JPanel(new GridLayout(0, 1, 0, 10));
        for (ChildScreen<T> screen : menuScreens) {
            var button = screenAccessButton(screen);
            this.screenJButtonMap.put(screen, button);
            buttonsPanel.add(button);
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

    private JButton screenAccessButton(ChildScreen<T> menuScreen) {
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
    public void registerScreen(AbstractReturnScreen<T> screen) {
        this.managementWindow.registerScreen(screen);
    }

    @Override
    public void onShow(T selected) {
        for(var entry : this.screenJButtonMap.entrySet()) {
            entry.getValue().setEnabled(entry.getKey().isAvailable(selected));
        }
    }

    protected final void setMenuButtonTitle(
            ChildScreen<T> screen,
            String title) {

        JButton button = screenJButtonMap.get(screen);

        if (button != null) {
            button.setText(title);
        }
    }
}
