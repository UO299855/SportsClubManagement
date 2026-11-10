package ips.clubmanagement.ui.member.reservation;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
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
import javax.swing.table.DefaultTableModel;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Member;
import ips.clubmanagement.model.service.reservation.ReservationService;
import ips.clubmanagement.model.service.reservation.ReservationService.MemberReservationSummary;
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
    private JComboBox<String> roleFilter;
    private JComboBox<String> dateFilter;
    private DefaultTableModel model;
    private JTable table;
    private JTextArea details;

    private List<MemberReservationSummary> reservations = List.of();
    private List<MemberReservationSummary> displayed = List.of();

    public MyReservationsPanel(MemberPanel parent) {
        super(parent);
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
        top.add(summaryLabel, BorderLayout.SOUTH);
        mainPanel.add(top, BorderLayout.NORTH);

        model = new DefaultTableModel(new Object[] {
                "#", "Instalación", "Tipo", "Fecha", "Hora",
                "Duración", "Mi papel", "Estado", "Participantes"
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
        member = null;
    }

    private void loadReservations() {
        if (member == null || member.getId() == null) {
            reservations = List.of();
            applyFilters();
            return;
        }

        try {
            reservations = service.findMemberReservationSummaries(member.getId());
            applyFilters();
        } catch (RuntimeException ex) {
            reservations = List.of();
            applyFilters();
            JOptionPane.showMessageDialog(
                    hostPanel.getParentWindow(),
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
                    reservation.participants().size()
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
            return;
        }

        int modelRow = table.convertRowIndexToModel(selected);
        if (modelRow < 0 || modelRow >= displayed.size()) {
            return;
        }

        MemberReservationSummary r = displayed.get(modelRow);
        int memberId = member == null || member.getId() == null
                ? -1 : member.getId();

        String organizer = r.organizerName() == null
                ? "No registrado (reserva antigua)"
                : r.organizerName() + " (#" + r.organizerMemberId() + ")";

        details.setText(
                "RESERVA #" + r.id() + "  ·  " + role(r, memberId) + "\n"
                        + "Instalación: " + r.facilityName() + " (" + r.facilityType() + ")\n"
                        + "Inicio: " + r.start().format(DATE) + " a las "
                        + r.start().format(TIME) + "\n"
                        + "Fin: " + r.start().plusHours(r.durationHours()).format(TIME) + "\n"
                        + "Organizador: " + organizer + "\n"
                        + "Participantes (" + r.participants().size() + "): "
                        + String.join(", ", r.participants())
        );
        details.setCaretPosition(0);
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