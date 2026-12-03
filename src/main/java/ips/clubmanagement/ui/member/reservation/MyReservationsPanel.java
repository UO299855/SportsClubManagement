package ips.clubmanagement.ui.member.reservation;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.Timer;
import javax.swing.table.DefaultTableModel;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Member;
import ips.clubmanagement.model.service.reservation.ReservationService;
import ips.clubmanagement.model.service.reservation.ReservationService.MemberReservationSummary;
import ips.clubmanagement.model.service.reservation.ReservationService.CancellationOverview;
import ips.clubmanagement.model.service.reservation.ReservationService.CancellationResult;
import ips.clubmanagement.model.service.reservation.ReservationService.CancellationStatus;
import ips.clubmanagement.ui.contract.AbstractTerminalScreen;
import ips.clubmanagement.ui.member.MemberPanel;

public class MyReservationsPanel extends AbstractTerminalScreen<Member> {

    private static final String TITLE = "Mis reservas";
    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("HH:mm");

    private final ReservationService service =
            Factories.service.createReservationService();

    private Member member;
    private JPanel mainPanel;
    private JLabel memberLabel;
    private JLabel summaryLabel;
    private JLabel cancellationLabel;
    private JButton cancelButton;
    private JComboBox<String> roleFilter;
    private JComboBox<String> dateFilter;
    private DefaultTableModel model;
    private JTable table;
    private JTextArea details;

    private List<MemberReservationSummary> reservations = List.of();
    private List<MemberReservationSummary> displayed = List.of();
    private static final CancellationOverview EMPTY_OVERVIEW =
            new CancellationOverview(java.util.Set.of(), java.util.Set.of(), null);
    private CancellationOverview cancellationOverview = EMPTY_OVERVIEW;
    private final Timer statusTimer = new Timer(0, event -> refreshSelection());

    public MyReservationsPanel(MemberPanel parent) {
        super(parent);
        statusTimer.setRepeats(false);
    }

    @Override
    public String getScreenTitle() {
        return TITLE;
    }

    @Override
    public boolean isAvailable(Member selected) {
        return selected != null && selected.getId() != null;
    }

    @Override
    public JPanel getCenterPanel() {
        if (mainPanel != null) {
            return mainPanel;
        }

        mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(15, 18, 15, 18));

