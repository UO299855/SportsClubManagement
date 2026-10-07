package ips.clubmanagement.ui;

import ips.clubmanagement.model.entity.WaterMeasurement;
import ips.clubmanagement.model.service.PoolMonitorService;
import ips.clubmanagement.ui.util.FieldValidation;

import javax.swing.*;
import java.awt.*;
import java.math.BigDecimal;

public class SwimmingpoolFormWindow extends JFrame {

    private final JTextField txtPh;
    private final JTextField txtFreeChlorine;
    private final JTextField txtAlkalinity;
    private final JTextField txtCyanuricAcid;
    private final JTextField txtCalciumHardness;

    private PoolMonitorService service;
    private WaterMeasurement measurement = new WaterMeasurement();

    public SwimmingpoolFormWindow() {
        setTitle("Estado de la piscina");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(450, 300);
        setLocationRelativeTo(null);

        JPanel panel = new JPanel(new GridLayout(6, 2, 10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // pH
        panel.add(new JLabel("pH:"));
        txtPh = new JTextField();
        panel.add(txtPh);

        // Free chlorine
        panel.add(new JLabel("Free chlorine (ppm):"));
        txtFreeChlorine = new JTextField();
        panel.add(txtFreeChlorine);

        // Alkalinity
        panel.add(new JLabel("Alkalinity (ppm):"));
        txtAlkalinity = new JTextField();
        panel.add(txtAlkalinity);

        // Cyanuric acid
        panel.add(new JLabel("Cyanuric acid (ppm):"));
        txtCyanuricAcid = new JTextField();
        panel.add(txtCyanuricAcid);

        // Calcium hardness
        panel.add(new JLabel("Calcium hardness (ppm):"));
        txtCalciumHardness = new JTextField();
        panel.add(txtCalciumHardness);

        // Confirmation button
        JButton btnConfirm = new JButton("Confirm");
        panel.add(new JLabel());
        panel.add(btnConfirm);

        // Button action
        btnConfirm.addActionListener(e -> {

            // Check that all fields have been filled in
            if (txtPh.getText().trim().isEmpty()
                    || txtFreeChlorine.getText().trim().isEmpty()
                    || txtAlkalinity.getText().trim().isEmpty()
                    || txtCyanuricAcid.getText().trim().isEmpty()
                    || txtCalciumHardness.getText().trim().isEmpty()) {

                JOptionPane.showMessageDialog(
                        this,
                        "Please fill in all the fields before continuing.",
                        "Missing data",
                        JOptionPane.WARNING_MESSAGE
                );

                return;
            }

            if (!FieldValidation.isDouble(txtPh.getText())
                    || !FieldValidation.isDouble(txtFreeChlorine.getText())
                    || !FieldValidation.isDouble(txtAlkalinity.getText())
                    || !FieldValidation.isDouble(txtCyanuricAcid.getText())
                    || !FieldValidation.isDouble(txtCalciumHardness.getText())) {

                JOptionPane.showMessageDialog(
                        this,
                        "All fields must contain valid numbers.",
                        "Invalid data",
                        JOptionPane.WARNING_MESSAGE
                );

                return;
            }

            String ph = txtPh.getText().trim();
            String freeChlorine = txtFreeChlorine.getText().trim();
            String alkalinity = txtAlkalinity.getText().trim();
            String cyanuricAcid = txtCyanuricAcid.getText().trim();
            String calciumHardness = txtCalciumHardness.getText().trim();

            int option = JOptionPane.showConfirmDialog(
                    this,
                    "Do you want to confirm the submission of these values?",
                    "Confirm data",
                    JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.QUESTION_MESSAGE
            );

            if (option == JOptionPane.CANCEL_OPTION) {
                return;
            }

            if (option == JOptionPane.OK_OPTION) {

                measurement.setPh(
                        BigDecimal.valueOf(Double.parseDouble(ph))
                );

                measurement.setFreeChlorine(
                        BigDecimal.valueOf(Double.parseDouble(freeChlorine))
                );

                measurement.setAlkalinity(
                        BigDecimal.valueOf(Double.parseDouble(alkalinity))
                );

                measurement.setCalciumHardness(
                        BigDecimal.valueOf(Double.parseDouble(calciumHardness))
                );

                measurement.setCyanuricAcid(
                        BigDecimal.valueOf(Double.parseDouble(cyanuricAcid))
                );

                boolean valuesValid = service.checkPoolValues(measurement);

                if (!valuesValid) {

                    service.openPoolIncidence(measurement);

                    JOptionPane.showMessageDialog(
                            this,
                            "The pool values are out of range.\n"
                                    + "A pool incidence has been opened.",
                            "Incidence opened",
                            JOptionPane.WARNING_MESSAGE
                    );
                }
            }
        });

        add(panel);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            SwimmingpoolFormWindow window = new SwimmingpoolFormWindow();
            window.setVisible(true);
        });
    }
}