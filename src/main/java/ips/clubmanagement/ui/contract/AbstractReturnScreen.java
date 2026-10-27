package ips.clubmanagement.ui.contract;

import ips.clubmanagement.model.entity.Employee;

import javax.swing.*;
import java.awt.*;

public abstract class AbstractReturnScreen extends JPanel implements ChildScreen {

    private final ParentScreen parentScreen;
    private boolean initialized;

    /**
     * Left blank so subclasses are not forced to create many blank methods,
     * Can still be overridden if needed.
     * @param employee the employee that is accessing the screen
     */
    @Override
    public void onShow(Employee employee) {}

    @Override
    public boolean isAvailable(Employee selected) {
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
