package ips.clubmanagement.ui.member.map;

import ips.clubmanagement.model.entity.Facility;
import ips.clubmanagement.ui.util.PanelUtil;

import javax.swing.*;
import java.awt.*;
import java.util.function.Consumer;

class FacilitySidePanel extends JPanel {

    private final JLabel facilityNameLabel = new JLabel();
    private final JLabel facilityCapacityLabel = new JLabel();
    private Facility selectedFacility;

    public FacilitySidePanel(Consumer<Facility> showInMap) {
        setLayout(new BorderLayout());
        add(getPanelNorth(), BorderLayout.NORTH);
        add(getInfoPanel(), BorderLayout.CENTER);
        add(getPanelSouth(showInMap), BorderLayout.SOUTH);
        setVisible(false);
    }

    private JPanel getPanelNorth() {
        JPanel panel = new JPanel(new BorderLayout());
        JButton closeButton = new JButton("X");
        closeButton.addActionListener((e) -> setVisible(false));
        panel.add(closeButton,BorderLayout.WEST);
        return panel;
    }

    private JPanel getInfoPanel() {
        JPanel panel = PanelUtil.panelBoxY();
        panel.add(facilityNameLabel);
        panel.add(facilityCapacityLabel);
        return panel;
    }

    private JPanel getPanelSouth(Consumer<Facility> showInMap) {
        JPanel panel = new JPanel();
        JButton showInMapButton = new JButton("Mostrar en el mapa");
        showInMapButton.addActionListener(e -> showInMap.accept(this.selectedFacility));
        panel.add(showInMapButton);
        return panel;
    }

    void showInfo(Facility facility) {
        this.selectedFacility = facility;
        facilityNameLabel.setText(selectedFacility.getName());
        facilityCapacityLabel.setText(String.format(
                "Aforo: %d personas", facility.getCapacity()
        ));
        setVisible(true);
    }

    Facility getSelectedFacility() {
        return this.selectedFacility;
    }

}
