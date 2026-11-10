package ips.clubmanagement.ui.admin.map;

import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.ui.contract.AbstractTerminalScreen;
import ips.clubmanagement.ui.contract.HostPanel;
import ips.clubmanagement.ui.member.map.MapScreen;

import javax.swing.*;

/**
 * Lets employees use the member map screen. The map does not really depend on a member,
 * so we just delegate to it using its member-less entry point.
 */
public class EmployeeMapScreenAdapter extends AbstractTerminalScreen<Employee> {

    private final MapScreen mapScreen;

    public EmployeeMapScreenAdapter(HostPanel<Employee> parent) {
        super(parent);
        // MapScreen is typed for Member and never uses its host panel (navigation goes through
        // this adapter, which is the one registered in the employee menu), so null is fine
        this.mapScreen = new MapScreen(null);
    }

    @Override
    public JPanel getCenterPanel() {
        return mapScreen.getCenterPanel();
    }

    @Override
    public String getScreenTitle() {
        return mapScreen.getScreenTitle();
    }

    @Override
    public void onShow(Employee employee) {
        mapScreen.showWithoutMember();
    }

    @Override
    public void onLeave() {
        mapScreen.onLeave();
    }
}