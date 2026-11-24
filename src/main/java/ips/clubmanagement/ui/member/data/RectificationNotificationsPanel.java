package ips.clubmanagement.ui.member.data;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

import ips.clubmanagement.model.entity.Member;
import ips.clubmanagement.model.service.member.RectificationService;
import ips.clubmanagement.model.service.member.RectificationService.Resolution;
import ips.clubmanagement.ui.contract.AbstractTerminalScreen;
import ips.clubmanagement.ui.member.MemberPanel;

public class RectificationNotificationsPanel extends AbstractTerminalScreen<Member> {
    private final RectificationService service = new RectificationService();
    private JPanel panel;
    private JTable table;
    private JLabel unreadLabel;
    private Member member;
    private List<Resolution> resolutions = List.of();

    public RectificationNotificationsPanel(MemberPanel parent) {
        super(parent);
    }

    @Override
    public String getScreenTitle() {
        return "Notificaciones";
    }

    @Override
    public JPanel getCenterPanel() {
        if (panel != null) return panel;
        panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        unreadLabel = new JLabel();
        panel.add(unreadLabel, BorderLayout.NORTH);
        DefaultTableModel model = new DefaultTableModel(new String[]{"Solicitud", "Fecha de resolución", "Resultado", "Estado"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        table = new JTable(model);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(28);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton refresh = new JButton("Actualizar");
        refresh.addActionListener(event -> load());
        JButton open = new JButton("Ver notificación");
        open.addActionListener(event -> openSelected());
        actions.add(refresh);
        actions.add(open);
        panel.add(actions, BorderLayout.SOUTH);
        return panel;
    }

    @Override
    public void onShow(Member member) {
        this.member = member;
        getCenterPanel();
        load();
    }

    private void load() {
        DefaultTableModel model = (DefaultTableModel) table.getModel();
        model.setRowCount(0);
        resolutions = List.of();
        if (member == null || member.getId() == null) {
            unreadLabel.setText("Sin notificaciones");
            return;
        }
        try {
            resolutions = service.findResolutions(member.getId());
            long unread = resolutions.stream().filter(resolution -> !resolution.read()).count();
            unreadLabel.setText(unread + " notificaciones sin leer");
            for (Resolution resolution : resolutions) {
                model.addRow(new Object[]{resolution.id(), resolution.reviewedAt(),
                        resolution.status().equals("ACCEPTED") ? "Aceptada" : "Rechazada",
                        resolution.read() ? "Leída" : "Sin leer"});
            }
        } catch (RuntimeException e) {
            unreadLabel.setText("No se han podido cargar las notificaciones");
            JOptionPane.showMessageDialog(panel, e.getMessage(), "Error al consultar notificaciones", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void openSelected() {
        int row = table.getSelectedRow();
        if (row < 0 || member == null || member.getId() == null) return;
        Resolution resolution = resolutions.get(table.convertRowIndexToModel(row));
        StringBuilder message = new StringBuilder("Solicitud ").append(resolution.id())
                .append(" del ").append(resolution.requestedAt())
                .append(resolution.status().equals("ACCEPTED") ? "\nAceptada" : "\nRechazada");
        if (resolution.reason() != null) message.append("\nMotivo: ").append(resolution.reason());
        message.append("\n\nCambios solicitados:\n");
        for (var change : resolution.changes()) {
            message.append(RectificationService.FIELDS.getOrDefault(change.field(), change.field()))
                    .append(": ").append(change.original() == null ? "(vacío)" : change.original())
                    .append(" → ").append(change.proposed() == null ? "(vacío)" : change.proposed()).append('\n');
        }
        try {
            service.markResolutionRead(member.getId(), resolution.id());
            JTextArea text = new JTextArea(message.toString(), 12, 50);
            text.setEditable(false);
            text.setLineWrap(true);
            text.setWrapStyleWord(true);
            JOptionPane.showMessageDialog(panel, new JScrollPane(text), "Resolución de solicitud", JOptionPane.INFORMATION_MESSAGE);
            load();
        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(panel, e.getMessage(), "Error al abrir notificación", JOptionPane.ERROR_MESSAGE);
        }
    }
}
