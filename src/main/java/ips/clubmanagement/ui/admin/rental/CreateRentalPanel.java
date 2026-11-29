package ips.clubmanagement.ui.admin.rental;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Facility;
import ips.clubmanagement.model.entity.rental.ExternalCustomer;
import ips.clubmanagement.model.service.facilty.FacilityService;
import ips.clubmanagement.model.service.rental.RentalService;
import ips.clubmanagement.ui.component.ThemeAwareDatePicker;
import ips.clubmanagement.ui.contract.AbstractTerminalScreen;
import ips.clubmanagement.ui.contract.HostPanel;
import ips.clubmanagement.ui.util.ComboUtil;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Comparator;

public class CreateRentalPanel extends AbstractTerminalScreen<Employee> {

    private static final String TITLE = "Nuevo alquiler";

    private final RentalService rentals = Factories.service.createRentalService();
    private final FacilityService facilities = Factories.service.createFacilityService();
    private final ManageRentalsPanel listPanel;

    private JPanel centerPanel;
    private JComboBox<CustomerOption> customerCombo;
    private JTextField nameField;
    private JTextField taxIdField;
    private JTextField emailField;
    private JTextField phoneField;
    private JComboBox<Facility> facilityCombo;
    private ThemeAwareDatePicker datePicker;
    private JLabel singleUseLabel;
    private JLabel basePriceLabel;
    private JLabel compensationLabel;
    private JLabel usageLabel;
    private JLabel depositLabel;
    private JLabel totalLabel;
    private JLabel affectedLabel;
    private JLabel blockersLabel;
    private JButton createButton;

    private Employee selectedEmployee;
    private RentalService.RentalPreview lastPreview;
    private boolean loading;

    public CreateRentalPanel(HostPanel<Employee> hostPanel, ManageRentalsPanel listPanel) {
        super(hostPanel);
        this.listPanel = listPanel;
    }

    @Override
    public String getScreenTitle() {
        return TITLE;
    }

