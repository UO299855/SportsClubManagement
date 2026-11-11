package ips.clubmanagement.ui.admin.map;

import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Member;
import ips.clubmanagement.ui.contract.*;
import ips.clubmanagement.ui.member.map.MapScreen;

import javax.swing.*;
import java.util.List;
import java.util.function.Consumer;

/**
 * Lets employees use the member map screen. The map does not really depend on a member,
 * so we just delegate to it using its member-less entry point.
 */
public class EmployeeMapScreenAdapter extends AbstractTerminalScreen<Employee> {

    private final MapScreen mapScreen;
    private final Member dummyMember = new Member();

    public EmployeeMapScreenAdapter(HostPanel<Employee> parent) {
        super(parent);
        // MapScreen is typed for Member and never uses its host panel (navigation goes through
        // this adapter, which is the one registered in the employee menu), so null is fine
        this.mapScreen = new MapScreen(new DummyPanel());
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
        mapScreen.onShow(dummyMember);
    }

    @Override
    public void onLeave() {
        mapScreen.onLeave();
    }

    private class DummyPanel implements HostPanel<Member> {


        @Override
        public JFrame getParentWindow() {
            return hostPanel.getParentWindow();
        }

        @Override
        public void requestShow(TerminalScreen<Member> screen, NavMenuElement<Member> menuElement) {
        }

        @Override
        public void backToParent() {
            hostPanel.backToParent();
        }

        @Override
        public <S extends TerminalScreen<Member>> void navigateTo(S targetScreen, Consumer<S> preparer) {
        }

        @Override
        public void show(String screenTitle) {
        }

        @Override
        public void show(String screenTitle, Consumer<TerminalScreen<Member>> preparer) {
        }
    }
}