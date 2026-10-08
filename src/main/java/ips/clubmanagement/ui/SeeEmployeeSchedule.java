package ips.clubmanagement.ui;

import ips.clubmanagement.ui.contract.AbstractReturnScreen;

import javax.swing.*;

public class SeeEmployeeSchedule extends AbstractReturnScreen {

    final static String SCREEN_NAME = "Ver disponibilidad de los empleados";



    public SeeEmployeeSchedule(AdminPanel adminPanel) {
        super(adminPanel);
    }

    @Override
    protected JPanel getCenterPanel() {
        return new JPanel();
    }

    @Override
    public String getScreenTitle() {
        return SCREEN_NAME;
    }
}