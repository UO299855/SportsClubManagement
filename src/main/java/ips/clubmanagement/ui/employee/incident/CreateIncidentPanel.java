package ips.clubmanagement.ui.employee.incident;

import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Facility;
import ips.clubmanagement.model.entity.IncidentType;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.service.incident.IncidentService;

import ips.clubmanagement.ui.contract.AbstractTerminalScreen;
import ips.clubmanagement.ui.employee.EmployeePanel;
import ips.clubmanagement.ui.util.ColorUtil;
import ips.clubmanagement.ui.util.ComboUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.Serial;
import java.util.List;

public class CreateIncidentPanel extends AbstractTerminalScreen<Employee> {

    private JComboBox<Facility> cbFacility;
    private JComboBox<IncidentType> cbType;
    private JTextArea txtDescription;
    private JButton btnCreate;


    private final IncidentService service;

    private Employee selectedEmployee;

    public CreateIncidentPanel(EmployeePanel employeePanel){
        super(employeePanel);
        service = Factories.service.forIncident();
    }

    @Override
    public String getScreenTitle() {
        return "Registrar incidencia";
    }

    @Override
    public JPanel getCenterPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BorderLayout(10, 10));
        panel.setBackground(ColorUtil.getFromLaf("Panel.background",
                new Color(245, 247, 250)));
        panel.setBorder(new EmptyBorder(18, 24, 18, 24));
        initComponents(panel);
        return panel;
    }

    @Override
    public void onShow(Employee selectedEmployee) {
        this.selectedEmployee = selectedEmployee;
        loadFacilities();
    }

    private void initComponents(JPanel panel){
        Color primary = ColorUtil.getFromLaf(
                "Button.default.background",new Color(40, 91, 160));
        Color textColor = ColorUtil.getFromLaf("Label.foreground",
                new Color(45, 55, 72));
        Color borderColor = ColorUtil.getFromLaf("Component.borderColor",
                new Color(220, 226, 234));

        JPanel formPanel = new JPanel(
                new GridBagLayout()
        );
        formPanel.setBackground(ColorUtil.getFromLaf("TextField.background",
                Color.WHITE));
        formPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(borderColor),
                new EmptyBorder(24, 28, 24, 28)
        ));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        gbc.insets = new Insets(6, 0, 8, 0);

        JLabel lblFacility = new JLabel("Instalación:");
        lblFacility.setForeground(textColor);
        lblFacility.setFont(lblFacility.getFont().deriveFont(Font.BOLD, 13f));

        cbFacility = new JComboBox<Facility>();
        ComboUtil.setComboBoxDisplay(cbFacility, Facility::getName);
        cbFacility.setPreferredSize(new Dimension(300, 36));
        cbFacility.setBackground(ColorUtil.getFromLaf("TextField.background",
                Color.WHITE));

        JLabel lblType = new JLabel("Tipo:");
        lblType.setForeground(textColor);
        lblType.setFont(lblType.getFont().deriveFont(Font.BOLD, 13f));

        cbType = new JComboBox<>(IncidentType.values());
        ComboUtil.setComboBoxDisplay(cbType, type -> type.displayName);
        cbType.setPreferredSize(new Dimension(300, 36));
        cbType.setBackground(ColorUtil.getFromLaf("TextField.background",
                Color.WHITE));

        JLabel lblDescription = new JLabel("Descripción:");
        lblDescription.setForeground(textColor);
        lblDescription.setFont(lblDescription.getFont().deriveFont(Font.BOLD, 13f));

        txtDescription = new JTextArea(5, 30);

        txtDescription.setLineWrap(true);
        txtDescription.setWrapStyleWord(true);
        txtDescription.setFont(txtDescription.getFont().deriveFont(13f));
        txtDescription.setMargin(new Insets(10, 12, 10, 12));

        JScrollPane scrollDescription = new JScrollPane(txtDescription);
        scrollDescription.setBorder(BorderFactory.createLineBorder(borderColor));
        scrollDescription.setPreferredSize(new Dimension(300, 140));
        scrollDescription.setMinimumSize(new Dimension(150, 100));

        gbc.gridx = 0;
        gbc.gridy = 0;
        formPanel.add(lblFacility, gbc);

        gbc.gridy = 1;
        formPanel.add(cbFacility, gbc);

        gbc.gridy = 2;
        gbc.insets = new Insets(16, 0, 8, 0);
        formPanel.add(lblType, gbc);

        gbc.gridy = 3;
        gbc.insets = new Insets(6, 0, 8, 0);
        formPanel.add(cbType, gbc);

        gbc.gridy = 4;
        gbc.insets = new Insets(16, 0, 8, 0);
        formPanel.add(lblDescription, gbc);

        gbc.gridy = 5;
        gbc.weighty = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(6, 0, 0, 0);
        formPanel.add(scrollDescription, gbc);

        btnCreate = new JButton("Crear incidencia");

        btnCreate.addActionListener(
                e -> createIncident()
        );

        btnCreate.setBackground(primary);
        btnCreate.setForeground(ColorUtil.getFromLaf(
                "Button.default.foreground",
                Color.WHITE));
        btnCreate.setFont(btnCreate.getFont().deriveFont(Font.BOLD, 13f));
        btnCreate.setFocusPainted(false);
        btnCreate.setOpaque(true);
        btnCreate.setBorder(new EmptyBorder(12, 28, 12, 28));
        btnCreate.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 12));
        buttonPanel.setOpaque(false);
        buttonPanel.add(btnCreate);

        JPanel formContainer = new JPanel(new BorderLayout());
        formContainer.setOpaque(false);
        formContainer.add(formPanel, BorderLayout.NORTH);

        panel.add(formContainer, BorderLayout.CENTER);
        panel.add(buttonPanel, BorderLayout.SOUTH);
    }

    private void createIncident() {
        Facility facility = (Facility) cbFacility.getSelectedItem();

        IncidentType type = (IncidentType) cbType.getSelectedItem();

        String description = txtDescription.getText();

        if (facility == null) {
            JOptionPane.showMessageDialog(
                    hostPanel.getParentWindow(),
                    "Debe seleccionar una instalación",
                    "Error",
                    JOptionPane.ERROR_MESSAGE
            );
            return;
        }

        try {
            IncidentService.IncidentCreationResult result = service.createIncidentDetailed(
                    selectedEmployee.getId(),
                    facility.getId(),
                    type,
                    description
            );
            JOptionPane.showMessageDialog(
                    hostPanel.getParentWindow(),
                    result.duplicate()
                            ? "Esta incidencia ya estaba registrada.\n"
                            + "Hemos añadido tu información a la incidencia #" + result.id() + ".\n"
                            + "Ahora puedes verla y aportar comentarios desde Mis incidencias."
                            : "Incidencia registrada correctamente.\n"
                            + "Referencia: " + result.id(),
                    "Incidencia",
                    JOptionPane.INFORMATION_MESSAGE
            );
            txtDescription.setText("");

        } catch (IllegalArgumentException | IllegalStateException e) {
            JOptionPane.showMessageDialog(
                    hostPanel.getParentWindow(),
                    e.getMessage(),
                    "Error",
                    JOptionPane.ERROR_MESSAGE
            );

        }
    }

    private void loadFacilities(){
        cbFacility.removeAllItems();

        List<Facility> facilities = service.findAllFacilities();

        for (Facility facility : facilities){
            cbFacility.addItem(facility);
        }
    }

}
