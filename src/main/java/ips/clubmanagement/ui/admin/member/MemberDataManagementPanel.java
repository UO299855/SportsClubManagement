package ips.clubmanagement.ui.admin.member;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.Comparator;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Member;
import ips.clubmanagement.ui.contract.AbstractSectionPanel;
import ips.clubmanagement.ui.contract.AbstractTerminalScreen;
import ips.clubmanagement.ui.util.ComboUtil;

public class MemberDataManagementPanel extends AbstractTerminalScreen<Employee> {

    private JPanel centerPanel;
    private JComboBox<Member> members;
    private final JTextField name = new JTextField();
    private final JTextField nif = new JTextField();
    private final JTextField birthDate = new JTextField();
    private final JTextField iban = new JTextField();
    private final JCheckBox largeFamily = new JCheckBox("Familia numerosa");

    public MemberDataManagementPanel(AbstractSectionPanel<Employee> parent) {
        super(parent);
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
        JPanel content = new JPanel(new BorderLayout(10, 15));
        JPanel selection = new JPanel(new FlowLayout(FlowLayout.LEFT));
        selection.setBorder(BorderFactory.createTitledBorder("Socio"));
        members = new JComboBox<>();
        ComboUtil.setComboBoxDisplay(members, member -> member.getName() + " (" + member.getNif() + ")");
        members.addActionListener(event -> showSelectedMember());
        selection.add(members);
        content.add(selection, BorderLayout.NORTH);

        JPanel data = new JPanel(new GridLayout(0, 2, 10, 10));
        data.setBorder(BorderFactory.createTitledBorder("Datos"));
        addField(data, "Nombre:", name);
        addField(data, "NIF:", nif);
        addField(data, "Fecha de nacimiento:", birthDate);
        addField(data, "IBAN:", iban);
        largeFamily.setEnabled(false);
        data.add(largeFamily);
        content.add(data, BorderLayout.CENTER);
        centerPanel.add(content, BorderLayout.NORTH);

        JPanel additionalData = new JPanel(new GridLayout(0, 1, 0, 8));
        additionalData.setBorder(BorderFactory.createTitledBorder("Más información"));
        additionalData.add(new JLabel("Pagos y recibos"));
        additionalData.add(new JLabel("Bonos comprados, disponibles y utilizados"));
        additionalData.add(new JLabel("Reservas"));
        additionalData.add(new JLabel("Inscripciones y listas de espera de cursillos"));
        additionalData.add(new JLabel("Consulta de esta información pendiente de implementar"));
        centerPanel.add(additionalData, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton save = new JButton("Guardar");
        save.setEnabled(false);
        save.setToolTipText("La gestión de solicitudes aún no está disponible");
        actions.add(save);
        centerPanel.add(actions, BorderLayout.SOUTH);
        return centerPanel;
    }

    private void addField(JPanel panel, String label, JTextField field) {
        field.setEditable(false);
        panel.add(new JLabel(label));
        panel.add(field);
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
        Member member = (Member) members.getSelectedItem();
        name.setText(member == null ? "" : member.getName());
        nif.setText(member == null ? "" : member.getNif());
        birthDate.setText(member == null || member.getBirthDate() == null ? "" : member.getBirthDate().toString());
        iban.setText(member == null ? "" : member.getIban());
        largeFamily.setSelected(member != null && member.isLargeFamily());
    }
}
