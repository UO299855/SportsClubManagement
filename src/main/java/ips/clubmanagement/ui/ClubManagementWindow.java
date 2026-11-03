package ips.clubmanagement.ui;

import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.service.employee.EmployeeService;
import ips.clubmanagement.ui.admin.AdminPanel;
import ips.clubmanagement.ui.contract.AbstractReturnScreen;
import ips.clubmanagement.ui.contract.ChildScreen;
import ips.clubmanagement.ui.contract.ParentScreen;
import ips.clubmanagement.ui.employee.EmployeePanel;
import ips.clubmanagement.ui.member.MemberPanel;
import ips.clubmanagement.ui.util.ComboUtil;
import ips.clubmanagement.ui.util.PanelUtil;
import ips.clubmanagement.factory.Factories;

import javax.swing.*;
import java.awt.*;
import java.text.Collator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;


public class ClubManagementWindow extends AbstractAppWindow<Employee> {

    private final static EmployeeService employeeService = Factories.service.createEmployeeService();
    private JComboBox<Employee> employeeCombo;

    @Override
    protected List<AbstractReturnScreen<Employee>> getScreens() {
        return List.of(
                new AdminPanel(this),
                new EmployeePanel(this)
        );
    }

    @Override
    protected JComboBox<Employee> getLoginCombo() {
        if(this.employeeCombo != null) return this.employeeCombo;
        this.employeeCombo = new JComboBox<>();
        ComboUtil.setComboBoxDisplay(employeeCombo, (employee ->
                String.format("%s (%s)", employee.getName(), employee.getRole().name)
        ));
        employeeCombo.addActionListener((event) -> {
            getLoginButton().setEnabled(true);
        });
        return employeeCombo;
    }

    @Override
    protected String screenToShowFromSelected(Employee selectedEmployee) {
        return switch (selectedEmployee.getRole()) {
            case ADMIN -> AdminPanel.SCREEN_NAME;
            case EMPLOYEE, TRAINER -> EmployeePanel.SCREEN_NAME;
        };
    }

    @Override
    protected List<Employee> computeLoginComboValues() {
        Collator collator = Collator.getInstance(Locale.forLanguageTag("es-ES"));
       return this.employeeService
           .findAllEmployees()
           .stream()
           .sorted((a, b) -> {
               int byRole = a.getRole().compareTo(b.getRole());
               return byRole != 0 ? byRole : collator.compare(a.getName(), b.getName());
           })
           .toList();
    }

}
