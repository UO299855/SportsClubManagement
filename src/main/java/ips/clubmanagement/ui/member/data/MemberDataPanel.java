package ips.clubmanagement.ui.member.data;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

import ips.clubmanagement.model.entity.Member;
import ips.clubmanagement.ui.contract.AbstractTerminalScreen;
import ips.clubmanagement.ui.member.MemberPanel;

public class MemberDataPanel extends AbstractTerminalScreen<Member> {

    private JPanel centerPanel;
    private final JTextField name = new JTextField();
    private final JTextField nif = new JTextField();
    private final JTextField birthDate = new JTextField();
    private final JTextField iban = new JTextField();
    private final JCheckBox largeFamily = new JCheckBox("Familia numerosa");

    public MemberDataPanel(MemberPanel parent) {
        super(parent);
    }

    @Override
    public String getScreenTitle() {
        return "Mis datos";
    }

    @Override
    public JPanel getCenterPanel() {
        if (centerPanel != null) return centerPanel;

        centerPanel = new JPanel(new BorderLayout(10, 15));
        centerPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        JPanel data = new JPanel(new GridLayout(0, 2, 10, 10));
        data.setBorder(BorderFactory.createTitledBorder("Mis datos"));
        addField(data, "Nombre:", name);
        addField(data, "NIF:", nif);
        addField(data, "Fecha de nacimiento:", birthDate);
        addField(data, "IBAN:", iban);
        largeFamily.setEnabled(false);
        data.add(largeFamily);
        centerPanel.add(data, BorderLayout.NORTH);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton request = new JButton("Solicitar modificación");
        request.setEnabled(false);
        request.setToolTipText("La solicitud de modificación aún no está disponible");
        actions.add(request);
        centerPanel.add(actions, BorderLayout.SOUTH);
        return centerPanel;
    }

    private void addField(JPanel panel, String label, JTextField field) {
        field.setEditable(false);
        panel.add(new JLabel(label));
        panel.add(field);
    }

    @Override
    public void onShow(Member member) {
        getCenterPanel();
        name.setText(member == null ? "" : member.getName());
        nif.setText(member == null ? "" : member.getNif());
        birthDate.setText(member == null || member.getBirthDate() == null ? "" : member.getBirthDate().toString());
        iban.setText(member == null ? "" : member.getIban());
        largeFamily.setSelected(member != null && member.isLargeFamily());
    }
}
