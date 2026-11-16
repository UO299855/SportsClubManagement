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
        JPanel data = new JPanel(new BorderLayout(10, 10));
        data.setBorder(BorderFactory.createTitledBorder("Mis datos"));
        JPanel fields = new JPanel(new GridLayout(0, 2, 10, 10));
        addField(fields, "Nombre:", name);
        addField(fields, "NIF:", nif);
        addField(fields, "Fecha de nacimiento:", birthDate);
        addField(fields, "IBAN:", iban);
        largeFamily.setEnabled(false);
        fields.add(largeFamily);
        data.add(fields, BorderLayout.CENTER);
        JPanel dataActions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton request = new JButton("Solicitar modificación");
        request.setEnabled(false);
        request.setToolTipText("La solicitud de modificación aún no está disponible");
        dataActions.add(request);
        data.add(dataActions, BorderLayout.SOUTH);
        centerPanel.add(data, BorderLayout.NORTH);

        JPanel additionalData = new JPanel(new GridLayout(0, 1, 0, 8));
        additionalData.setBorder(BorderFactory.createTitledBorder("Más información"));
        additionalData.add(new JLabel("Pagos y recibos"));
        additionalData.add(new JLabel("Bonos comprados, disponibles y utilizados"));
        additionalData.add(new JLabel("Reservas"));
        additionalData.add(new JLabel("Inscripciones y listas de espera de cursillos"));
        additionalData.add(new JLabel("Consulta de esta información pendiente de implementar"));
        centerPanel.add(additionalData, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton download = new JButton("Descargar datos");
        download.setEnabled(false);
        download.setToolTipText("La descarga de datos aún no está disponible");
        actions.add(download);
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