    @Override
    public JPanel getCenterPanel() {
        if (centerPanel != null) {
            return centerPanel;
        }

        centerPanel = new JPanel(new BorderLayout(10, 10));
        centerPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        JLabel title = new JLabel("Nuevo alquiler a terceros");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 18f));
        centerPanel.add(title, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridLayout(1, 3, 15, 15));
        form.add(customerSection());
        form.add(facilitySection());
        form.add(economicSection());
        centerPanel.add(new JScrollPane(form), BorderLayout.CENTER);

        centerPanel.add(buildBottomBar(), BorderLayout.SOUTH);
        return centerPanel;
    }

    private JPanel customerSection() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createTitledBorder("Empresa / tercero"));
        GridBagConstraints gbc = gridConstraints();

        customerCombo = new JComboBox<>();
        ComboUtil.setComboBoxDisplay(customerCombo, CustomerOption::label);
        customerCombo.addActionListener(e -> updateCustomerFields());
        addRow(panel, gbc, 0, "Tercero:", customerCombo);

        nameField = new JTextField();
        taxIdField = new JTextField();
        emailField = new JTextField();
        phoneField = new JTextField();
        addRow(panel, gbc, 1, "Nombre:", nameField);
        addRow(panel, gbc, 2, "CIF:", taxIdField);
        addRow(panel, gbc, 3, "Email:", emailField);
        addRow(panel, gbc, 4, "Teléfono:", phoneField);

        DocumentListener listener = new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                updateCreateButton();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                updateCreateButton();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                updateCreateButton();
            }
        };
        nameField.getDocument().addDocumentListener(listener);
        taxIdField.getDocument().addDocumentListener(listener);
        emailField.getDocument().addDocumentListener(listener);
        phoneField.getDocument().addDocumentListener(listener);

        return panel;
    }

    private JPanel facilitySection() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createTitledBorder("Instalación"));
        GridBagConstraints gbc = gridConstraints();

        facilityCombo = new JComboBox<>();
        ComboUtil.setComboBoxDisplay(facilityCombo, Facility::getName);
        facilityCombo.addActionListener(e -> updatePreview());
        addRow(panel, gbc, 0, "Instalación:", facilityCombo);

        datePicker = new ThemeAwareDatePicker();
        datePicker.addDateChangeListener(event -> updatePreview());
        addRow(panel, gbc, 1, "Fecha:", datePicker);

        singleUseLabel = new JLabel("-");
        addRow(panel, gbc, 2, "Precio por uso:", singleUseLabel);

        return panel;
    }

    private JPanel economicSection() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createTitledBorder("Datos económicos"));
        GridBagConstraints gbc = gridConstraints();

        basePriceLabel = new JLabel("-");
        compensationLabel = new JLabel("-");
        usageLabel = new JLabel("-");
        depositLabel = new JLabel("-");
        totalLabel = new JLabel("-");
        affectedLabel = new JLabel("-");

        addRow(panel, gbc, 0, "Importe base:", basePriceLabel);
        addRow(panel, gbc, 1, "Compensación socios:", compensationLabel);
        addRow(panel, gbc, 2, "Importe de uso:", usageLabel);
        addRow(panel, gbc, 3, "Fianza:", depositLabel);
        addRow(panel, gbc, 4, "Total a cobrar ahora:", totalLabel);
        addRow(panel, gbc, 5, "Reservas afectadas:", affectedLabel);

        JLabel hint = new JLabel("<html><i>La fianza solo se cobra si la inspección es desfavorable.</i></html>");
        hint.setFont(hint.getFont().deriveFont(Font.PLAIN, 11f));
        addRow(panel, gbc, 6, "", hint);

        return panel;
    }

    private JPanel buildBottomBar() {
        JPanel bottom = new JPanel(new BorderLayout(10, 10));

        blockersLabel = new JLabel(" ");
        blockersLabel.setForeground(new Color(180, 0, 0));
        bottom.add(blockersLabel, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 6));
        JButton back = new JButton("Volver");
        back.addActionListener(e -> hostPanel.navigateTo(listPanel, null));
        buttons.add(back);

        createButton = new JButton("Crear");
        createButton.setEnabled(false);
        createButton.addActionListener(e -> createRental());
        buttons.add(createButton);

        bottom.add(buttons, BorderLayout.EAST);
        return bottom;
    }

    @Override
    public void onShow(Employee selected) {
        this.selectedEmployee = selected;
        this.lastPreview = null;
        getCenterPanel();

        loading = true;
        try {
            loadCustomers();
            loadFacilities();
            datePicker.setDate(nextWorkingDay());
        } finally {
            loading = false;
        }
        updateCustomerFields();
        updatePreview();
    }

    private void loadCustomers() {
        customerCombo.removeAllItems();
        customerCombo.addItem(CustomerOption.newCustomer());
        try {
            rentals.findAllExternalCustomers().stream()
                    .sorted(Comparator.comparing(ExternalCustomer::legalName,
                            String.CASE_INSENSITIVE_ORDER))
                    .forEach(customer -> customerCombo.addItem(new CustomerOption(customer,
                            customer.legalName() + " (" + customer.taxId() + ")")));
        } catch (RuntimeException exception) {
            showError(exception);
        }
        customerCombo.setSelectedIndex(0);
    }

    private void loadFacilities() {
        Facility previous = (Facility) facilityCombo.getSelectedItem();
        Integer previousId = previous == null ? null : previous.getId();

        facilityCombo.removeAllItems();
        try {
            facilities.getAllFacilities().stream()
                    .sorted(Comparator.comparing(Facility::getName, String.CASE_INSENSITIVE_ORDER))
                    .forEach(facilityCombo::addItem);
        } catch (RuntimeException exception) {
            showError(exception);
        }

        if (previousId != null) {
            for (int i = 0; i < facilityCombo.getItemCount(); i++) {
                if (previousId.equals(facilityCombo.getItemAt(i).getId())) {
                    facilityCombo.setSelectedIndex(i);
                    break;
                }
            }
        }
        if (facilityCombo.getSelectedIndex() < 0 && facilityCombo.getItemCount() > 0) {
            facilityCombo.setSelectedIndex(0);
        }
    }

    private LocalDate nextWorkingDay() {
        LocalDate date = LocalDate.now().plusDays(1);
        while (date.getDayOfWeek() == DayOfWeek.SUNDAY) {
            date = date.plusDays(1);
        }
        return date;
    }

    private void updateCustomerFields() {
        if (nameField == null || customerCombo == null) {
            return;
        }
        CustomerOption option = (CustomerOption) customerCombo.getSelectedItem();
        boolean isNew = option == null || option.isNew();

        nameField.setEnabled(isNew);
        taxIdField.setEnabled(isNew);
        emailField.setEnabled(isNew);
        phoneField.setEnabled(isNew);

        if (isNew) {
            nameField.setText("");
            taxIdField.setText("");
            emailField.setText("");
            phoneField.setText("");
        } else {
            ExternalCustomer customer = option.customer();
            nameField.setText(customer.legalName());
            taxIdField.setText(customer.taxId());
            emailField.setText(customer.contactEmail());
            phoneField.setText(customer.contactPhone());
        }
        updateCreateButton();
    }

    private void updatePreview() {
        if (loading || facilityCombo == null || datePicker == null) {
            return;
        }
        Facility facility = (Facility) facilityCombo.getSelectedItem();
        LocalDate date = datePicker.getDate();
        if (facility == null || date == null) {
            clearPreview();
            return;
        }
        try {
            RentalService.RentalPreview preview = rentals.previewRental(facility.getId(), date);
            lastPreview = preview;

            basePriceLabel.setText(RentalFormat.money(preview.dailyPrice()));
            singleUseLabel.setText(RentalFormat.money(preview.singleUsePrice()) + " por uso");
            compensationLabel.setText(RentalFormat.money(preview.compensationAmount())
                    + " (" + preview.compensatedUses() + " usos)");
            usageLabel.setText(RentalFormat.money(preview.usagePrice()));
            depositLabel.setText(RentalFormat.money(preview.depositAmount()));
            totalLabel.setText(RentalFormat.money(preview.usagePrice()));
            affectedLabel.setText(preview.affectedReservations() + " reserva(s), "
                    + preview.affectedParticipants() + " participante(s)");

            if (preview.blockingReasons().isEmpty()) {
                blockersLabel.setText(" ");
            } else {
                blockersLabel.setText("<html>" + String.join("<br>", preview.blockingReasons()) + "</html>");
            }
            updateCreateButton();
        } catch (RuntimeException exception) {
            clearPreview();
            showError(exception);
        }
    }

    private void clearPreview() {
        lastPreview = null;
        basePriceLabel.setText("-");
        singleUseLabel.setText("-");
        compensationLabel.setText("-");
        usageLabel.setText("-");
        depositLabel.setText("-");
        totalLabel.setText("-");
        affectedLabel.setText("-");
        blockersLabel.setText(" ");
        updateCreateButton();
    }

    private void updateCreateButton() {
        if (createButton == null) {
            return;
        }
        boolean canCreate = lastPreview != null && lastPreview.canCreate()
                && selectedEmployee != null && selectedEmployee.getId() != null;

        CustomerOption option = customerCombo == null
                ? null : (CustomerOption) customerCombo.getSelectedItem();
        if (option == null) {
            canCreate = false;
        } else if (option.isNew()) {
            canCreate = canCreate
                    && !nameField.getText().isBlank()
                    && !taxIdField.getText().isBlank()
                    && !emailField.getText().isBlank()
                    && !phoneField.getText().isBlank();
        }
        createButton.setEnabled(canCreate);
    }

    private void createRental() {
        if (lastPreview == null || !lastPreview.canCreate()) {
            showMessage("Revisa los datos del alquiler antes de continuar.");
            return;
        }
        if (selectedEmployee == null || selectedEmployee.getId() == null) {
            showMessage("No hay un administrador identificado.");
            return;
        }
        Facility facility = (Facility) facilityCombo.getSelectedItem();
        LocalDate date = datePicker.getDate();
        CustomerOption option = (CustomerOption) customerCombo.getSelectedItem();
        if (facility == null || date == null || option == null) {
            showMessage("Revisa los datos del alquiler antes de continuar.");
            return;
        }

        RentalService.RentalRequest request;
        if (option.isNew()) {
            request = new RentalService.RentalRequest(facility.getId(), date, null,
                    nameField.getText().trim(), taxIdField.getText().trim(),
                    emailField.getText().trim(), phoneField.getText().trim(),
                    selectedEmployee.getId());
        } else {
            request = new RentalService.RentalRequest(facility.getId(), date,
                    option.customer().id(), null, null, null, null,
                    selectedEmployee.getId());
        }

        try {
            rentals.createRental(request);
            JOptionPane.showMessageDialog(hostPanel.getParentWindow(),
                    "Alquiler creado correctamente.\n\n"
                            + "Importe de uso: " + RentalFormat.money(lastPreview.usagePrice()) + "\n"
                            + "Fianza: " + RentalFormat.money(lastPreview.depositAmount())
                            + " (solo se cobrará si la inspección es desfavorable).",
                    getScreenTitle(), JOptionPane.INFORMATION_MESSAGE);
            hostPanel.navigateTo(listPanel, null);
        } catch (RuntimeException exception) {
            showError(exception);
        }
    }

    private void addRow(JPanel panel, GridBagConstraints gbc, int row, String label,
                        java.awt.Component component) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0;
        gbc.fill = GridBagConstraints.NONE;
        panel.add(new JLabel(label), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        panel.add(component, gbc);
    }

    private GridBagConstraints gridConstraints() {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.anchor = GridBagConstraints.WEST;
        return gbc;
    }

    private void showError(RuntimeException exception) {
        String message = exception.getMessage() == null
                ? "No se ha podido realizar la operación." : exception.getMessage();
        JOptionPane.showMessageDialog(hostPanel.getParentWindow(), message,
                getScreenTitle(), JOptionPane.ERROR_MESSAGE);
    }

    private void showMessage(String message) {
        JOptionPane.showMessageDialog(hostPanel.getParentWindow(), message,
                getScreenTitle(), JOptionPane.WARNING_MESSAGE);
    }

    private record CustomerOption(ExternalCustomer customer, String label) {
        static CustomerOption newCustomer() {
            return new CustomerOption(null, "Nuevo tercero...");
        }

        boolean isNew() {
            return customer == null;
        }
    }
}
