package ips.clubmanagement.ui.auditor.memberdata;

import ips.clubmanagement.model.entity.member.auditing.BaseDataRequest;
import ips.clubmanagement.model.entity.member.auditing.DataRequestModification;
import ips.clubmanagement.model.entity.member.auditing.DataRequestStatus;
import ips.clubmanagement.model.entity.member.auditing.DataRequestType;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.time.format.DateTimeFormatter;

public class DataRequestDetailPanel extends JPanel {
    private static final String EMPTY = "EMPTY";
    private static final String CONTENT = "CONTENT";
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    private final CardLayout cardLayout = new CardLayout();
    private final JLabel title = new JLabel();
    private final JLabel subtitle = new JLabel();
    private final JPanel modifications = new JPanel();

    public DataRequestDetailPanel() {
        setLayout(cardLayout);
        JPanel emptyPanel = new JPanel(new GridBagLayout());
        JLabel placeholder = new JLabel("Seleccione una solicitud para auditar sus datos");
        placeholder.setForeground(Color.GRAY);
        emptyPanel.add(placeholder);

        JPanel content = new JPanel(new BorderLayout(0, 10));
        JPanel header = new JPanel(new GridLayout(3, 1));
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Color.LIGHT_GRAY));
        title.setFont(title.getFont().deriveFont(Font.BOLD, 15f));
        subtitle.setForeground(Color.DARK_GRAY);
        header.add(title);
        header.add(subtitle);
        content.add(header, BorderLayout.NORTH);

        modifications.setLayout(new GridLayout(0, 1, 0, 8));
        content.add(new JScrollPane(modifications), BorderLayout.CENTER);

        add(emptyPanel, EMPTY);
        add(content, CONTENT);
        clearSelection();
    }

    public void clearSelection() {
        cardLayout.show(this, EMPTY);
    }

    public void displayRequest(BaseDataRequest request) {
        String type = request.type() == DataRequestType.RECTIFICATION ? "Rectificación" : "Eliminación";
        String status = switch (request.status()) {
            case PENDING -> "Pendiente";
            case ACCEPTED -> "Aceptada";
            case REJECTED -> "Rechazada";
        };
        title.setText("Solicitud #" + request.requestId() + " — " + type + " · " + status);
        String reviewed = request.reviewedAt() == null ? "Pendiente de resolución"
                : "Resuelta el " + request.reviewedAt().format(FORMATTER)
                + " por empleado #" + request.reviewedByEmployeeId();
        subtitle.setText("Socio #" + request.memberId() + " · Solicitada el "
                + request.requestedAt().format(FORMATTER) + " · " + reviewed);

        modifications.removeAll();
        for (DataRequestModification modification : request.modifications()) {
            JTextArea text = new JTextArea(modification.description());
            text.setEditable(false);
            text.setLineWrap(true);
            text.setWrapStyleWord(true);
            text.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(210, 210, 210)),
                    BorderFactory.createEmptyBorder(8, 10, 8, 10)));
            modifications.add(text);
        }
        if (request.modifications().isEmpty()) {
            JLabel empty = new JLabel("No hay modificaciones descriptibles para esta solicitud.");
            empty.setForeground(Color.GRAY);
            modifications.add(empty);
        }
        modifications.revalidate();
        modifications.repaint();
        cardLayout.show(this, CONTENT);
    }
}
