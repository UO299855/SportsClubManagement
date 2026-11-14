package ips.clubmanagement.ui.contract;

import ips.clubmanagement.ui.component.SectionSidebar;
import ips.clubmanagement.ui.component.CollapsibleSidebar;

import javax.swing.*;
import java.awt.*;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;

/**
 * Panel contenedor de pantallas. El sidebar es opcional: cualquier área que
 * active useSidebarNavigation() tiene un menú lateral plegable.
 */
public abstract class AbstractSectionPanel<T> extends JPanel implements GuestPanel<T>, HostPanel<T> {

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
    private SectionSidebar<T> sidebar;
    private CollapsibleSidebar collapsibleSidebar;

    public AbstractSectionPanel(AbstractAppWindow<T> parentWindow) {
        this.parentWindow = parentWindow;
        this.cardLayout = new CardLayout();
        this.menuElements = getMenuElements();

        setLayout(new BorderLayout());
        if (useSidebarNavigation()) {
            sidebar = new SectionSidebar<>(
                    menuElements,
                    getSidebarSectionTitle(),
                    this::getSidebarMenuLabel,
                    this::getSidebarChildren,
                    element -> {
                        element.getMenuItem().doClick();
                        // Incluso al pulsar la opción ya activa, cerramos el menú.
                        if (collapsibleSidebar != null) collapsibleSidebar.collapse();
                    },
                    this::returnToLogin
            );
            collapsibleSidebar = new CollapsibleSidebar(sidebar);
            add(collapsibleSidebar, BorderLayout.WEST);
        } else {
            add(getPanelNorth(), BorderLayout.NORTH);
            add(getReturnToLoginPanel(), BorderLayout.SOUTH);
        }
        add(getPanelCenter(), BorderLayout.CENTER);

        registerDefaultScreen();
        this.initialized = true;
        refreshSidebar();
    }

    /** Activar solo en las áreas que usan navegación lateral. */
    protected boolean useSidebarNavigation() { return false; }
    protected String getSidebarSectionTitle() { return getScreenName(); }
    protected String getSidebarMenuLabel(NavMenuElement<T> element) {
        return element.getMenuItem().getText();
    }
    protected String getSidebarUserName(T selected) {
        return selected == null ? "Sin sesión" : selected.toString();
    }
    protected String getSidebarUserDetail(T selected) { return ""; }

    /** Solo los AbstractIntermediateMenu del main muestran subopciones. */
    private List<NavMenuElement<T>> getSidebarChildren(NavMenuElement<T> element) {
        if (element instanceof AbstractIntermediateMenu<?> intermediate) {
            @SuppressWarnings("unchecked")
            AbstractIntermediateMenu<T> menu = (AbstractIntermediateMenu<T>) intermediate;
            return menu.getNestedElements();
        }
        return List.of();
    }

    private List<NavMenuElement<T>> flattenedElements(List<NavMenuElement<T>> elements) {
        List<NavMenuElement<T>> flattened = new ArrayList<>();
        for (NavMenuElement<T> element : elements) {
            if (element instanceof AbstractIntermediateMenu<?> intermediate) {
                @SuppressWarnings("unchecked")
                AbstractIntermediateMenu<T> menu = (AbstractIntermediateMenu<T>) intermediate;
                flattened.addAll(flattenedElements(menu.getNestedElements()));
            } else {
                flattened.add(element);
            }
        }
        return flattened;
    }

    private void refreshSidebar() {
        if (sidebar != null) {
            sidebar.refresh(selectedChoice, selectedMenuElement,
                    getSidebarUserName(selectedChoice),
                    getSidebarUserDetail(selectedChoice));
        }
    }

    private void registerDefaultScreen() {
        defaultScreen = new LandingScreen();
        selectedMenuElement = defaultScreen;
        selectedScreen = defaultScreen;
        registerScreen(defaultScreen);
    }

    @Override
    public void backToParent() {
        requestShow(defaultScreen, defaultScreen);
    }

    private void returnToLogin() {
        if (selectedScreen != null) selectedScreen.onLeave();
        if (sidebar != null) {
            // No conservar la pantalla ni los datos del usuario anterior.
            if (selectedMenuElement != null) selectedMenuElement.getMenuItem().setEnabled(true);
            selectedScreen = defaultScreen;
            selectedMenuElement = defaultScreen;
            cardLayout.show(getPanelCenter(), defaultScreen.getScreenTitle());
        }
        selectedChoice = null;
        if (sidebar != null) sidebar.resetGroups();
        if (collapsibleSidebar != null) collapsibleSidebar.collapse();
        refreshSidebar();
        parentWindow.backToParent();
    }

