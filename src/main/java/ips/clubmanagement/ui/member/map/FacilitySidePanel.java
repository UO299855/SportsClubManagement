package ips.clubmanagement.ui.member.map;

import ips.clubmanagement.model.entity.Facility;

import javax.swing.*;
import java.awt.*;
import java.util.function.Consumer;

class FacilitySidePanel extends JPanel {

    private final JLabel facilityNameLabel = new JLabel();
    private Facility selectedFacility;

    public FacilitySidePanel(Consumer<Facility> showInMap) {
        setLayout(new BorderLayout());
        add(getPanelNorth(), BorderLayout.NORTH);
        add(getPanelCenter(showInMap), BorderLayout.CENTER);
        setVisible(false);
    }

    private JPanel getPanelNorth() {
        JPanel panel = new JPanel(new BorderLayout());
        JButton closeButton = new JButton("X");
        closeButton.addActionListener((e) -> setVisible(false));
        panel.add(closeButton,BorderLayout.WEST);
        panel.add(facilityNameLabel, BorderLayout.CENTER);
        return panel;
    }

    private JPanel getPanelCenter(Consumer<Facility> showInMap) {
        JPanel panel = new JPanel();
        JButton showInMapButton = new JButton("Mostrar en el mapa");
        showInMapButton.addActionListener(e -> showInMap.accept(this.selectedFacility));
        panel.add(showInMapButton);
        return panel;
    }

    void showInfo(Facility facility) {
        this.selectedFacility = facility;
        facilityNameLabel.setText(selectedFacility.getName());

        setVisible(true);
    }

}
