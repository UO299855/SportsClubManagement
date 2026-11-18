package ips.clubmanagement.ui.member.data;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.DefaultTableCellRenderer;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Member;
import ips.clubmanagement.ui.component.VoucherBalanceTable;
import ips.clubmanagement.ui.component.DataTermsDialog;
import ips.clubmanagement.ui.contract.AbstractTerminalScreen;
import ips.clubmanagement.ui.member.MemberPanel;

public class MemberDataPanel extends AbstractTerminalScreen<Member> {

    private static final DateTimeFormatter RESERVATION_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private JPanel centerPanel;
    private final boolean memberView;
    private final JTextField name = new JTextField();
    private final JTextField nif = new JTextField();
    private final JTextField birthDate = new JTextField();
    private final JTextField iban = new JTextField();
    private final JCheckBox largeFamily = new JCheckBox("Familia numerosa");
    private final VoucherBalanceTable vouchers = new VoucherBalanceTable();
    private final DefaultTableModel receipts = createTableModel("Recibo", "Concepto", "Emisión", "Fecha valor", "Importe", "Estado");
    private final DefaultTableModel courses = createTableModel("Cursillo", "Inicio", "Fin", "Estado", "Posición en espera", "Periodo");
    private final DefaultTableModel reservations = createTableModel("Reserva", "Instalación", "Inicio", "Duración", "Participación");

    public MemberDataPanel(MemberPanel parent) {
        super(parent);
        this.memberView = true;
    }

    public MemberDataPanel() {
        super(null);
        this.memberView = false;
    }

    @Override
    public String getScreenTitle() {
        return "Mis datos";
    }

    @Override
    public JPanel getCenterPanel() {
        if (centerPanel != null) return centerPanel;

        centerPanel = new JPanel(new BorderLayout(10, 15));
        centerPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        JPanel data = new JPanel(new BorderLayout(10, 10));
        data.setBorder(BorderFactory.createTitledBorder(memberView ? "Mis datos" : "Datos"));
        JPanel fields = new JPanel(new GridLayout(0, 2, 10, 10));
        addField(fields, "Nombre:", name);
        addField(fields, "NIF:", nif);
        addField(fields, "Fecha de nacimiento:", birthDate);
        addField(fields, "IBAN:", iban);
        largeFamily.setEnabled(false);
        fields.add(largeFamily);
        data.add(fields, BorderLayout.CENTER);
        if (memberView) {
            JPanel dataActions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
            JButton request = new JButton("Solicitar modificación");
            request.setEnabled(false);
            request.setToolTipText("La solicitud de modificación aún no está disponible");
            dataActions.add(request);
            JButton terms = new JButton("Ver términos de uso de mis datos");
            terms.addActionListener(event -> DataTermsDialog.show(centerPanel));
            dataActions.add(terms);
            data.add(dataActions, BorderLayout.SOUTH);
        }
        centerPanel.add(data, BorderLayout.NORTH);

        JTabbedPane additionalData = new JTabbedPane();
        additionalData.setBorder(BorderFactory.createTitledBorder("Más información"));
        additionalData.addTab("Bonos", vouchers);
        additionalData.addTab("Pagos y recibos", new JScrollPane(new JTable(receipts)));
        JTable courseTable = new JTable(courses);
        courseTable.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                    boolean focused, int row, int column) {
                Component cell = super.getTableCellRendererComponent(table, value, selected, focused, row, column);
                LocalDate end = (LocalDate) table.getModel().getValueAt(table.convertRowIndexToModel(row), 2);
                if (!selected) cell.setForeground(end.isBefore(LocalDate.now()) ? Color.GRAY : table.getForeground());
                return cell;
            }
        });
        additionalData.addTab("Inscripciones", new JScrollPane(courseTable));
        additionalData.addTab("Reservas", new JScrollPane(new JTable(reservations)));
        centerPanel.add(additionalData, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton download = new JButton("Descargar datos");
        download.setEnabled(false);
        download.setToolTipText("La descarga de datos aún no está disponible");
        actions.add(download);
        centerPanel.add(actions, BorderLayout.SOUTH);
        return centerPanel;
    }

    private DefaultTableModel createTableModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private void addField(JPanel panel, String label, JTextField field) {
        field.setEditable(false);
        panel.add(new JLabel(label));
        panel.add(field);
    }

    @Override
    public void onShow(Member member) {
        getCenterPanel();
        name.setText(member == null ? "" : member.getName());
        nif.setText(member == null ? "" : member.getNif());
        birthDate.setText(member == null || member.getBirthDate() == null ? "" : member.getBirthDate().toString());
        iban.setText(member == null ? "" : member.getIban());
        largeFamily.setSelected(member != null && member.isLargeFamily());
        vouchers.clear();
        receipts.setRowCount(0);
        courses.setRowCount(0);
        reservations.setRowCount(0);
        if (member == null || member.getId() == null) return;

        int memberId = member.getId();
        loadData("bonos", () -> vouchers.setVouchers(
                Factories.service.createVoucherService().findMemberVoucherBalances(memberId)));
        loadData("recibos", () -> Factories.service.createReceiptService()
                .findReceipts(memberId, null, null, null).forEach(receipt ->
                        receipts.addRow(new Object[]{receipt.id(), receipt.concept(), receipt.emissionDate(),
                                receipt.valueDate(), receipt.amount(), receipt.status()})));
        loadData("inscripciones", () -> Factories.service.createCourseService()
                .findMemberCourseHistory(memberId).stream()
                .forEach(entry -> courses.addRow(new Object[]{entry.course().getName(),
                        entry.course().getStartDate(), entry.course().getEndDate(),
                        entry.active() ? "Inscrito" : entry.waitingPosition() != null ? "En lista de espera" : "Baja",
                        entry.waitingPosition(), entry.course().getEndDate().isBefore(LocalDate.now())
                                ? "Finalizado" : "Actual"})));
        loadData("reservas", () -> Factories.service.createReservationService()
                .findMemberReservationSummaries(memberId).forEach(reservation ->
                        reservations.addRow(new Object[]{reservation.id(), reservation.facilityName(),
                                reservation.start().format(RESERVATION_DATE), reservation.durationHours() + " h",
                                reservation.organizerMemberId() == null ? "Sin identificar"
                                        : reservation.organizedBy(memberId) ? "Organizador" : "Participante"})));
    }

    private void loadData(String description, Runnable load) {
        try {
            load.run();
        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(centerPanel, "No se han podido consultar " + description
                    + ".\n" + e.getMessage(), "Error al consultar datos", JOptionPane.ERROR_MESSAGE);
        }
    }
}
