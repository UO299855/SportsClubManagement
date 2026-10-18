package ips.clubmanagement.ui;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Facility;
import ips.clubmanagement.model.entity.WaterMeasurement;
import ips.clubmanagement.model.service.swimmingpool.PoolMonitorService;
import ips.clubmanagement.ui.contract.AbstractReturnScreen;
import ips.clubmanagement.ui.contract.ParentScreen;
import ips.clubmanagement.ui.util.ComboUtil;
import ips.clubmanagement.ui.util.DecimalDocumentFilter;
import ips.clubmanagement.ui.util.FieldValidation;

import javax.swing.*;
import javax.swing.text.AbstractDocument;
import java.awt.*;
import java.math.BigDecimal;
import java.util.List;

public class SwimmingpoolFormWindow extends AbstractReturnScreen {

    private static final String SCREEN_TITLE =
            "Formulario de medición de piscina";

    private static final String LABEL_FACILITY = "Piscina:";
    private static final String LABEL_PH = "pH:";
    private static final String LABEL_FREE_CHLORINE = "Cloro libre (ppm):";
    private static final String LABEL_ALKALINITY = "Alcalinidad (ppm):";
    private static final String LABEL_CYANURIC_ACID = "Ácido cianúrico (ppm):";
    private static final String LABEL_CALCIUM_HARDNESS = "Dureza cálcica (ppm):";

    private static final String BUTTON_CONFIRM = "Confirmar";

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
                    + "Se ha abierto una incidencia de piscina.";
    private static final String NO_INCIDENCE_MESSAGE =
            "Los valores de la piscina son correctos.";
    private static final String INCIDENCE_TITLE = "Incidencia abierta";
    private static final String NO_INCIDENCE_TITLE = "Valores correctos";

    private static final String NO_SENSE_MESSAGE =
            "Los valores introducidos no tienen sentido. Por favor, revise los datos.";
    private static final String NO_SENSE_TITLE = "Datos sin sentido";

    private JFormattedTextField txtPh;
    private JFormattedTextField txtFreeChlorine;
    private JFormattedTextField txtAlkalinity;
    private JFormattedTextField txtCyanuricAcid;
    private JFormattedTextField txtCalciumHardness;

    private JComboBox<Facility> cmbFacility;

    private static final PoolMonitorService service =
            Factories.service.createPoolMonitor();

    private transient Employee employee;
    private JPanel panel;

    public SwimmingpoolFormWindow(ParentScreen parent) {
        super(parent);
    }

    private void loadPools() {
        List<Facility> facilities = employee.getTeam() != null ? service.findSwimmingPools(employee.getTeam()) : List.of();
        ComboUtil.resetComboValues(cmbFacility, facilities);
    }

    private JFormattedTextField createDecimalField() {
        JFormattedTextField field = new JFormattedTextField();

        ((AbstractDocument) field.getDocument())
                .setDocumentFilter(new DecimalDocumentFilter());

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
                    this,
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
                    this,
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
                this,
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
                    this,
                    NO_SENSE_MESSAGE,
                    NO_SENSE_TITLE,
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        boolean valuesValid = service.checkPoolValues(measurement);
        service.addWaterMeasurement(measurement);

        if (!valuesValid) {
            service.openPoolIncidence(measurement);

            JOptionPane.showMessageDialog(
                    this,
                    INCIDENCE_MESSAGE,
                    INCIDENCE_TITLE,
                    JOptionPane.WARNING_MESSAGE
            );
        } else {
            JOptionPane.showMessageDialog(
                    this,
                    NO_INCIDENCE_MESSAGE,
                    NO_INCIDENCE_TITLE,
                    JOptionPane.INFORMATION_MESSAGE
            );
        }
    }

    private String getFieldText(JFormattedTextField field) {
        return field.getText().trim();
    }

    @Override
    protected JPanel getCenterPanel() {
        if (panel == null) {
            panel = createCenterPanel();
        }

        return panel;
    }

    private JPanel createCenterPanel() {
        JPanel p = new JPanel(new GridLayout(7, 2, 10, 10));
        p.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        p.add(new JLabel(LABEL_FACILITY));

        cmbFacility = new JComboBox<>();
        ComboUtil.setComboBoxDisplay(
                cmbFacility,
                facility -> facility.getName() + " (ID: " + facility.getId() + ")"
        );
        p.add(cmbFacility);

        p.add(new JLabel(LABEL_PH));
        txtPh = createDecimalField();
        p.add(txtPh);

        p.add(new JLabel(LABEL_FREE_CHLORINE));
        txtFreeChlorine = createDecimalField();
        p.add(txtFreeChlorine);

        p.add(new JLabel(LABEL_ALKALINITY));
        txtAlkalinity = createDecimalField();
        p.add(txtAlkalinity);

        p.add(new JLabel(LABEL_CYANURIC_ACID));
        txtCyanuricAcid = createDecimalField();
        p.add(txtCyanuricAcid);

        p.add(new JLabel(LABEL_CALCIUM_HARDNESS));
        txtCalciumHardness = createDecimalField();
        p.add(txtCalciumHardness);

        p.add(new JLabel());
        JButton btnConfirm = new JButton(BUTTON_CONFIRM);
        btnConfirm.addActionListener(e -> confirmValues());
        p.add(btnConfirm);

        return p;
    }

    @Override
    public String getScreenTitle() {
        return SCREEN_TITLE;
    }

    @Override
    public void onShow(Employee selectedEmployee) {
        if (!checkTeamMembership(selectedEmployee)) {
            return;
        }
        resetComponents();
        employee = selectedEmployee;
        loadPools();
    }

    private boolean checkTeamMembership(Employee selectedEmployee) {
        if (selectedEmployee.getTeam() == null) {
            JOptionPane.showMessageDialog(
                    this,
                    "No perteneces a ningún equipo.",
                    "Empleado sin equipo",
                    JOptionPane.WARNING_MESSAGE
            );
            return false;
        }
        if (service.findSwimmingPools(selectedEmployee.getTeam()).isEmpty()) {
            JOptionPane.showMessageDialog(
                    this,
                    "Tu equipo no tiene piscinas asignadas.",
                    "Equipo sin piscinas",
                    JOptionPane.WARNING_MESSAGE
            );
            return false;
        }
        return true;
    }

    private void resetComponents() {
        txtPh.setText("");
        txtFreeChlorine.setText("");
        txtAlkalinity.setText("");
        txtCyanuricAcid.setText("");
        txtCalciumHardness.setText("");
    }
}