        JPanel top = new JPanel(new BorderLayout(5, 8));
        memberLabel = new JLabel("Socio: -");
        memberLabel.setFont(memberLabel.getFont().deriveFont(Font.BOLD, 15f));
        top.add(memberLabel, BorderLayout.NORTH);

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));

        filters.add(new JLabel("Tipo de participación:"));
        roleFilter = new JComboBox<>(new String[] {
                "Todas", "Organizadas por mí", "Me incluyeron",
                "Organizador no registrado"
        });
        roleFilter.addActionListener(e -> applyFilters());
        filters.add(roleFilter);

        filters.add(new JLabel("Estado:"));
        dateFilter = new JComboBox<>(new String[] {
                "Todas", "Próximas", "En curso", "Finalizadas"
        });
        dateFilter.addActionListener(e -> applyFilters());
        filters.add(dateFilter);

        JButton refresh = new JButton("Actualizar");
        refresh.addActionListener(e -> loadReservations());
        filters.add(refresh);
        top.add(filters, BorderLayout.CENTER);

        summaryLabel = new JLabel("Selecciona un socio para ver sus reservas.");
        cancellationLabel = new JLabel(" ");
        JPanel counters = new JPanel(new java.awt.GridLayout(2, 1, 0, 3));
        counters.add(summaryLabel);
        counters.add(cancellationLabel);
        top.add(counters, BorderLayout.SOUTH);
        mainPanel.add(top, BorderLayout.NORTH);

        model = new DefaultTableModel(new Object[] {
                "#", "Instalación", "Tipo", "Fecha", "Hora",
                "Duración", "Mi papel", "Estado", "Participantes", "Cancelación"
        }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
            @Override
            public Class<?> getColumnClass(int column) {
                return switch (column) {
                    case 0, 8 -> Integer.class;
                    default -> String.class;
                };
            }
        };

        table = new JTable(model);
        table.setRowHeight(27);
        table.setFillsViewportHeight(true);
        table.setAutoCreateRowSorter(true);
        table.getTableHeader().setReorderingAllowed(false);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                showDetails();
            }
        });
        table.getColumnModel().getColumn(1).setPreferredWidth(170);
        table.getColumnModel().getColumn(9).setPreferredWidth(150);

        details = new JTextArea(7, 20);
        details.setEditable(false);
        details.setLineWrap(true);
        details.setWrapStyleWord(true);
        details.setFont(details.getFont().deriveFont(13f));
        details.setBorder(BorderFactory.createEmptyBorder(9, 10, 9, 10));
        details.setText("Selecciona una reserva para ver los participantes.");

        JSplitPane split = new JSplitPane(
                JSplitPane.VERTICAL_SPLIT,
                new JScrollPane(table),
                new JScrollPane(details)
        );
        split.setResizeWeight(0.72);
        split.setBorder(BorderFactory.createEmptyBorder());
        mainPanel.add(split, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        cancelButton = new JButton("Cancelar mi participación");
        cancelButton.setEnabled(false);
        cancelButton.addActionListener(e -> requestCancellation());
        actions.add(cancelButton);
        mainPanel.add(actions, BorderLayout.SOUTH);

        return mainPanel;
    }

    @Override
    public void onShow(Member selected) {
        getCenterPanel();
        member = selected;
        memberLabel.setText(selected == null
                ? "Socio: -"
                : "Socio: " + selected.getName() + " (#" + selected.getId() + ")");
        loadReservations();
    }

    @Override
    public void onLeave() {
        statusTimer.stop();
        member = null;
    }

    private void refreshSelection() {
        int row = table.getSelectedRow();
        int id = row < 0 ? -1 : displayed.get(table.convertRowIndexToModel(row)).id();
        loadReservations();
        for (int index = 0; index < displayed.size(); index++) {
            if (displayed.get(index).id() == id) {
                int viewRow = table.convertRowIndexToView(index);
                table.setRowSelectionInterval(viewRow, viewRow);
                break;
            }
        }
    }

    private void scheduleStatusRefresh(LocalDateTime now) {
        LocalDateTime next = cancellationOverview.isBlocked(now) ? cancellationOverview.blockedUntil() : null;
        for (var reservation : reservations) {
            for (var change : List.of(CancellationStatus.deadline(reservation.start()).plusNanos(1),
                    reservation.start(), reservation.start().plusHours(reservation.durationHours()))) {
                if (change.isAfter(now) && (next == null || change.isBefore(next))) {
                    next = change;
                }
            }
        }
        if (next != null) {
            long delay = Duration.between(now, next).toMillis() + 1;
            statusTimer.setInitialDelay((int) Math.min(delay, Integer.MAX_VALUE));
            statusTimer.restart();
        }
    }

    private void loadReservations() {
        statusTimer.stop();
        if (member == null || member.getId() == null) {
            reservations = List.of();
            cancellationOverview = EMPTY_OVERVIEW;
            applyFilters();
            return;
        }

        try {
            reservations = service.findMemberReservationSummaries(member.getId());
            cancellationOverview = service.findCancellationOverview(member.getId());
            applyFilters();
            scheduleStatusRefresh(LocalDateTime.now());
        } catch (RuntimeException ex) {
            reservations = List.of();
            cancellationOverview = EMPTY_OVERVIEW;
            applyFilters();
            JOptionPane.showMessageDialog(
                    mainPanel,
                    "No se han podido consultar las reservas.\n" + ex.getMessage(),
                    TITLE,
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private void applyFilters() {
        if (model == null || roleFilter == null || dateFilter == null) {
            return;
        }

        String selectedRole = (String) roleFilter.getSelectedItem();
        String selectedDate = (String) dateFilter.getSelectedItem();
        LocalDateTime now = LocalDateTime.now();
        int memberId = member == null || member.getId() == null
                ? -1 : member.getId();

        List<MemberReservationSummary> filtered = new ArrayList<>();
        for (MemberReservationSummary reservation : reservations) {
            boolean organized = reservation.organizedBy(memberId);
            boolean unknown = reservation.organizerMemberId() == null;

            if ("Organizadas por mí".equals(selectedRole) && !organized) {
                continue;
            }
            if ("Me incluyeron".equals(selectedRole) && (organized || unknown)) {
                continue;
            }
            if ("Organizador no registrado".equals(selectedRole) && !unknown) {
                continue;
            }
            if (!"Todas".equals(selectedDate)
                    && !selectedDate.equals(status(reservation, now))) {
                continue;
            }
            filtered.add(reservation);
        }

        displayed = List.copyOf(filtered);
        model.setRowCount(0);

        for (MemberReservationSummary reservation : displayed) {
            model.addRow(new Object[] {
                    reservation.id(),
                    reservation.facilityName(),
                    reservation.facilityType(),
                    reservation.start().format(DATE),
                    reservation.start().format(TIME),
                    reservation.durationHours() + " h",
                    role(reservation, memberId),
                    status(reservation, now),
                    reservation.participants().size(),
                    cancellationStatus(reservation, now)
            });
        }

        long organized = reservations.stream()
                .filter(r -> r.organizedBy(memberId))
                .count();
        long invited = reservations.stream()
                .filter(r -> r.organizerMemberId() != null
                        && !r.organizedBy(memberId))
                .count();

        summaryLabel.setText(
                "Mis reservas: " + reservations.size()
                        + "   |   Organizadas por mí: " + organized
                        + "   |   Participo: " + invited
                        + "   |   Mostrando: " + displayed.size()
        );

        int pendingCount = (int) reservations.stream()
                .filter(r -> cancellationOverview.isPending(r.id()))
                .count();
        if (cancellationOverview.isBlocked(now)) {
            cancellationLabel.setText("Cancelaciones bloqueadas hasta "
                    + cancellationOverview.blockedUntil().format(
                    DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
                    + ". Puedes seguir reservando y comprando bonos.");
        } else if (pendingCount > 0) {
            cancellationLabel.setText("Solicitudes pendientes: " + pendingCount);
        } else {
            cancellationLabel.setText("Puedes solicitar cancelar hasta una hora antes del inicio.");
        }

        cancelButton.setEnabled(false);
        cancelButton.setText("Cancelar mi participación");
        details.setText(displayed.isEmpty()
                ? "No hay reservas que cumplan los filtros seleccionados."
                : "Selecciona una reserva para consultar sus detalles.");
    }

    private void showDetails() {
        if (table == null || details == null) {
            return;
        }

        int selected = table.getSelectedRow();
        if (selected < 0) {
            cancelButton.setEnabled(false);
            return;
        }

        int modelRow = table.convertRowIndexToModel(selected);
        if (modelRow < 0 || modelRow >= displayed.size()) {
            cancelButton.setEnabled(false);
            return;
        }

        MemberReservationSummary r = displayed.get(modelRow);
        int memberId = member == null || member.getId() == null
                ? -1 : member.getId();

        String organizer = r.organizerName() == null
                ? "No registrado (reserva antigua)"
                : r.organizerName() + " (#" + r.organizerMemberId() + ")";

        LocalDateTime now = LocalDateTime.now();
        details.setText(
                "RESERVA #" + r.id() + "  ·  " + role(r, memberId) + "\n"
                        + "Instalación: " + r.facilityName() + " (" + r.facilityType() + ")\n"
                        + "Inicio: " + r.start().format(DATE) + " a las "
                        + r.start().format(TIME) + "\n"
                        + "Fin: " + r.start().plusHours(r.durationHours()).format(TIME) + "\n"
                        + "Organizador: " + organizer + "\n"
                        + "Participantes (" + r.participants().size() + "): "
                        + String.join(", ", r.participants())
                        + "\nCancelación: " + cancellationStatus(r, now)
        );
        details.setCaretPosition(0);

        boolean pending = cancellationOverview.isPending(r.id());
        String action = cancellationOverview.hasGroupRequest(r.id())
                ? "Aceptar cancelación grupal" : "Cancelar mi participación";
        cancelButton.setText(pending ? "Solicitud pendiente" : action);
        cancelButton.setEnabled(canRequest(r, now));
    }

    private boolean canRequest(MemberReservationSummary reservation, LocalDateTime now) {
        return CancellationStatus.withinDeadline(reservation.start(), now)
                && !cancellationOverview.isPending(reservation.id())
                && !cancellationOverview.isBlocked(now);
    }

    private String cancellationStatus(MemberReservationSummary reservation, LocalDateTime now) {
        if (cancellationOverview.isPending(reservation.id())) {
            return cancellationOverview.hasGroupRequest(reservation.id())
                    ? "Tú y otros socios habéis solicitado cancelar"
                    : "Tu solicitud está pendiente";
        }
        if (cancellationOverview.hasGroupRequest(reservation.id())) {
            return "Cancelación grupal solicitada";
        }
        if (!CancellationStatus.withinDeadline(reservation.start(), now)) {
            return "Fuera de plazo";
        }
        return cancellationOverview.isBlocked(now)
                ? "Bloqueada" : "Disponible";
    }

    private void requestCancellation() {
        if (member == null || member.getId() == null) {
            return;
        }
        int selected = table.getSelectedRow();
        if (selected < 0) {
            return;
        }
        int modelRow = table.convertRowIndexToModel(selected);
        if (modelRow < 0 || modelRow >= displayed.size()) {
            return;
        }
        MemberReservationSummary reservation = displayed.get(modelRow);
        if (!canRequest(reservation, LocalDateTime.now())) {
            loadReservations();
            JOptionPane.showMessageDialog(mainPanel,
                    "No puedes solicitar la cancelación de esta reserva en este momento.",
                    TITLE, JOptionPane.WARNING_MESSAGE);
            return;
        }

        String question = cancellationOverview.hasGroupRequest(reservation.id())
                ? "¿Aceptas la cancelación grupal de la reserva #" + reservation.id() + "?"
                : "¿Quieres cancelar tu participación en la reserva #" + reservation.id() + "?";
        int confirmation = JOptionPane.showConfirmDialog(mainPanel, question + "\n"
                        + "Si se baja del mínimo, solo se cancelará cuando todos lo soliciten. "
                        + "La solicitud no se puede retirar.",
                "Confirmar cancelación", JOptionPane.YES_NO_OPTION);
        if (confirmation != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            CancellationResult result = service.requestCancellation(
                    reservation.id(), member.getId());
            String message;
            if (result.status() == CancellationStatus.REQUESTED) {
                message = "Tu solicitud está pendiente. Si el grupo no acepta la cancelación "
                        + "a tiempo, los demás podrán jugar. Tú dejarás de participar y perderás el uso del bono.";
            } else {
                message = result.cancelledParticipants() == 1
                        ? "Tu participación se ha cancelado correctamente."
                        : "Se han cancelado " + result.cancelledParticipants()
                        + " participaciones del grupo.";
                message += "\nUsos de bono devueltos en total: " + result.refundedUses()
                        + ". Cada socio recupera su uso si lo solicitó con más de 12 horas de antelación.";
            }
            loadReservations();
            JOptionPane.showMessageDialog(mainPanel, message, TITLE,
                    JOptionPane.INFORMATION_MESSAGE);
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(mainPanel,
                    "No se ha podido completar la solicitud.\n" + ex.getMessage(),
                    TITLE, JOptionPane.ERROR_MESSAGE);
            loadReservations();
        }
    }

    private static String role(MemberReservationSummary r, int memberId) {
        if (r.organizerMemberId() == null) {
            return "Sin identificar";
        }
        return r.organizedBy(memberId) ? "Organizador" : "Participo";
    }

    private static String status(
            MemberReservationSummary r, LocalDateTime now) {

        if (r.start().isAfter(now)) {
            return "Próximas";
        }
        if (r.start().plusHours(r.durationHours()).isAfter(now)) {
            return "En curso";
        }
        return "Finalizadas";
    }
}
