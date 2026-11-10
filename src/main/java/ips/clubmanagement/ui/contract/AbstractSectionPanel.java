package ips.clubmanagement.ui.contract;

import ips.clubmanagement.ui.util.LabelUtil;

import javax.swing.*;
import java.awt.*;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;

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
    private LandingScreen defaultScreen;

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
        defaultScreen = new LandingScreen();
        this.selectedMenuElement = defaultScreen;
        this.selectedScreen = defaultScreen;

        registerScreen(defaultScreen);
    }

    @Override
    public void backToParent() {
        requestShow(defaultScreen, defaultScreen);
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
        JPanel panel = new JPanel(new BorderLayout());
        JMenuBar menuBar = new JMenuBar();

        for (NavMenuElement<T> menuElement : menuElements) {
            menuBar.add(menuElement.getMenuItem());
        }

        panel.add(menuBar, BorderLayout.CENTER);
        return panel;
    }

    private JPanel getPanelCenter() {
        if(this.centerPanel != null) return this.centerPanel;
        centerPanel = new JPanel(this.cardLayout);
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
        this.cardLayout.show(getPanelCenter(), screen.getScreenTitle());
        this.selectedScreen.onShow(this.selectedChoice);
    }

    private void registerScreen(TerminalScreen<T> screen) {
        var alias = screen.getScreenTitle();
        if(this.registeredScreenAliases.contains(alias)) return;
        this.registeredScreenAliases.add(alias);
        this.getPanelCenter().add(screen.getCenterPanel(), alias);
    }

    // ---------- Programmatic navigation ----------

    /**
     * Navigates to the given screen, running the preparer on it before it is shown.
     * Nothing happens if there is no logged in choice yet or if the screen is not
     * available for the current choice (same rule as the menu).
     * The target must also be a {@link NavMenuElement} (as {@link AbstractTerminalScreen} is).
     */
    @Override
    public <S extends TerminalScreen<T>> void navigateTo(S targetScreen, Consumer<S> preparer) {
        if(!initialized || selectedChoice == null) return;
        if(!(targetScreen instanceof NavMenuElement<?>)) {
            throw new IllegalArgumentException(
                    "The target screen must also be a NavMenuElement: " + targetScreen.getScreenTitle());
        }

        @SuppressWarnings("unchecked")
        NavMenuElement<T> menuElement = (NavMenuElement<T>) targetScreen;
        if(!menuElement.isAvailable(selectedChoice)) return;

        // Screens are lazy: their UI is only built when getCenterPanel() is called (on registration).
        // Register first so the preparer can safely use the screen's components.
        registerScreen(targetScreen);
        if(preparer != null) preparer.accept(targetScreen);

        // onShow(selectedChoice) runs after the preparer, inside requestShow
        requestShow(targetScreen, menuElement);
    }

    @Override
    public void show(String screenTitle) {
        show(screenTitle, null);
    }

    @Override
    public void show(String screenTitle, Consumer<TerminalScreen<T>> preparer) {
        TerminalScreen<T> screen = findScreen(screenTitle);
        if(screen == null) {
            throw new IllegalArgumentException("There is no screen titled \"" + screenTitle + "\"");
        }
        navigateTo(screen, preparer);
    }

    private TerminalScreen<T> findScreen(String screenTitle) {
        if(screenTitle == null) return null;
        if(screenTitle.equals(defaultScreen.getScreenTitle())) return defaultScreen;
        return findScreen(screenTitle, menuElements);
    }

    /**
     * Depth-first search through the menu tree (intermediate menus can nest screens)
     */
    private TerminalScreen<T> findScreen(String screenTitle, List<NavMenuElement<T>> elements) {
        for(NavMenuElement<T> element : elements) {
            if(element instanceof TerminalScreen<?> candidate && screenTitle.equals(candidate.getScreenTitle())) {
                @SuppressWarnings("unchecked")
                TerminalScreen<T> found = (TerminalScreen<T>) candidate;
                return found;
            }
            if(element instanceof AbstractIntermediateMenu<T> menu) {
                TerminalScreen<T> found = findScreen(screenTitle, menu.getNestedElements());
                if(found != null) return found;
            }
        }
        return null;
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
                    new JLabel("LANDING PAGE") //TODO
            );
            return panel;
        }
    }
}