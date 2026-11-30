package ips.clubmanagement.ui.auditor.cancellation;

import ips.clubmanagement.model.entity.reservation.auditing.CancellationInfo;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.time.format.DateTimeFormatter;

public final class CancellationCardFactory {
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    private CancellationCardFactory() {
    }

    public static JComponent createCard(CancellationInfo cancellation) {
        JPanel card = new JPanel(new BorderLayout(0, 6));
        card.setBackground(new Color(245, 249, 255));
        card.setBorder(new CompoundBorder(
                new LineBorder(new Color(180, 205, 235), 1, true),
                new EmptyBorder(8, 10, 8, 10)
        ));

        String reason = switch (cancellation.reason()) {
            case "VOLUNTARY" -> "Voluntaria";
            case "MAINTENANCE" -> "Mantenimiento";
            case "COURSE" -> "Cursillo";
            case "THIRD_PARTY" -> "Alquiler a terceros";
            default -> cancellation.reason();
        };

        String status = switch (cancellation.status().name()) {
            case "REQUESTED" -> "Solicitada";
            case "COMPLETED" -> "Completada";
            case "WITHDRAWN" -> "Retirada";
            case "EXPIRED" -> "Expirada";
            default -> cancellation.status().name();
        };

        JLabel title = new JLabel("Socio #" + cancellation.memberId()
                + " · " + reason + " · " + status);
        title.setFont(title.getFont().deriveFont(Font.BOLD));
        JLabel date = new JLabel(cancellation.updatedAt().format(DATE_FORMATTER));
        date.setForeground(Color.GRAY);

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(title, BorderLayout.WEST);
        header.add(date, BorderLayout.EAST);
        card.add(header, BorderLayout.NORTH);
        return card;
    }
}
