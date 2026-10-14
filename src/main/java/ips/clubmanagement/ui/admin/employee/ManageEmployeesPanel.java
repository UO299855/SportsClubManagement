package ips.clubmanagement.ui.admin.employee;

import ips.clubmanagement.ui.admin.AdminPanel;
import ips.clubmanagement.ui.contract.AbstractIntermediateScreen;
import ips.clubmanagement.ui.contract.ChildScreen;

import javax.swing.*;
import java.awt.*;
import java.util.List;

public class ManageEmployeesPanel extends AbstractIntermediateScreen {

    public static final String SCREEN_NAME = "Gestionar empleados";
    private List<ChildScreen> menuScreens;

    public ManageEmployeesPanel(AdminPanel adminPanel) {
        super(adminPanel);
    }

    @Override
    protected List<ChildScreen> getMenuScreens() {
        if (menuScreens == null) {
            menuScreens = List.of(new AddEmployeePanel(this));
        }
        return menuScreens;
    }

    @Override
    protected JPanel createMenuButtonsPanel() {
        JPanel buttonsPanel = super.createMenuButtonsPanel();
        buttonsPanel.add(createPendingButton("Gestionar empleado"));
        buttonsPanel.add(createPendingButton("Eliminar empleado"));
        return buttonsPanel;
    }

    private JButton createPendingButton(String title) {
        JButton button = new JButton(title);
        button.setMargin(new Insets(10, 20, 10, 20));
        button.setEnabled(false);
        button.setToolTipText("Pendiente de implementar");
        return button;
    }

    @Override
    public String getScreenTitle() {
        return SCREEN_NAME;
    }
}
