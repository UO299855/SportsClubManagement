package ips.clubmanagement.ui.contract;

import javax.swing.*;

public abstract class AbstractTerminalScreen<T> implements TerminalScreen<T>, NavMenuElement<T> {

    protected final HostPanel<T> hostPanel;
    private JMenuItem menuItem;

    public AbstractTerminalScreen(HostPanel<T> hostPanel) {
        this.hostPanel = hostPanel;
    }

    @Override
    public JMenuItem getMenuItem() {
        if(this.menuItem != null) return this.menuItem;
        menuItem = new JMenuItem(getScreenTitle());
        menuItem.addActionListener(e -> this.hostPanel.requestShow(this, this));
        return this.menuItem;
    }

    @Override
    public void onShow(T selected) {}

    @Override
    public boolean isAvailable(T selected) {
        return true;
    }

    @Override
    public void onLeave(){}

}
