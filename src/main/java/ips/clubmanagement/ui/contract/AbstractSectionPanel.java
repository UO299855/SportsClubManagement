package ips.clubmanagement.ui.contract;

import ips.clubmanagement.ui.util.LabelUtil;

import javax.swing.*;
import java.awt.*;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public abstract class AbstractSectionPanel<T> extends JPanel implements GuestPanel<T>, HostPanel<T>{

    private final AbstractAppWindow<T> parentWindow;
    private TerminalScreen<T> selectedScreen;
    private NavMenuElement<T> selectedMenuElement;
    private boolean initialized = false;
    private T selectedChoice;
    private final Set<String> registeredScreenAliases = new HashSet<>();
    private final List<NavMenuElement<T>> menuElements;

    private final CardLayout cardLayout;
    private JPanel centerPanel;

    public AbstractSectionPanel(AbstractAppWindow<T> parentWindow) {
        this.parentWindow = parentWindow;

        this.cardLayout = new CardLayout();
        menuElements = getMenuElements();


        setLayout(new BorderLayout());
        add(getPanelNorth(), BorderLayout.NORTH);
        add(getPanelCenter(), BorderLayout.CENTER);
        add(getReturnToLoginPanel(), BorderLayout.SOUTH);

        registerDefaultScreen();

        this.initialized = true;
    }

    private void registerDefaultScreen() {
        // TODO
    }

    @Override
    public void backToParent() {
        // TODO
    }

    private JPanel getReturnToLoginPanel() {
        JPanel returnToLoginPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton returnButton = new JButton("Volver");
        returnButton.addActionListener((event) -> {
            selectedScreen.onLeave();
            parentWindow.backToParent();
        });
        returnToLoginPanel.add(returnButton);
        return returnToLoginPanel;
    }

    abstract protected List<NavMenuElement<T>> getMenuElements();

    private JPanel getPanelNorth() {
        JPanel panel = new JPanel();
        JMenuBar menuBar = new JMenuBar();

        for (NavMenuElement<T> menuElement : menuElements) {
            menuBar.add(menuElement.getMenuItem());
        }

        return panel;
    }

    private JPanel getPanelCenter() {
        if(this.centerPanel != null) return this.centerPanel;
        centerPanel = new JPanel(this.cardLayout);
        centerPanel.add(new JLabel(), "DUMMY");
        return this.centerPanel;
    }

    @Override
    public void notifySelection(T selected) {
        this.selectedChoice = selected;
        this.selectedScreen.onShow(selected);

        for(var menuElement : menuElements) {
            menuElement.getMenuItem().setEnabled(menuElement.isAvailable(selected));
        }
    }

    @Override
    public JPanel getContentPanel() {
        return this;
    }

    @Override
    public JFrame getParentWindow() {
        return this.parentWindow;
    }

    @Override
    public void requestShow(TerminalScreen<T> screen, NavMenuElement<T> menuElement) {
        if(!initialized) return;
        this.selectedScreen.onLeave();
        this.selectedMenuElement.getMenuItem().setEnabled(true);

        this.selectedScreen = screen;
        this.selectedMenuElement = menuElement;
        this.selectedMenuElement.getMenuItem().setEnabled(false);

        registerScreen(selectedScreen);
        this.selectedScreen.onShow(this.selectedChoice);

        this.cardLayout.show(getPanelCenter(), screen.getScreenTitle());
    }

    private void registerScreen(TerminalScreen<T> screen) {
        var alias = screen.getScreenTitle();
        if(this.registeredScreenAliases.contains(alias)) return;
        this.registeredScreenAliases.add(alias);
        this.getPanelCenter().add(screen.getCenterPanel(), alias);
    }

    private class LandingScreen extends AbstractTerminalScreen<T> {

        public LandingScreen() {
            super(AbstractSectionPanel.this);
        }

        @Override
        public String getScreenTitle() {
            return getScreenName();
        }

        @Override
        public JPanel getCenterPanel() {
            JPanel panel = new JPanel();
            panel.add(
                    LabelUtil.createStyledLabel(getScreenName(), 16, true)
            );
            return panel;
        }
    }
}
