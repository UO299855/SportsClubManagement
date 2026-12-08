package clubmanagement.ui.admin.member;

import clubmanagement.factory.Factories;
import clubmanagement.model.BusinessException;
import clubmanagement.model.entity.Employee;
import clubmanagement.model.entity.Member;
import clubmanagement.ui.component.ThemeAwareDatePicker;
import clubmanagement.ui.component.DataTermsDialog;
import clubmanagement.ui.contract.AbstractTerminalScreen;
import clubmanagement.ui.contract.HostPanel;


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
    private final JTextField usernameField = new JTextField(20);
    private final JPasswordField passwordField = new JPasswordField(20);
    private final JButton saveButton = new JButton("Guardar");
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
        form.add(new JLabel("Usuario:"));
        form.add(usernameField);
        form.add(new JLabel("Contraseña:"));
        form.add(passwordField);
        form.add(new JLabel("IBAN (opcional):"));
        form.add(ibanField);
        form.add(termsCheckBox);
        JButton termsButton = new JButton("Ver los términos y condiciones");
        termsButton.addActionListener(event -> DataTermsDialog.show(panel));
        form.add(termsButton);
        form.add(new JLabel());
        passwordField.setToolTipText("La contraseña debe tener al menos 4 caracteres.");
        saveButton.setEnabled(false);
        Runnable updateSaveButton = () -> saveButton.setEnabled(
                !nameField.getText().isBlank()
                        && !nifField.getText().isBlank()
                        && !usernameField.getText().isBlank()
                        && passwordField.getPassword().length > 0
                        && termsCheckBox.isSelected());
        DocumentListener listener = new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) { updateSaveButton.run(); }

            @Override
            public void removeUpdate(DocumentEvent event) { updateSaveButton.run(); }

            @Override
            public void changedUpdate(DocumentEvent event) { updateSaveButton.run(); }
        };
        nameField.getDocument().addDocumentListener(listener);
        nifField.getDocument().addDocumentListener(listener);
        usernameField.getDocument().addDocumentListener(listener);
        passwordField.getDocument().addDocumentListener(listener);
        termsCheckBox.addActionListener(event -> updateSaveButton.run());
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
            Factories.service.createMemberService().addMember(
                    member,
                    usernameField.getText(),
                    new String(passwordField.getPassword())
            );

            JOptionPane.showMessageDialog(hostPanel.getParentWindow(), "El socio se ha creado correctamente.",
                    "Socio creado", JOptionPane.INFORMATION_MESSAGE);
            nameField.setText("");
            birthDatePicker.clear();
            largeFamilyCheckBox.setSelected(false);
            ibanField.setText("");
            nifField.setText("");
            usernameField.setText("");
            passwordField.setText("");
            termsCheckBox.setSelected(false);
            saveButton.setEnabled(false);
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
