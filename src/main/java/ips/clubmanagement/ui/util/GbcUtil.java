package ips.clubmanagement.ui.util;

import java.awt.*;

public class GbcUtil {

    public static GridBagConstraints hSplit(double weight, int row, int col) {
        GridBagConstraints gbc = new GridBagConstraints();
        // Make components stretch to fill both vertically and horizontally
        gbc.fill = GridBagConstraints.BOTH;
        gbc.gridy = row; // Same row
        gbc.gridx = col; // Same column
        gbc.weighty = 1.0; // Fill vertical space
        gbc.weightx = weight;
        return gbc;
    }

    public static GridBagConstraints vSplit(double weight, int row, int col) {
        GridBagConstraints gbc = new GridBagConstraints();
        // Make components stretch to fill both vertically and horizontally
        gbc.fill = GridBagConstraints.BOTH;
        gbc.gridy = row; // Same row
        gbc.gridx = col; // Same column
        gbc.weighty = weight; // Fill vertical space
        gbc.weightx = 1.0;
        return gbc;
    }
}
