package ips.clubmanagement.ui;

import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Facility;
import ips.clubmanagement.model.entity.IncidentType;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.service.incident.IncidentService;
import ips.clubmanagement.ui.contract.AbstractReturnScreen;
import ips.clubmanagement.ui.util.ComboUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.Serial;
import java.util.List;

public class CreateIncidentPanel extends AbstractReturnScreen {
    @Serial
    private static final long serialVersionUID = 1L;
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
    protected JPanel getCenterPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BorderLayout(10, 10));
        initComponents(panel);
        return panel;
    }

    @Override
    public void onShow(Employee selectedEmployee) {
        this.selectedEmployee = selectedEmployee;
        loadFacilities();
    }

    private void initComponents(JPanel panel){
        JPanel formPanel = new JPanel(
                new GridLayout(3, 2, 10, 10)
        );
        formPanel.setBorder(new EmptyBorder(0,10,0,10));

        JLabel lblFacility = new JLabel("Instalación:");

        cbFacility = new JComboBox<Facility>();
        ComboUtil.setComboBoxDisplay(cbFacility, Facility::getName);

        JLabel lblType = new JLabel("Tipo:");

        cbType = new JComboBox<>(IncidentType.values());
        ComboUtil.setComboBoxDisplay(cbType, type -> type.displayName);

        JLabel lblDescription = new JLabel("Descripción:");

        txtDescription = new JTextArea(5, 30);

        txtDescription.setLineWrap(true);
        txtDescription.setWrapStyleWord(true);

        JScrollPane scrollDescription = new JScrollPane(txtDescription);

        formPanel.add(lblFacility);
        formPanel.add(cbFacility);

        formPanel.add(lblType);
        formPanel.add(cbType);

        formPanel.add(lblDescription);
        formPanel.add(scrollDescription);

        btnCreate = new JButton("Crear incidencia");

        btnCreate.addActionListener(
                e -> createIncident()
        );

        panel.add(formPanel, BorderLayout.CENTER);
        panel.add(btnCreate, BorderLayout.SOUTH);
    }

    private void createIncident() {
        Facility facility = (Facility) cbFacility.getSelectedItem();

        IncidentType type = (IncidentType) cbType.getSelectedItem();

        String description = txtDescription.getText();

        if (facility == null) {
            JOptionPane.showMessageDialog(
                    this,
                    "Debe seleccionar una instalación",
                    "Error",
                    JOptionPane.ERROR_MESSAGE
            );
            return;
        }

        try {
            int incidentId = service.createIncident(
                    selectedEmployee.getId(),
                    facility.getId(),
                    type,
                    description
            );
            JOptionPane.showMessageDialog(
                    this,
                    "Incidencia registrada correctamente.\n"
                            + "Referencia: " + incidentId,
                    "Incidencia",
                    JOptionPane.INFORMATION_MESSAGE
            );
            txtDescription.setText("");

        } catch (IllegalArgumentException | IllegalStateException e) {
            JOptionPane.showMessageDialog(
                    this,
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
