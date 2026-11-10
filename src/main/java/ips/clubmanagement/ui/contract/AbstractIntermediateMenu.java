package ips.clubmanagement.ui.contract;

import javax.swing.*;
import java.util.ArrayList;
import java.util.List;

public abstract class AbstractIntermediateMenu<T> implements NavMenuElement<T>{

    private List<NavMenuElement<T>> menuElements = List.of();
    private JMenu menuItem;

    public AbstractIntermediateMenu(AbstractSectionPanel<T> panel) {
        this.menuElements = new ArrayList<>(getMenuElements(panel));
    }

    abstract protected List<NavMenuElement<T>> getMenuElements(AbstractSectionPanel<T> panel);
    abstract protected String getScreenTitle();

    /**
     * Lets the host panel look for screens nested inside this menu
     */
    List<NavMenuElement<T>> getNestedElements() {
        return menuElements;
    }

    @Override
    public JMenuItem getMenuItem() {
        if(this.menuItem != null) return this.menuItem;
        this.menuItem = new JMenu(getScreenTitle() + "...");
        menuElements.forEach(e -> menuItem.add(e.getMenuItem()));
        return this.menuItem;
    }

    @Override
    public boolean isAvailable(T selected) {
        return menuElements.stream().anyMatch(e -> e.isAvailable(selected));
    }
}