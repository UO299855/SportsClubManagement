package ips.clubmanagement.ui.contract;

import ips.clubmanagement.model.entity.Employee;

import javax.swing.*;
import java.awt.*;

public abstract class AbstractReturnScreen<T> extends JPanel implements ChildScreen<T> {

    private final ParentScreen parentScreen;
    private boolean initialized;

    @Override
    public void onShow(T selected) {}

    @Override
    public boolean isAvailable(T selected) {
        return true;
    }

    @Override
    public void onLeave(){}

    public AbstractReturnScreen(ParentScreen parent, boolean delayedInit) {
        this.parentScreen = parent;
        this.parentScreen.registerScreen(this);

        setLayout(new BorderLayout());
        add(getReturnToLoginPanel(), BorderLayout.NORTH);
        if(!delayedInit)
            initCenterPanel();
    }

    public AbstractReturnScreen(ParentScreen parent) {
        this(parent,false);
    }

    protected final void initCenterPanel() {
        if(!initialized) {
            add(getCenterPanel(), BorderLayout.CENTER);
            this.initialized = true;
        }
    }

    /**
     * @return Returns the main panel that sits below the 'back to previous screen' panel
     */
    abstract protected JPanel getCenterPanel();

    private JPanel getReturnToLoginPanel() {
        JPanel returnToLoginPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton returnButton = new JButton("Volver");
        returnButton.addActionListener((event) -> {
            onLeave();
            this.parentScreen.backToParent();
        });
        returnToLoginPanel.add(returnButton);
        returnToLoginPanel.add(new JLabel(this.getScreenTitle()));
        return returnToLoginPanel;
    }

}
