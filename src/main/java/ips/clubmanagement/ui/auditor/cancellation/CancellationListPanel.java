package ips.clubmanagement.ui.auditor.cancellation;

import ips.clubmanagement.model.entity.reservation.auditing.BaseReservation;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.AbstractTableModel;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

public class CancellationListPanel extends JPanel {
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final Consumer<BaseReservation> onSelectionCallback;
    private final ReservationTableModel tableModel = new ReservationTableModel();
    private final JTable reservationTable = new JTable(tableModel);
    private List<BaseReservation> reservations = new ArrayList<>();

    public CancellationListPanel(Consumer<BaseReservation> onSelectionCallback) {
        this.onSelectionCallback = onSelectionCallback;
        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(10, 10, 10, 5));

        reservationTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        reservationTable.setRowHeight(28);
        reservationTable.getTableHeader().setReorderingAllowed(false);
        reservationTable.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                int row = reservationTable.getSelectedRow();
                onSelectionCallback.accept(row >= 0 && row < reservations.size()
                        ? reservations.get(row) : null);
            }
        });

        add(new JLabel("Reservas con cancelaciones"), BorderLayout.NORTH);
        add(new JScrollPane(reservationTable), BorderLayout.CENTER);
    }

    public void setReservations(List<BaseReservation> reservations) {
        this.reservations = reservations.stream()
                .sorted(Comparator.comparing(BaseReservation::reservationStart)
                        .thenComparing(BaseReservation::reservationId))
                .toList();
        reservationTable.clearSelection();
        tableModel.fireTableDataChanged();
        onSelectionCallback.accept(null);
    }

    private class ReservationTableModel extends AbstractTableModel {
        private final String[] columns = {"Reserva", "Inicio", "Fin", "Participantes", "Cancelaciones"};

        @Override
        public int getRowCount() {
            return reservations.size();
        }

        @Override
        public int getColumnCount() {
            return columns.length;
        }

        @Override
        public String getColumnName(int column) {
            return columns[column];
        }

        @Override
        public Object getValueAt(int row, int column) {
            BaseReservation reservation = reservations.get(row);
            return switch (column) {
                case 0 -> "#" + reservation.reservationId();
                case 1 -> reservation.reservationStart().format(DATE_FORMATTER);
                case 2 -> reservation.reservationEnd().format(DATE_FORMATTER);
                case 3 -> reservation.participantIds().size();
                case 4 -> reservation.cancellationInfoList().size();
                default -> "";
            };
        }
    }
}
