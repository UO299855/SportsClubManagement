package ips.clubmanagement.ui.member.data;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFileChooser;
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
import ips.clubmanagement.model.service.member.RectificationService;
import ips.clubmanagement.model.service.member.DataDeletionService;
import ips.clubmanagement.model.service.member.MemberDataExport;
import ips.clubmanagement.ui.component.VoucherBalanceTable;
import ips.clubmanagement.ui.component.DataTermsDialog;
import ips.clubmanagement.ui.contract.AbstractTerminalScreen;
import ips.clubmanagement.ui.member.MemberPanel;

public class MemberDataPanel extends AbstractTerminalScreen<Member> {

    private static final DateTimeFormatter RESERVATION_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private JPanel centerPanel;
    private Member currentMember;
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
        JPanel dataActions = new JPanel(new BorderLayout());
        JPanel leftActions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JPanel rightActions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        if (memberView) {
            JButton request = new JButton("Solicitar modificación");
            request.addActionListener(event -> requestModification());
            rightActions.add(request);
            JButton history = new JButton("Mis solicitudes");
            history.addActionListener(event -> showRequests());
            leftActions.add(history);
            JButton deletion = new JButton("Solicitar eliminación de mis datos");
            deletion.addActionListener(event -> requestDeletion());
            rightActions.add(deletion);
        }
        JButton terms = new JButton("Ver términos y condiciones");
        terms.addActionListener(event -> DataTermsDialog.show(centerPanel));
        leftActions.add(terms);
        dataActions.add(leftActions, BorderLayout.WEST);
        dataActions.add(rightActions, BorderLayout.EAST);
        data.add(dataActions, BorderLayout.SOUTH);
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
        download.addActionListener(event -> downloadData());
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
        if (member != null && member.getId() != null) {
            try {
                Integer id = member.getId();
                member = Factories.service.createMemberService().findAll().stream()
                        .filter(candidate -> id.equals(candidate.getId())).findFirst().orElse(member);
            } catch (RuntimeException e) {
                JOptionPane.showMessageDialog(centerPanel, e.getMessage(), "Error al consultar datos", JOptionPane.ERROR_MESSAGE);
            }
        }
        currentMember = member;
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

    private void requestDeletion() {
        if (currentMember == null || currentMember.getId() == null) return;
        if (JOptionPane.showConfirmDialog(centerPanel,
                "Si se acepta tu solicitud, tu cuenta se eliminará y no podrás volver a usarla.\n"
                + "Tus datos se anonimizarán. ¿Quieres enviar la solicitud?",
                "Solicitar eliminación de datos", JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE) != JOptionPane.YES_OPTION) return;
        try {
            new DataDeletionService().create(currentMember.getId());
            JOptionPane.showMessageDialog(centerPanel, "La solicitud se ha enviado al responsable de datos.");
        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(centerPanel, e.getMessage(), "Error al solicitar eliminación", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void requestModification() {
        if (currentMember == null || currentMember.getId() == null) return;
        JTextField newName = new JTextField(name.getText());
        JTextField newNif = new JTextField(nif.getText());
        JTextField newBirthDate = new JTextField(birthDate.getText());
        JTextField newIban = new JTextField(iban.getText());
        JCheckBox newLargeFamily = new JCheckBox("Familia numerosa", largeFamily.isSelected());
        JPanel form = new JPanel(new GridLayout(0, 2, 10, 10));
        form.add(new JLabel("Nombre:")); form.add(newName);
        form.add(new JLabel("NIF:")); form.add(newNif);
        form.add(new JLabel("Fecha de nacimiento (AAAA-MM-DD):")); form.add(newBirthDate);
        form.add(new JLabel("IBAN:")); form.add(newIban);
        form.add(new JLabel("Familia numerosa:")); form.add(newLargeFamily);
        if (JOptionPane.showConfirmDialog(centerPanel, form, "Solicitar modificación",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;
        Map<String, String> values = new LinkedHashMap<>();
        values.put("name", newName.getText()); values.put("nif", newNif.getText());
        values.put("birth_date", newBirthDate.getText()); values.put("iban", newIban.getText());
        values.put("large_family", Boolean.toString(newLargeFamily.isSelected()));
        try {
            new RectificationService().create(currentMember.getId(), values);
            JOptionPane.showMessageDialog(centerPanel, "La solicitud se ha enviado al responsable de datos.");
        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(centerPanel, e.getMessage(), "Error al solicitar modificación", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showRequests() {
        if (currentMember == null || currentMember.getId() == null) return;
        try {
            var requests = new RectificationService().findAll(currentMember.getId());
            StringBuilder text = new StringBuilder();
            for (var request : requests) {
                String status = switch (request.status()) {
                    case "ACCEPTED" -> "Aceptada";
                    case "REJECTED" -> "Rechazada";
                    default -> "Pendiente";
                };
                text.append("Solicitud ").append(request.id()).append(" · ").append(request.requestedAt())
                        .append(" · ").append(status).append('\n');
                if (request.reason() != null) text.append("Motivo: ").append(request.reason()).append('\n');
                for (var change : request.changes()) text.append("  ").append(RectificationService.FIELDS.get(change.field()))
                        .append(": ").append(change.proposed()).append('\n');
                text.append('\n');
            }
            javax.swing.JTextArea area = new javax.swing.JTextArea(text.isEmpty() ? "No hay solicitudes." : text.toString(), 15, 50);
            area.setEditable(false);
            JOptionPane.showMessageDialog(centerPanel, new JScrollPane(area), "Mis solicitudes", JOptionPane.INFORMATION_MESSAGE);
        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(centerPanel, e.getMessage(), "Error al consultar solicitudes", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void downloadData() {
        if (currentMember == null || currentMember.getId() == null) return;
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Guardar datos del socio");
        chooser.setSelectedFile(new java.io.File("datos-socio-" + currentMember.getId() + ".json"));
        if (chooser.showSaveDialog(centerPanel) != JFileChooser.APPROVE_OPTION) return;
        java.io.File file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".json")) file = new java.io.File(file.getPath() + ".json");
        if (file.exists() && JOptionPane.showConfirmDialog(centerPanel, "El archivo ya existe. ¿Deseas sustituirlo?",
                "Confirmar sustitución", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        try {
            new MemberDataExport().export(currentMember.getId(), file.toPath());
            JOptionPane.showMessageDialog(centerPanel, "Los datos se han guardado correctamente.");
        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(centerPanel, e.getMessage(), "Error al descargar datos", JOptionPane.ERROR_MESSAGE);
        }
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
