package ips.clubmanagement.ui.admin.member;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Member;
import ips.clubmanagement.ui.component.ThemeAwareDatePicker;
import ips.clubmanagement.ui.contract.AbstractReturnScreen;
import ips.clubmanagement.ui.contract.ParentScreen;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class AddMemberPanel extends AbstractReturnScreen {

    private static final String SCREEN_TITLE = "Crear socio";

    private JPanel centerPanel;
    private final JTextField nameField = new JTextField(20);
    private final ThemeAwareDatePicker birthDatePicker = new ThemeAwareDatePicker();
    private final JCheckBox largeFamilyCheckBox = new JCheckBox("Familia numerosa");

    public AddMemberPanel(ParentScreen parent) {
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
        form.add(new JLabel());
        JButton saveButton = new JButton("Guardar");
        saveButton.addActionListener(event -> addMember(parent));
        form.add(saveButton);
        panel.add(form);
    }

    private void addMember(ParentScreen parent) {
        try {
            if (!birthDatePicker.isTextFieldValid()) {
                throw new BusinessException("Introduce una fecha de nacimiento válida.");
            }

            Member member = new Member();
            member.setName(nameField.getText().trim());
            member.setBirthDate(birthDatePicker.getDate());
            member.setLargeFamily(largeFamilyCheckBox.isSelected());
            Factories.service.createMemberService().addMember(member);

            JOptionPane.showMessageDialog(this, "El socio se ha creado correctamente.",
                    "Socio creado", JOptionPane.INFORMATION_MESSAGE);
            nameField.setText("");
            birthDatePicker.clear();
            largeFamilyCheckBox.setSelected(false);
            parent.backToParent();
        } catch (RuntimeException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage(),
                    "Error al crear el socio", JOptionPane.ERROR_MESSAGE);
        }
    }

    @Override
    protected JPanel getCenterPanel() {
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
