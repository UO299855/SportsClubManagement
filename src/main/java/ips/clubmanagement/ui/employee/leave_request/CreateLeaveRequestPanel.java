
package ips.clubmanagement.ui.employee.leave_request;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.LeaveType;
import ips.clubmanagement.model.service.leave_request.CreateLeaveRequestResult;
import ips.clubmanagement.model.service.leave_request.LeaveRequestService;
import ips.clubmanagement.ui.contract.AbstractReturnScreen;
import ips.clubmanagement.ui.employee.EmployeePanel;
import ips.clubmanagement.ui.util.DateUtil;
import ips.clubmanagement.ui.util.GbcUtil;
import ips.clubmanagement.ui.util.LabelUtil;
import ips.clubmanagement.ui.util.PanelUtil;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

public class CreateLeaveRequestPanel extends AbstractReturnScreen {

    private static final String TITLE = "Solicitar ausencia";
    private static final String DATE_FORMAT_HINT = "dd/MM/yyyy";

    private static final String MESSAGE_INVALID_EMPLOYEE =
            "No se ha seleccionado un empleado válido.";
    private static final String MESSAGE_INVALID_DATES =
            "Introduce las fechas con el formato dd/MM/yyyy.";
    private static final String MESSAGE_INVALID_RANGE =
            "La fecha de fin no puede ser anterior a la fecha de inicio.";
    private static final String MESSAGE_INVALID_TYPE =
            "Selecciona un tipo de ausencia.";
    private static final String MESSAGE_CONFIRM =
            "¿Quieres enviar esta solicitud de ausencia?";
    private static final String MESSAGE_PENDING =
            "La solicitud se ha registrado y está pendiente de aprobación por el administrador.";
    private static final String MESSAGE_REJECTED =
            "La solicitud ha sido rechazada automáticamente por incumplir las reglas de negocio.";
    private static final String MESSAGE_ERROR =
            "No se ha podido crear la solicitud.";

    private final LeaveRequestService service;

    private JTextField txtStartDate;
    private JTextField txtEndDate;
    private JComboBox<LeaveType> cmbLeaveType;

    private Employee selectedEmployee;
    private JPanel centerPanel;

    public CreateLeaveRequestPanel(EmployeePanel employeePanel) {
        super(employeePanel);
        service = Factories.service.createLeaveRequestService();
    }

    @Override
    public String getScreenTitle() {
        return TITLE;
    }

