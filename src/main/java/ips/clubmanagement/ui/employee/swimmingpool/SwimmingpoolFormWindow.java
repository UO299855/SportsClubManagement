
package ips.clubmanagement.ui.employee.swimmingpool;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Facility;
import ips.clubmanagement.model.entity.WaterMeasurement;
import ips.clubmanagement.model.service.swimmingpool.PoolMonitorService;

import ips.clubmanagement.ui.contract.AbstractTerminalScreen;
import ips.clubmanagement.ui.contract.HostPanel;
import ips.clubmanagement.ui.util.ComboUtil;
import ips.clubmanagement.ui.util.DecimalDocumentFilter;
import ips.clubmanagement.ui.util.FieldValidation;

import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.border.TitledBorder;
import javax.swing.text.AbstractDocument;
import java.awt.*;
import java.math.BigDecimal;
import java.util.List;

public class SwimmingpoolFormWindow extends AbstractTerminalScreen<Employee> {

    private static final String SCREEN_TITLE =
            "Formulario de medición de piscina";

    private static final String FORM_TITLE =
            "Registrar medición del agua";

    private static final String FORM_DESCRIPTION =
            "Introduce los parámetros del agua de la piscina seleccionada.";

    private static final String SECTION_FACILITY =
            "1. Selección de piscina";

    private static final String SECTION_PARAMETERS =
            "2. Parámetros del agua";

    private static final String LABEL_FACILITY = "Piscina";
    private static final String LABEL_PH = "pH";
    private static final String LABEL_FREE_CHLORINE = "Cloro libre";
    private static final String LABEL_ALKALINITY = "Alcalinidad";
    private static final String LABEL_CYANURIC_ACID = "Ácido cianúrico";
    private static final String LABEL_CALCIUM_HARDNESS = "Dureza cálcica";

    private static final String BUTTON_CONFIRM = "Confirmar medición";

    private static final String MESSAGE_MISSING_DATA =
            "Por favor, complete todos los campos antes de continuar.";
    private static final String TITLE_MISSING_DATA = "Datos incompletos";

    private static final String MESSAGE_INVALID_DATA =
            "Todos los campos deben contener números válidos.";
    private static final String TITLE_INVALID_DATA = "Datos no válidos";

    private static final String CONFIRMATION_MESSAGE =
            "Compruebe los valores introducidos:\n\n";
    private static final String CONFIRMATION_PH = "pH: ";
    private static final String CONFIRMATION_SWIMMINGPOOL =
            "Piscina (id, nombre): (%s, %s)\n";
    private static final String CONFIRMATION_FREE_CHLORINE = "Cloro libre: ";
    private static final String CONFIRMATION_ALKALINITY = "Alcalinidad: ";
    private static final String CONFIRMATION_CYANURIC_ACID = "Ácido cianúrico: ";
    private static final String CONFIRMATION_CALCIUM_HARDNESS = "Dureza cálcica: ";
    private static final String CONFIRMATION_UNIT = " ppm\n";
    private static final String CONFIRMATION_QUESTION =
            "\n¿Desea confirmar estos valores?";
    private static final String CONFIRMATION_TITLE = "Confirmar datos";

    private static final String INCIDENCE_MESSAGE =
            "Los valores de la piscina están fuera de los límites establecidos.\n"
                    + "Se ha abierto una incidencia de piscina y se ha asignado a %s (ID: %d).";

    private static final String NO_INCIDENCE_MESSAGE =
            "Los valores de la piscina son correctos.";

    private static final String NO_SENSE_MESSAGE =
            "Los valores introducidos no tienen sentido. Por favor, revise los datos.";
    private static final String NO_SENSE_TITLE = "Datos sin sentido";

    private static final String TITLE_INCIDENCE_OPENED = "Incidencia abierta";
    private static final String TITLE_MEASUREMENT_RECORDED = "Medición registrada";

    private static final int SECTION_GAP = 16;

    private static final PoolMonitorService service =
            Factories.service.createPoolMonitor();

