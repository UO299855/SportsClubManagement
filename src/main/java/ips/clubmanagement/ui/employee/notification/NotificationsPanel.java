package ips.clubmanagement.ui.employee.notification;

import ips.clubmanagement.db.tdg.notification.NotificationGateway.NotificationDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.service.notification.NotificationService;

import ips.clubmanagement.ui.contract.AbstractTerminalScreen;
import ips.clubmanagement.ui.employee.EmployeePanel;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.text.SimpleDateFormat;
import java.util.List;

public class NotificationsPanel extends AbstractTerminalScreen<Employee> {

    private final NotificationService service;

    private Employee selectedEmployee;
    private List<NotificationDto> notifications = List.of();

    private JTable table;
    private DefaultTableModel tableModel;
    private JCheckBox chkOnlyUnread;
    private JLabel lblInfo;
    private JButton btnMarkRead;

    public NotificationsPanel(EmployeePanel parent) {
        super(parent);
        service = Factories.service.createNotificationService();
    }

    @Override
    public String getScreenTitle() {
        return "Notificaciones";
    }

    @Override
    public JPanel getCenterPanel() {

        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(
                BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // Cabecera
        JLabel title = new JLabel("Mis notificaciones");
        title.setFont(new Font("SansSerif", Font.BOLD, 20));

        lblInfo = new JLabel("Sin notificaciones");

        JPanel header = new JPanel(new BorderLayout());
        header.add(title, BorderLayout.WEST);
        header.add(lblInfo, BorderLayout.EAST);

        // Filtros
        chkOnlyUnread = new JCheckBox("Solo no leídas");
        chkOnlyUnread.addActionListener(e -> showNotifications());

        JButton btnRefresh = new JButton("Actualizar");
        btnRefresh.addActionListener(e -> loadNotifications());

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT));
        filters.add(chkOnlyUnread);
        filters.add(btnRefresh);

        JPanel top = new JPanel(new BorderLayout());
        top.add(header, BorderLayout.NORTH);
        top.add(filters, BorderLayout.SOUTH);

        // Tabla
        String[] columns = {
                "ID", "Fecha", "Incidencia", "Evento",
                "Autor", "Mensaje", "Estado"
        };

        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        table = new JTable(tableModel);
        table.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);
        table.setRowHeight(30);
        table.setFillsViewportHeight(true);

        table.getColumnModel().getColumn(0)
                .setPreferredWidth(45);
        table.getColumnModel().getColumn(1)
                .setPreferredWidth(130);
        table.getColumnModel().getColumn(2)
                .setPreferredWidth(80);
        table.getColumnModel().getColumn(3)
                .setPreferredWidth(110);
        table.getColumnModel().getColumn(4)
                .setPreferredWidth(110);
        table.getColumnModel().getColumn(5)
                .setPreferredWidth(350);
        table.getColumnModel().getColumn(6)
                .setPreferredWidth(80);

        // Botones
        btnMarkRead = new JButton("Marcar como leída");
        btnMarkRead.setEnabled(false);
        btnMarkRead.addActionListener(e -> markSelectedAsRead());

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                btnMarkRead.setEnabled(
                        getSelectedNotificationId() != null
                );
            }
        });

        JPanel buttons = new JPanel(
                new FlowLayout(FlowLayout.RIGHT));
        buttons.add(btnMarkRead);

        panel.add(top, BorderLayout.NORTH);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        panel.add(buttons, BorderLayout.SOUTH);

        return panel;
    }

    @Override
    public void onShow(Employee employee) {
        this.selectedEmployee = employee;
        loadNotifications();
    }

    // Cargar notificaciones
    private void loadNotifications() {

        if (selectedEmployee == null ||
                selectedEmployee.getId() == null) {
            notifications = List.of();
            showNotifications();
            return;
        }

        try {
            int employeeId = selectedEmployee.getId();

            notifications = service.findNotifications(employeeId);

            int unread = service.countUnreadNotifications(employeeId);

            lblInfo.setText(
                    unread + " notificaciones sin leer");

            showNotifications();

        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(
                    hostPanel.getParentWindow(),
                    "Error al cargar las notificaciones:\n"
                            + e.getMessage(),
                    "Error",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    // Mostrar notificaciones según el filtro
    private void showNotifications() {

        tableModel.setRowCount(0);

        SimpleDateFormat format =
                new SimpleDateFormat("dd/MM/yyyy HH:mm");

        for (NotificationDto n : notifications) {

            boolean unread = n.readAt() == null;

            if (chkOnlyUnread.isSelected() && !unread) {
                continue;
            }

            String date = n.createdAt() == null
                    ? ""
                    : format.format(n.createdAt());

            String actor = n.actorName() == null
                    ? "Sistema"
                    : n.actorName();

            tableModel.addRow(new Object[]{
                    n.id(),
                    date,
                    "#" + n.incidentId(),
                    translateType(n.type()),
                    actor,
                    n.message(),
                    unread ? "Sin leer" : "Leída"
            });
        }

        btnMarkRead.setEnabled(false);
    }

    // Obtener ID seleccionado
    private Integer getSelectedNotificationId() {

        int row = table.getSelectedRow();

        if (row < 0) {
            return null;
        }

        int modelRow = table.convertRowIndexToModel(row);

        return (Integer) tableModel.getValueAt(modelRow, 0);
    }

    // Marcar como leída
    private void markSelectedAsRead() {

        Integer notificationId = getSelectedNotificationId();

        if (notificationId == null ||
                selectedEmployee == null) {
            return;
        }

        try {
            boolean updated = service.markNotificationAsRead(
                    notificationId,
                    selectedEmployee.getId()
            );

            if (!updated) {
                JOptionPane.showMessageDialog(
                        hostPanel.getParentWindow(),
                        "La notificación ya estaba leída "
                                + "o no está disponible."
                );
            }

            loadNotifications();

        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(
                    hostPanel.getParentWindow(),
                    "No se pudo marcar como leída:\n"
                            + e.getMessage(),
                    "Error",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    // Traducir los tipos de notificación
    private String translateType(String type) {

        if (type == null) {
            return "Otro";
        }

        return switch (type) {
            case "COMMENT" -> "Comentario";
            case "STATUS_CHANGE" -> "Cambio de estado";
            case "REASSIGNMENT" -> "Reasignación";
            case "ASSIGNMENT" -> "Asignación";
            case "DETAIL_REQUEST" -> "Solicitud de detalles";
            default -> type;
        };
    }
}
