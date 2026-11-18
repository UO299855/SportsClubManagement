package ips.clubmanagement.ui.admin.member;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Member;
import ips.clubmanagement.ui.component.ThemeAwareDatePicker;
import ips.clubmanagement.ui.component.DataTermsDialog;
import ips.clubmanagement.ui.contract.AbstractTerminalScreen;
import ips.clubmanagement.ui.contract.HostPanel;


import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;

public class AddMemberPanel extends AbstractTerminalScreen<Employee> {

    private static final String SCREEN_TITLE = "Crear socio";

    private JPanel centerPanel;
    private final JTextField nameField = new JTextField(20);
    private final ThemeAwareDatePicker birthDatePicker = new ThemeAwareDatePicker();
    private final JCheckBox largeFamilyCheckBox = new JCheckBox("Familia numerosa");
    private final JTextField ibanField = new JTextField(20);
    private final JTextField nifField = new JTextField(20);
    private final JCheckBox termsCheckBox = new JCheckBox("El socio acepta los términos y condiciones");

    public AddMemberPanel(HostPanel<Employee> parent) {
        super(parent);
        JPanel panel = getCenterPanel();
        panel.setLayout(new GridBagLayout());
        panel.setBorder(new EmptyBorder(20, 20, 20, 20));

        JPanel form = new JPanel(new GridLayout(0, 2, 10, 10));
        form.add(new JLabel("Nombre:"));
        form.add(nameField);
        form.add(new JLabel("Fecha de nacimiento (opcional):"));
        form.add(birthDatePicker);
        form.add(new JLabel("Familia numerosa:"));
        form.add(largeFamilyCheckBox);
        form.add(new JLabel("NIF:"));
        form.add(nifField);
        form.add(new JLabel("IBAN (opcional):"));
        form.add(ibanField);
        form.add(termsCheckBox);
        JButton termsButton = new JButton("Ver los términos y condiciones");
        termsButton.addActionListener(event -> DataTermsDialog.show(panel));
        form.add(termsButton);
        form.add(new JLabel());
        JButton saveButton = new JButton("Guardar");
        saveButton.setEnabled(false);
        DocumentListener listener = new DocumentListener() {
            private void updateSaveButton() {
                saveButton.setEnabled(!nameField.getText().isBlank() && !nifField.getText().isBlank()
                        && termsCheckBox.isSelected());
            }

            @Override
            public void insertUpdate(DocumentEvent event) { updateSaveButton(); }

            @Override
            public void removeUpdate(DocumentEvent event) { updateSaveButton(); }

            @Override
            public void changedUpdate(DocumentEvent event) { updateSaveButton(); }
        };
        nameField.getDocument().addDocumentListener(listener);
        nifField.getDocument().addDocumentListener(listener);
        termsCheckBox.addActionListener(event -> saveButton.setEnabled(!nameField.getText().isBlank()
                && !nifField.getText().isBlank() && termsCheckBox.isSelected()));
        saveButton.addActionListener(event -> addMember(parent));
        form.add(saveButton);
        panel.add(form);
    }

    private void addMember(HostPanel<Employee> parent) {
        try {
            if (!birthDatePicker.isTextFieldValid()) {
                throw new BusinessException("Introduce una fecha de nacimiento válida.");
            }

            Member member = new Member();
            member.setName(nameField.getText().trim());
            member.setBirthDate(birthDatePicker.getDate());
            member.setLargeFamily(largeFamilyCheckBox.isSelected());
            member.setIban(ibanField.getText().trim());
            member.setNif(nifField.getText().trim());
            member.setDataTermsAccepted(termsCheckBox.isSelected());
            Factories.service.createMemberService().addMember(member);

            JOptionPane.showMessageDialog(hostPanel.getParentWindow(), "El socio se ha creado correctamente.",
                    "Socio creado", JOptionPane.INFORMATION_MESSAGE);
            nameField.setText("");
            birthDatePicker.clear();
            largeFamilyCheckBox.setSelected(false);
            ibanField.setText("");
            nifField.setText("");
            termsCheckBox.setSelected(false);
            parent.backToParent();
        } catch (RuntimeException exception) {
            JOptionPane.showMessageDialog(hostPanel.getParentWindow(), exception.getMessage(),
                    "Error al crear el socio", JOptionPane.ERROR_MESSAGE);
        }
    }

    @Override
    public JPanel getCenterPanel() {
        if (centerPanel == null) {
            centerPanel = new JPanel();
        }
        return centerPanel;
    }

    @Override
    public String getScreenTitle() {
        return SCREEN_TITLE;
    }
}