    private JPanel getReturnToLoginPanel() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton button = new JButton("Volver");
        button.addActionListener(event -> returnToLogin());
        panel.add(button);
        return panel;
    }

    protected abstract List<NavMenuElement<T>> getMenuElements();

    private JPanel getPanelNorth() {
        JPanel panel = new JPanel(new BorderLayout());
        JMenuBar menuBar = new JMenuBar();
        for (NavMenuElement<T> element : menuElements) {
            menuBar.add(element.getMenuItem());
        }
        panel.add(menuBar, BorderLayout.CENTER);
        return panel;
    }

    private JPanel getPanelCenter() {
        if (centerPanel == null) centerPanel = new JPanel(cardLayout);
        return centerPanel;
    }

    @Override
    public void notifySelection(T selected) {
        // Para el menú lateral, cada sesión empieza en la pantalla de bienvenida.
        // Evita mostrar las reservas/incidencias del usuario que inició sesión antes.
        if (sidebar != null && selectedScreen != defaultScreen) {
            selectedScreen.onLeave();
            selectedScreen = defaultScreen;
            selectedMenuElement = defaultScreen;
            cardLayout.show(getPanelCenter(), defaultScreen.getScreenTitle());
        }
        selectedChoice = selected;
        if (sidebar != null) sidebar.resetGroups();
        if (collapsibleSidebar != null) collapsibleSidebar.collapse();
        selectedScreen.onShow(selected);
        for (NavMenuElement<T> element : menuElements) {
            element.getMenuItem().setEnabled(element.isAvailable(selected));
        }
        if (sidebar != null) {
            // También comprobar los elementos internos de menús anidados.
            for (NavMenuElement<T> element : flattenedElements(menuElements)) {
                element.getMenuItem().setEnabled(element.isAvailable(selected));
            }
        }
        refreshSidebar();
    }

    @Override
    public JPanel getContentPanel() { return this; }

    @Override
    public JFrame getParentWindow() { return parentWindow; }

    @Override
    public void requestShow(TerminalScreen<T> screen, NavMenuElement<T> menuElement) {
        if (!initialized) return;
        if (sidebar != null && selectedChoice != null && screen != defaultScreen
                && !menuElement.isAvailable(selectedChoice)) return;
        selectedScreen.onLeave();
        selectedMenuElement.getMenuItem().setEnabled(true);

        selectedScreen = screen;
        selectedMenuElement = menuElement;
        selectedMenuElement.getMenuItem().setEnabled(false);

        registerScreen(selectedScreen);
        cardLayout.show(getPanelCenter(), screen.getScreenTitle());
        // Ocultar también cuando otra pantalla navega de forma programática.
        if (collapsibleSidebar != null) collapsibleSidebar.collapse();
        selectedScreen.onShow(selectedChoice);
        refreshSidebar();
    }

    private void registerScreen(TerminalScreen<T> screen) {
        String alias = screen.getScreenTitle();
        if (!registeredScreenAliases.add(alias)) return;
        getPanelCenter().add(screen.getCenterPanel(), alias);
    }

    @Override
    public <S extends TerminalScreen<T>> void navigateTo(S targetScreen, Consumer<S> preparer) {
        if (!initialized || selectedChoice == null) return;
        if (!(targetScreen instanceof NavMenuElement<?>)) {
            throw new IllegalArgumentException(
                    "The target screen must also be a NavMenuElement: " + targetScreen.getScreenTitle());
        }
        @SuppressWarnings("unchecked")
        NavMenuElement<T> menuElement = (NavMenuElement<T>) targetScreen;
        if (!menuElement.isAvailable(selectedChoice)) return;

        registerScreen(targetScreen);
        if (preparer != null) preparer.accept(targetScreen);
        requestShow(targetScreen, menuElement);
    }

    @Override
    public void show(String screenTitle) { show(screenTitle, null); }

    @Override
    public void show(String screenTitle, Consumer<TerminalScreen<T>> preparer) {
        TerminalScreen<T> screen = findScreen(screenTitle);
        if (screen == null) {
            throw new IllegalArgumentException("There is no screen titled \"" + screenTitle + "\"");
        }
        navigateTo(screen, preparer);
    }

    private TerminalScreen<T> findScreen(String screenTitle) {
        if (screenTitle == null) return null;
        if (screenTitle.equals(defaultScreen.getScreenTitle())) return defaultScreen;
        return findScreen(screenTitle, menuElements);
    }

    private TerminalScreen<T> findScreen(String screenTitle, List<NavMenuElement<T>> elements) {
        for (NavMenuElement<T> element : elements) {
            if (element instanceof TerminalScreen<?> candidate
                    && screenTitle.equals(candidate.getScreenTitle())) {
                @SuppressWarnings("unchecked")
                TerminalScreen<T> found = (TerminalScreen<T>) candidate;
                return found;
            }
            if (element instanceof AbstractIntermediateMenu<?> intermediate) {
                @SuppressWarnings("unchecked")
                AbstractIntermediateMenu<T> menu = (AbstractIntermediateMenu<T>) intermediate;
                TerminalScreen<T> found = findScreen(screenTitle, menu.getNestedElements());
                if (found != null) return found;
            }
        }
        return null;
    }

    private class LandingScreen extends AbstractTerminalScreen<T> {
        public LandingScreen() { super(AbstractSectionPanel.this); }

        @Override
        public String getScreenTitle() { return getScreenName(); }

        @Override
        public JPanel getCenterPanel() {
            JPanel panel = new JPanel(new GridBagLayout());
            JLabel title = new JLabel("Bienvenido a Club Management");
            title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));
            panel.add(title);
            return panel;
        }
    }
}
