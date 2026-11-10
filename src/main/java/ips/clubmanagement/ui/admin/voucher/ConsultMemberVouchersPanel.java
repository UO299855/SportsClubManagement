package ips.clubmanagement.ui.admin.voucher;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.Comparator;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;

import ips.clubmanagement.db.tdg.member.MemberGateway.MemberDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.service.voucher.VoucherService;
import ips.clubmanagement.ui.admin.AdminPanel;
import ips.clubmanagement.ui.component.VoucherBalanceTable;
import ips.clubmanagement.ui.contract.AbstractTerminalScreen;
import ips.clubmanagement.ui.util.ComboUtil;

public class ConsultMemberVouchersPanel
        extends AbstractTerminalScreen<Employee> {

    private static final String TITLE = "Consultar bonos de socios";

    private final VoucherService vouchers =
            Factories.service.createVoucherService();

    private JPanel centerPanel;
    private JComboBox<MemberDto> memberCombo;
    private VoucherBalanceTable voucherTable;

    public ConsultMemberVouchersPanel(AdminPanel parent) {
        super(parent);
    }

    @Override
    public String getScreenTitle() {
        return TITLE;
    }

    @Override
    public JPanel getCenterPanel() {

        if (centerPanel != null) {
            return centerPanel;
        }

        centerPanel = new JPanel(new BorderLayout(10, 10));

        centerPanel.setBorder(
                BorderFactory.createEmptyBorder(15, 15, 15, 15)
        );

        JPanel top = new JPanel(
                new FlowLayout(FlowLayout.LEFT, 10, 6)
        );

        top.add(new JLabel("Socio:"));

        memberCombo = new JComboBox<>();

        memberCombo.setPrototypeDisplayValue(
                new MemberDto(
                        0,
                        "Socio de prueba con nombre largo (#999)",
                        null,
                        false
                )
        );

        ComboUtil.setComboBoxDisplay(
                memberCombo,
                m -> m.name() + " (#" + m.id() + ")"
        );

        memberCombo.addActionListener(
                e -> showSelectedMember()
        );

        top.add(memberCombo);

        JButton refresh = new JButton("Actualizar bonos");

        refresh.addActionListener(
                e -> showSelectedMember()
        );

        top.add(refresh);

        centerPanel.add(top, BorderLayout.NORTH);

        voucherTable = new VoucherBalanceTable();

        centerPanel.add(voucherTable, BorderLayout.CENTER);

        return centerPanel;
    }

    @Override
    public void onShow(Employee selected) {

        getCenterPanel();
        loadMembers();
    }

    private void loadMembers() {

        MemberDto previous =
                (MemberDto) memberCombo.getSelectedItem();

        Integer previousId =
                previous == null ? null : previous.id();

        try {

            var members = vouchers.findAllMembers().stream()
                    .sorted(
                            Comparator.comparing(MemberDto::name)
                                    .thenComparing(MemberDto::id)
                    )
                    .toList();

            memberCombo.removeAllItems();

            for (MemberDto member : members) {
                memberCombo.addItem(member);
            }

            if (previousId != null) {

                for (int i = 0; i < memberCombo.getItemCount(); i++) {

                    if (previousId.equals(
                            memberCombo.getItemAt(i).id())) {

                        memberCombo.setSelectedIndex(i);
                        break;
                    }
                }
            }

            showSelectedMember();

        } catch (RuntimeException e) {

            voucherTable.clear();
            showError(e);
        }
    }

    private void showSelectedMember() {

        if (voucherTable == null) {
            return;
        }

        MemberDto selected =
                (MemberDto) memberCombo.getSelectedItem();

        if (selected == null) {
            voucherTable.clear();
            return;
        }

        try {

            voucherTable.setVouchers(
                    vouchers.findMemberVoucherBalances(selected.id())
            );

        } catch (RuntimeException e) {

            voucherTable.clear();
            showError(e);
        }
    }

    private void showError(RuntimeException e) {

        JOptionPane.showMessageDialog(
                hostPanel.getParentWindow(),
                "No se han podido consultar los bonos.\n"
                        + e.getMessage(),
                TITLE,
                JOptionPane.ERROR_MESSAGE
        );
    }
}