    private JFormattedTextField txtPh;
    private JFormattedTextField txtFreeChlorine;
    private JFormattedTextField txtAlkalinity;
    private JFormattedTextField txtCyanuricAcid;
    private JFormattedTextField txtCalciumHardness;

    private JComboBox<Facility> cmbFacility;

    private transient Employee employee;
    private JPanel panel;

    public SwimmingpoolFormWindow(HostPanel<Employee> parent) {
        super(parent);
    }

    private void loadPools() {
        List<Facility> facilities = employee != null && employee.getTeam() != null
                ? service.findSwimmingPools(employee.getTeam())
                : List.of();

        ComboUtil.resetComboValues(cmbFacility, facilities);
    }

    private JFormattedTextField createDecimalField() {
        JFormattedTextField field = new JFormattedTextField();

        ((AbstractDocument) field.getDocument())
                .setDocumentFilter(new DecimalDocumentFilter());

        field.setColumns(12);
        field.setFont(field.getFont().deriveFont(15f));
        field.setHorizontalAlignment(JTextField.LEFT);
        field.setMargin(new Insets(5, 8, 5, 8));

        return field;
    }

    private void confirmValues() {
        Facility facility = ComboUtil.getSelected(cmbFacility);

        String ph = getFieldText(txtPh);
        String freeChlorine = getFieldText(txtFreeChlorine);
        String alkalinity = getFieldText(txtAlkalinity);
        String cyanuricAcid = getFieldText(txtCyanuricAcid);
        String calciumHardness = getFieldText(txtCalciumHardness);

        if (facility == null
                || ph.isEmpty()
                || freeChlorine.isEmpty()
                || alkalinity.isEmpty()
                || cyanuricAcid.isEmpty()
                || calciumHardness.isEmpty()) {

            JOptionPane.showMessageDialog(
                    hostPanel.getParentWindow(),
                    MESSAGE_MISSING_DATA,
                    TITLE_MISSING_DATA,
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        if (!FieldValidation.isDouble(ph)
                || !FieldValidation.isDouble(freeChlorine)
                || !FieldValidation.isDouble(alkalinity)
                || !FieldValidation.isDouble(cyanuricAcid)
                || !FieldValidation.isDouble(calciumHardness)) {

            JOptionPane.showMessageDialog(
                    hostPanel.getParentWindow(),
                    MESSAGE_INVALID_DATA,
                    TITLE_INVALID_DATA,
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        String confirmationMessage =
                CONFIRMATION_MESSAGE
                        + String.format(
                        CONFIRMATION_SWIMMINGPOOL,
                        facility.getId(),
                        facility.getName()
                )
                        + CONFIRMATION_PH + ph + "\n"
                        + CONFIRMATION_FREE_CHLORINE
                        + freeChlorine + CONFIRMATION_UNIT
                        + CONFIRMATION_ALKALINITY
                        + alkalinity + CONFIRMATION_UNIT
                        + CONFIRMATION_CYANURIC_ACID
                        + cyanuricAcid + CONFIRMATION_UNIT
                        + CONFIRMATION_CALCIUM_HARDNESS
                        + calciumHardness + CONFIRMATION_UNIT
                        + CONFIRMATION_QUESTION;

        int option = JOptionPane.showConfirmDialog(
                hostPanel.getParentWindow(),
                confirmationMessage,
                CONFIRMATION_TITLE,
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.QUESTION_MESSAGE
        );

        if (option != JOptionPane.OK_OPTION) {
            return;
        }

        WaterMeasurement measurement = new WaterMeasurement();

        measurement.setEmployee(employee);
        measurement.setFacility(facility);
        measurement.setPh(new BigDecimal(ph));
        measurement.setFreeChlorine(new BigDecimal(freeChlorine));
        measurement.setAlkalinity(new BigDecimal(alkalinity));
        measurement.setCyanuricAcid(new BigDecimal(cyanuricAcid));
        measurement.setCalciumHardness(new BigDecimal(calciumHardness));

        if (!service.makesSense(measurement)) {
            JOptionPane.showMessageDialog(
                    hostPanel.getParentWindow(),
                    NO_SENSE_MESSAGE,
                    NO_SENSE_TITLE,
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        Employee employeeAssigned = service.recordMeasurement(measurement);

        if (employeeAssigned != null) {
            JOptionPane.showMessageDialog(
                    hostPanel.getParentWindow(),
                    String.format(
                            INCIDENCE_MESSAGE,
                            employeeAssigned.getName(),
                            employeeAssigned.getId()
                    ),
                    TITLE_INCIDENCE_OPENED,
                    JOptionPane.WARNING_MESSAGE
            );
        } else {
            JOptionPane.showMessageDialog(
                    hostPanel.getParentWindow(),
                    NO_INCIDENCE_MESSAGE,
                    TITLE_MEASUREMENT_RECORDED,
                    JOptionPane.INFORMATION_MESSAGE
            );
        }

        resetComponents();
    }

    private String getFieldText(JFormattedTextField field) {
        return field.getText().trim();
    }

    @Override
    public JPanel getCenterPanel() {
        if (panel == null) {
            panel = createCenterPanel();
        }

        return panel;
    }

    private JPanel createCenterPanel() {
        JPanel root = new JPanel(new BorderLayout(0, SECTION_GAP));
        root.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        JPanel content = new JPanel(new GridBagLayout());
        content.setOpaque(false);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.NORTH;
        gbc.insets = new Insets(0, 0, SECTION_GAP, 0);

        gbc.gridy = 0;
        content.add(createHeader(), gbc);

        gbc.gridy = 1;
        content.add(createFacilitySection(), gbc);

        gbc.gridy = 2;
        content.add(createParametersSection(), gbc);

        gbc.gridy = 3;
        gbc.weighty = 1;
        gbc.fill = GridBagConstraints.BOTH;
        content.add(Box.createGlue(), gbc);

        JScrollPane scrollPane = new JScrollPane(content);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.setHorizontalScrollBarPolicy(
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER
        );
        scrollPane.setVerticalScrollBarPolicy(
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED
        );
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        scrollPane.getViewport().setOpaque(false);
        scrollPane.setOpaque(false);

        root.add(scrollPane, BorderLayout.CENTER);
        root.add(createButtonPanel(), BorderLayout.SOUTH);

        return root;
    }

    private JPanel createHeader() {
        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setOpaque(false);

        JLabel title = new JLabel(FORM_TITLE);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 23f));
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel description = new JLabel(FORM_DESCRIPTION);
        description.setFont(description.getFont().deriveFont(14f));
        description.setForeground(
                UIManager.getColor("Label.disabledForeground")
        );
        description.setBorder(
                BorderFactory.createEmptyBorder(7, 0, 0, 0)
        );
        description.setAlignmentX(Component.LEFT_ALIGNMENT);

        header.add(title);
        header.add(description);

        return header;
    }

    private JPanel createFacilitySection() {
        JPanel section = createSectionPanel(SECTION_FACILITY);

        cmbFacility = new JComboBox<>();
        cmbFacility.setFont(cmbFacility.getFont().deriveFont(14f));

        ComboUtil.setComboBoxDisplay(
                cmbFacility,
                facility -> facility.getName()
                        + " (ID: " + facility.getId() + ")"
        );

        JPanel content = new JPanel(new GridBagLayout());
        content.setOpaque(false);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridy = 0;
        gbc.insets = new Insets(4, 0, 4, 12);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0;
        gbc.weightx = 0;
        content.add(createFieldLabel(LABEL_FACILITY), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1;
        gbc.insets = new Insets(4, 0, 4, 0);
        content.add(cmbFacility, gbc);

        section.add(content, BorderLayout.CENTER);

        return section;
    }

    private JPanel createParametersSection() {
        JPanel section = createSectionPanel(SECTION_PARAMETERS);

        JPanel fields = new JPanel(new GridBagLayout());
        fields.setOpaque(false);

        txtPh = createDecimalField();
        txtFreeChlorine = createDecimalField();
        txtAlkalinity = createDecimalField();
        txtCyanuricAcid = createDecimalField();
        txtCalciumHardness = createDecimalField();

        addParameterRow(fields, 0, LABEL_PH, txtPh, "");
        addParameterRow(fields, 1, LABEL_FREE_CHLORINE, txtFreeChlorine, "ppm");
        addParameterRow(fields, 2, LABEL_ALKALINITY, txtAlkalinity, "ppm");
        addParameterRow(fields, 3, LABEL_CYANURIC_ACID, txtCyanuricAcid, "ppm");
        addParameterRow(fields, 4, LABEL_CALCIUM_HARDNESS, txtCalciumHardness, "ppm");

        section.add(fields, BorderLayout.CENTER);

        return section;
    }

    private void addParameterRow(
            JPanel fields,
            int row,
            String labelText,
            JFormattedTextField field,
            String unit) {

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridy = row;
        gbc.insets = new Insets(6, 0, 6, 12);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0;
        gbc.weightx = 0;
        fields.add(createFieldLabel(labelText), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1;
        fields.add(field, gbc);

        JLabel unitLabel = new JLabel(unit);
        unitLabel.setForeground(
                UIManager.getColor("Label.disabledForeground")
        );
        unitLabel.setFont(unitLabel.getFont().deriveFont(13f));

        gbc.gridx = 2;
        gbc.weightx = 0;
        gbc.insets = new Insets(6, 8, 6, 0);
        fields.add(unitLabel, gbc);
    }

    private JLabel createFieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(label.getFont().deriveFont(Font.PLAIN, 14f));
        return label;
    }

    private JPanel createSectionPanel(String title) {
        JPanel section = new JPanel(new BorderLayout(0, 12));
        section.setBorder(createSectionBorder(title));
        section.setAlignmentX(Component.LEFT_ALIGNMENT);
        section.setOpaque(true);
        section.setBackground(UIManager.getColor("Panel.background"));

        return section;
    }

    private Border createSectionBorder(String title) {
        Color borderColor = UIManager.getColor("Component.borderColor");

        if (borderColor == null) {
            borderColor = UIManager.getColor("Separator.foreground");
        }

        if (borderColor == null) {
            borderColor = Color.LIGHT_GRAY;
        }

        Border lineBorder = BorderFactory.createLineBorder(borderColor);
        Border padding = BorderFactory.createEmptyBorder(16, 18, 16, 18);

        Border titledBorder = BorderFactory.createTitledBorder(
                lineBorder,
                title,
                TitledBorder.LEADING,
                TitledBorder.TOP,
                UIManager.getFont("Label.font").deriveFont(Font.BOLD, 14f),
                UIManager.getColor("Label.foreground")
        );

        return BorderFactory.createCompoundBorder(titledBorder, padding);
    }

    private JPanel createButtonPanel() {
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.TRAILING));
        buttons.setOpaque(false);

        JButton btnConfirm = new JButton(BUTTON_CONFIRM);
        btnConfirm.setFont(btnConfirm.getFont().deriveFont(Font.BOLD, 14f));
        btnConfirm.addActionListener(event -> confirmValues());

        buttons.add(btnConfirm);

        return buttons;
    }

    @Override
    public String getScreenTitle() {
        return SCREEN_TITLE;
    }

    @Override
    public void onShow(Employee selectedEmployee) {
        employee = selectedEmployee;
        resetComponents();
        loadPools();
    }

    @Override
    public boolean isAvailable(Employee selectedEmployee) {
        if (selectedEmployee == null || selectedEmployee.getTeam() == null) {
            return false;
        }

        return !service.findSwimmingPools(selectedEmployee.getTeam()).isEmpty();
    }

    private void resetComponents() {
        if (txtPh == null) {
            return;
        }

        txtPh.setText("");
        txtFreeChlorine.setText("");
        txtAlkalinity.setText("");
        txtCyanuricAcid.setText("");
        txtCalciumHardness.setText("");

        if (cmbFacility != null) {
            cmbFacility.setSelectedIndex(-1);
        }
    }
}
