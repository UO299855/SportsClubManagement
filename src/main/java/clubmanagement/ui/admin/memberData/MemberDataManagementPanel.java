package clubmanagement.ui.admin.memberData;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.Comparator;

import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;

import clubmanagement.factory.Factories;
import clubmanagement.model.entity.Employee;
import clubmanagement.model.entity.Member;
import clubmanagement.model.entity.Role;
import clubmanagement.ui.contract.AbstractSectionPanel;
import clubmanagement.ui.contract.AbstractTerminalScreen;
import clubmanagement.ui.member.data.MemberDataPanel;
import clubmanagement.ui.util.ComboUtil;

public class MemberDataManagementPanel extends AbstractTerminalScreen<Employee> {

    private JPanel centerPanel;
    private JComboBox<Member> members;
    private final MemberDataPanel memberData = new MemberDataPanel();

    public MemberDataManagementPanel(AbstractSectionPanel<Employee> parent) {
        super(parent);
    }

    @Override
    public boolean isAvailable(Employee employee) {
        return employee != null && employee.getRole() == Role.DATA_MANAGER;
    }

    @Override
    public String getScreenTitle() {
        return "Datos de socios";
    }

    @Override
    public JPanel getCenterPanel() {
        if (centerPanel != null) return centerPanel;

        centerPanel = new JPanel(new BorderLayout(10, 15));
        centerPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        JPanel selection = new JPanel(new FlowLayout(FlowLayout.LEFT));
        selection.setBorder(BorderFactory.createTitledBorder("Socio"));
        members = new JComboBox<>();
        ComboUtil.setComboBoxDisplay(members, member -> member.getName() + " (" + member.getNif() + ")");
        members.addActionListener(event -> showSelectedMember());
        selection.add(members);
        centerPanel.add(selection, BorderLayout.NORTH);
        centerPanel.add(memberData.getCenterPanel(), BorderLayout.CENTER);
        return centerPanel;
    }

    @Override
    public void onShow(Employee employee) {
        getCenterPanel();
        members.removeAllItems();
        try {
            Factories.service.createMemberService().findAll().stream()
                    .sorted(Comparator.comparing(Member::getName))
                    .forEach(members::addItem);
        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(centerPanel, e.getMessage(),
                    "Error al consultar socios", JOptionPane.ERROR_MESSAGE);
        }
        showSelectedMember();
    }

    private void showSelectedMember() {
        memberData.onShow((Member) members.getSelectedItem());
    }
}
