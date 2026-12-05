package clubmanagement.ui;

import clubmanagement.model.entity.Employee;
import clubmanagement.model.service.employee.EmployeeService;
import clubmanagement.ui.admin.AdminPanel;
import clubmanagement.ui.contract.AbstractAppWindow;

import clubmanagement.ui.contract.AbstractSectionPanel;
import clubmanagement.ui.employee.EmployeePanel;
import clubmanagement.ui.util.ComboUtil;
import clubmanagement.factory.Factories;

import javax.swing.*;
import java.text.Collator;
import java.util.List;
import java.util.Locale;


public class ClubManagementWindow extends AbstractAppWindow<Employee> {

    private final static EmployeeService employeeService = Factories.service.createEmployeeService();
    private JComboBox<Employee> employeeCombo;

    @Override
    protected List<AbstractSectionPanel<Employee>> getSectionPanels() {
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
        return employeeCombo;
    }

    @Override
    protected String screenToShowFromSelected(Employee selectedEmployee) {
        return switch (selectedEmployee.getRole()) {
            case ADMIN -> AdminPanel.SCREEN_NAME;
            case EMPLOYEE, TRAINER, DATA_MANAGER -> EmployeePanel.SCREEN_NAME;
        };
    }

    @Override
    protected List<Employee> computeLoginComboValues() {
        Collator collator = Collator.getInstance(Locale.forLanguageTag("es-ES"));
       return employeeService
           .findAllEmployees()
           .stream()
           .sorted((a, b) -> {
               int byRole = a.getRole().compareTo(b.getRole());
               return byRole != 0 ? byRole : collator.compare(a.getName(), b.getName());
           })
           .toList();
    }

}
