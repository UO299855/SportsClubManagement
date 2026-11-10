package ips.clubmanagement.ui.member.voucher;

import java.awt.BorderLayout;
import java.awt.FlowLayout;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Member;
import ips.clubmanagement.model.service.voucher.VoucherService;
import ips.clubmanagement.ui.component.VoucherBalanceTable;
import ips.clubmanagement.ui.contract.AbstractTerminalScreen;
import ips.clubmanagement.ui.member.MemberPanel;

public class MyVouchersPanel extends AbstractTerminalScreen<Member> {

    private static final String TITLE = "Mis bonos";

    private final VoucherService vouchers =
            Factories.service.createVoucherService();

    private Member member;
    private JPanel centerPanel;
    private VoucherBalanceTable voucherTable;
    private JLabel memberLabel;

    public MyVouchersPanel(MemberPanel parent) {
        super(parent);
    }

    @Override
    public String getScreenTitle() {
        return TITLE;
    }

    @Override
    public boolean isAvailable(Member selected) {
        return selected != null && selected.getId() != null;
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

        memberLabel = new JLabel("Socio: -");
        top.add(memberLabel);

        JButton refresh = new JButton("Actualizar bonos");

        refresh.addActionListener(e -> refresh());

        top.add(refresh);

        centerPanel.add(top, BorderLayout.NORTH);

        voucherTable = new VoucherBalanceTable();

        centerPanel.add(voucherTable, BorderLayout.CENTER);

        return centerPanel;
    }

    @Override
    public void onShow(Member selected) {

        getCenterPanel();

        member = selected;

        memberLabel.setText(
                member == null
                        ? "Socio: -"
                        : "Socio: " + member.getName()
                        + " (#" + member.getId() + ")"
        );

        refresh();
    }

    @Override
    public void onLeave() {

        member = null;

        if (voucherTable != null) {
            voucherTable.clear();
        }
    }

    private void refresh() {

        if (member == null || member.getId() == null) {
            voucherTable.clear();
            return;
        }

        try {

            voucherTable.setVouchers(
                    vouchers.findMemberVoucherBalances(member.getId())
            );

        } catch (RuntimeException e) {

            voucherTable.clear();

            JOptionPane.showMessageDialog(
                    hostPanel.getParentWindow(),
                    "No se han podido consultar tus bonos.\n"
                            + e.getMessage(),
                    TITLE,
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }
}
