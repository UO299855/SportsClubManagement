package ips.clubmanagement.ui;

import ips.clubmanagement.ui.contract.AbstractIntermediateScreen;
import ips.clubmanagement.ui.contract.AbstractReturnScreen;
import ips.clubmanagement.ui.contract.ChildScreen;
import ips.clubmanagement.ui.contract.ParentScreen;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class AdminPanel extends AbstractIntermediateScreen {

    final static String SCREEN_NAME = "Panel de administrador";
    private List<ChildScreen> menuScreens;

    public AdminPanel(ClubManagementWindow window) {
        super(window);
    }

    @Override
    protected List<ChildScreen> getMenuScreens() {
        if (this.menuScreens != null) return this.menuScreens;
        menuScreens = new ArrayList<>();
        menuScreens.add(new SeeEmployeeSchedule(this));
        menuScreens.add(new AddEmployeePanel((this)));
        return menuScreens;
    }

    @Override
    public String getScreenTitle() {
        return SCREEN_NAME;
    }
}
