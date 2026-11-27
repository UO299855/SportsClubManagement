package ips.clubmanagement.ui.admin.rental;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Facility;
import ips.clubmanagement.model.entity.rental.FacilityRental;
import ips.clubmanagement.model.entity.rental.RentalStatus;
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
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

public class ManageRentalsPanel extends AbstractTerminalScreen<Employee> {

    private static final String TITLE = "Consultar alquileres";

    private final RentalService rentals = Factories.service.createRentalService();
    private final FacilityService facilities = Factories.service.createFacilityService();

    private JPanel centerPanel;
    private JComboBox<Facility> facilityFilter;
    private ThemeAwareDatePicker dateFilter;
    private JComboBox<StatusOption> statusFilter;
    private DefaultTableModel tableModel;
    private JLabel summaryLabel;
    private boolean loadingFilters;

    public ManageRentalsPanel(HostPanel<Employee> parent) {
        super(parent);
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

        centerPanel.add(buildTopBar(), BorderLayout.NORTH);
        centerPanel.add(buildTable(), BorderLayout.CENTER);
        centerPanel.add(buildBottomBar(), BorderLayout.SOUTH);

        return centerPanel;
    }

    private JPanel buildTopBar() {
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));

        filters.add(new JLabel("Instalación:"));

        facilityFilter = new JComboBox<>();
        ComboUtil.setComboBoxDisplay(facilityFilter, Facility::getName);
        facilityFilter.addActionListener(e -> loadRentals());
        filters.add(facilityFilter);

        filters.add(new JLabel("Fecha:"));

        dateFilter = new ThemeAwareDatePicker();
        dateFilter.addDateChangeListener(event -> loadRentals());
        filters.add(dateFilter);

        filters.add(new JLabel("Estado:"));

        statusFilter = new JComboBox<>(new StatusOption[]{
                new StatusOption(null, "Todos"),
                new StatusOption(RentalStatus.CONFIRMED, RentalStatus.CONFIRMED.label),
                new StatusOption(RentalStatus.PENDING_INSPECTION,
                        RentalStatus.PENDING_INSPECTION.label),
                new StatusOption(RentalStatus.COMPLETED, RentalStatus.COMPLETED.label),
                new StatusOption(RentalStatus.CANCELLED, RentalStatus.CANCELLED.label)
        });
        statusFilter.addActionListener(e -> loadRentals());
        filters.add(statusFilter);

        JButton refresh = new JButton("Actualizar");
        refresh.addActionListener(e -> loadRentals());
        filters.add(refresh);

        JButton clear = new JButton("Limpiar filtros");
        clear.addActionListener(e -> clearFilters());
        filters.add(clear);

        return filters;
    }

    private JScrollPane buildTable() {
        String[] columns = {
                "Nº",
                "Empresa / tercero",
                "Instalación",
                "Fecha",
                "Importe",
                "Fianza",
                "Estado"
        };

        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        JTable table = new JTable(tableModel);
        table.setRowHeight(24);
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);

        return new JScrollPane(table);
    }

    private JPanel buildBottomBar() {
        JPanel bottom = new JPanel(new BorderLayout(10, 10));

        summaryLabel = new JLabel(" ");
        bottom.add(summaryLabel, BorderLayout.WEST);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 6));

        JButton back = new JButton("Volver");
        back.addActionListener(e -> hostPanel.backToParent());
        buttons.add(back);

        bottom.add(buttons, BorderLayout.EAST);

        return bottom;
    }

    @Override
    public void onShow(Employee selected) {
        getCenterPanel();
        loadFacilities();
        loadRentals();
    }

    public void refresh() {
        loadRentals();
    }

    private void loadFacilities() {
        Facility previous = (Facility) facilityFilter.getSelectedItem();
        Integer previousId = previous == null ? null : previous.getId();

        loadingFilters = true;

        try {
            facilityFilter.removeAllItems();

            Facility all = new Facility();
            all.setName("Todas las instalaciones");
            facilityFilter.addItem(all);

            facilities.getAllFacilities().stream()
                    .sorted(Comparator.comparing(
                            Facility::getName,
                            String.CASE_INSENSITIVE_ORDER))
                    .forEach(facilityFilter::addItem);

            if (previousId != null) {
                for (int i = 0; i < facilityFilter.getItemCount(); i++) {
                    Facility facility = facilityFilter.getItemAt(i);
                    if (previousId.equals(facility.getId())) {
                        facilityFilter.setSelectedIndex(i);
                        break;
                    }
                }
            }

            if (facilityFilter.getSelectedIndex() < 0) {
                facilityFilter.setSelectedIndex(0);
            }

        } catch (RuntimeException exception) {
            showError(exception);
        } finally {
            loadingFilters = false;
        }
    }

    private void loadRentals() {
        if (loadingFilters || tableModel == null) {
            return;
        }

        try {
            Facility facility = (Facility) facilityFilter.getSelectedItem();
            Integer facilityId = facility == null ? null : facility.getId();

            LocalDate date = dateFilter.getDate();

            StatusOption option = (StatusOption) statusFilter.getSelectedItem();
            RentalStatus status = option == null ? null : option.status();

            List<FacilityRental> list =
                    rentals.findRentals(facilityId, date, status);

            tableModel.setRowCount(0);

            for (FacilityRental rental : list) {
                tableModel.addRow(new Object[]{
                        rental.id(),
                        rental.externalCustomerName(),
                        rental.facilityName(),
                        RentalFormat.date(rental.start()),
                        RentalFormat.money(rental.usagePrice()),
                        RentalFormat.money(rental.depositAmount())
                                + " (" + RentalFormat.deposit(rental.depositStatus()) + ")",
                        RentalFormat.status(rental.status())
                });
            }

            summaryLabel.setText(list.size() + " alquiler(es)");

        } catch (RuntimeException exception) {
            tableModel.setRowCount(0);
            summaryLabel.setText("No se han podido cargar los alquileres.");
            showError(exception);
        }
    }

    private void clearFilters() {
        loadingFilters = true;

        try {
            facilityFilter.setSelectedIndex(0);
            dateFilter.setDate(null);
            statusFilter.setSelectedIndex(0);
        } finally {
            loadingFilters = false;
        }

        loadRentals();
    }

    private void showError(RuntimeException exception) {
        JOptionPane.showMessageDialog(
                hostPanel.getParentWindow(),
                "No se ha podido realizar la operación.\n" + exception.getMessage(),
                TITLE,
                JOptionPane.ERROR_MESSAGE
        );
    }

    private record StatusOption(RentalStatus status, String label) {

        @Override
        public String toString() {
            return label;
        }
    }
}