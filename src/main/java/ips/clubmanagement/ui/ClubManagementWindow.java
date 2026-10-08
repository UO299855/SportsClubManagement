package ips.clubmanagement.ui;

import ips.clubmanagement.model.service.ServiceFactory;

import javax.swing.*;
import java.awt.*;

public class ClubManagementWindow extends JFrame {

    private final JPanel mainPanel;
    private ServiceFactory factory;

    public ClubManagementWindow() {
        this.setMinimumSize(new Dimension(500,200));
        this.setLocationRelativeTo(null);
        this.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        this.setTitle("Gestión de instalaciones deportivas");

        mainPanel = new JPanel(new CardLayout());
        this.add(mainPanel);
        mainPanel.add(getLoginPanel(), "LOGIN");
    }

    private JPanel getLoginPanel() {
        JPanel loginPanel = new JPanel();
        return loginPanel;
    }
    //TODO esta clase deberia implementar parentScreen?


}