    @Override
    protected JPanel getCenterPanel() {
        if (txtStartDate == null) {
            txtStartDate = new JTextField(12);
        }

        if (txtEndDate == null) {
            txtEndDate = new JTextField(12);
        }

        if (cmbLeaveType == null) {
            cmbLeaveType = new JComboBox<>(LeaveType.values());

            cmbLeaveType.setRenderer((list, value, index, isSelected, cellHasFocus) -> {
                JLabel label = new JLabel(getLeaveTypeLabel(value));

                if (isSelected) {
                    label.setOpaque(true);
                    label.setBackground(list.getSelectionBackground());
                    label.setForeground(list.getSelectionForeground());
                }

                return label;
            });
        }

        if (centerPanel != null) {
            return centerPanel;
        }

        centerPanel = new JPanel(new BorderLayout(10, 20));
        centerPanel.setBorder(
                BorderFactory.createEmptyBorder(20, 20, 20, 20)
        );

        JPanel form = new JPanel(new GridBagLayout());

        addFormRow(form, "Fecha de inicio:", txtStartDate, 0);
        addFormRow(form, "Fecha de fin:", txtEndDate, 1);
        addFormRow(form, "Tipo de ausencia:", cmbLeaveType, 2);

        JLabel dateHint = new JLabel(
                "Formato de fecha: " + DATE_FORMAT_HINT
        );
        LabelUtil.createStyledLabel(dateHint, 12, false);

        JPanel dateHintPanel = PanelUtil.panelBoxX();
        dateHintPanel.add(dateHint);

        JPanel content = PanelUtil.panelBoxY();
        content.add(form);
        content.add(dateHintPanel);

        JButton btnSubmit = new JButton("Enviar solicitud");
        btnSubmit.addActionListener(event -> createRequest());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER));
        buttons.add(btnSubmit);

        centerPanel.add(content, BorderLayout.NORTH);
        centerPanel.add(buttons, BorderLayout.SOUTH);

        resetForm();

        return centerPanel;
    }

    @Override
    public void onShow(Employee selectedEmployee) {
        this.selectedEmployee = selectedEmployee;
        resetForm();
    }

    private void addFormRow(
            JPanel panel,
            String labelText,
            Component component,
            int row) {

        JLabel label = new JLabel(labelText);
        LabelUtil.createStyledLabel(label, 14, false);
        label.setLabelFor(component);

        GridBagConstraints labelConstraints = GbcUtil.hSplit(0.3, row, 0);
        labelConstraints.fill = GridBagConstraints.HORIZONTAL;
        labelConstraints.insets = new Insets(8, 8, 8, 12);

        GridBagConstraints fieldConstraints = GbcUtil.hSplit(0.7, row, 1);
        fieldConstraints.fill = GridBagConstraints.HORIZONTAL;
        fieldConstraints.insets = new Insets(8, 8, 8, 8);

        panel.add(label, labelConstraints);
        panel.add(component, fieldConstraints);
    }

    private void createRequest() {
        if (selectedEmployee == null || selectedEmployee.getId() == null) {
            showError(MESSAGE_INVALID_EMPLOYEE);
            return;
        }

        LocalDate startDate;
        LocalDate endDate;

        try {
            startDate = LocalDate.parse(
                    txtStartDate.getText().trim(),
                    DateUtil.SPAIN_DATE
            );

            endDate = LocalDate.parse(
                    txtEndDate.getText().trim(),
                    DateUtil.SPAIN_DATE
            );
        } catch (DateTimeParseException | NullPointerException exception) {
            showError(MESSAGE_INVALID_DATES);
            return;
        }

        if (endDate.isBefore(startDate)) {
            showError(MESSAGE_INVALID_RANGE);
            return;
        }

        LeaveType type = (LeaveType) cmbLeaveType.getSelectedItem();

        if (type == null) {
            showError(MESSAGE_INVALID_TYPE);
            return;
        }

        int confirmation = JOptionPane.showConfirmDialog(
                this,
                MESSAGE_CONFIRM + "\n\n"
                        + "Inicio: " + startDate.format(DateUtil.SPAIN_DATE) + "\n"
                        + "Fin: " + endDate.format(DateUtil.SPAIN_DATE) + "\n"
                        + "Tipo: " + getLeaveTypeLabel(type),
                TITLE,
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE
        );

        if (confirmation != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            CreateLeaveRequestResult result = service.createRequest(
                    selectedEmployee.getId(),
                    startDate,
                    endDate,
                    type
            );

            String message;

            if ("REJECTED".equalsIgnoreCase(result.getStatus())) {
                message = MESSAGE_REJECTED;
            } else if ("PENDING".equalsIgnoreCase(result.getStatus())) {
                message = MESSAGE_PENDING;
            } else {
                showError(MESSAGE_ERROR);
                return;
            }

            JOptionPane.showMessageDialog(
                    this,
                    message + "\nReferencia: " + result.getRequestId(),
                    TITLE,
                    JOptionPane.INFORMATION_MESSAGE
            );

            resetForm();

        } catch (BusinessException exception) {
            showError(exception.getMessage());
        } catch (RuntimeException exception) {
            showError(MESSAGE_ERROR);
        }
    }

    private String getLeaveTypeLabel(LeaveType type) {
        if (type == null) {
            return "";
        }

        return switch (type) {
            case VACATION -> "Vacaciones";
            case PERSONAL_LEAVE -> "Permiso personal";
        };
    }

    private void resetForm() {
        if (txtStartDate == null || txtEndDate == null || cmbLeaveType == null) {
            return;
        }

        LocalDate today = LocalDate.now();

        txtStartDate.setText(today.format(DateUtil.SPAIN_DATE));
        txtEndDate.setText(today.format(DateUtil.SPAIN_DATE));
        cmbLeaveType.setSelectedIndex(0);
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(
                this,
                message,
                TITLE,
                JOptionPane.ERROR_MESSAGE
        );
    }
}