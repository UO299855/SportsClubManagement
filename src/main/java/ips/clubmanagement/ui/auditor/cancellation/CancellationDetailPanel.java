package ips.clubmanagement.ui.auditor.cancellation;

import ips.clubmanagement.model.entity.reservation.auditing.BaseReservation;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.Comparator;

public class CancellationDetailPanel extends JPanel {
    private static final String EMPTY_CARD = "EMPTY";
    private static final String CONTENT_CARD = "CONTENT";

    private final CardLayout cardLayout = new CardLayout();
    private final JLabel headerLabel = new JLabel();
    private final JLabel participantLabel = new JLabel();
    private final JPanel cancellationContainer = new JPanel();

    public CancellationDetailPanel() {
        setLayout(cardLayout);
        setBorder(new EmptyBorder(10, 5, 10, 10));

        JPanel emptyPanel = new JPanel(new GridBagLayout());
        JLabel placeholder = new JLabel("Seleccione una reserva para auditar sus cancelaciones");
        placeholder.setForeground(Color.GRAY);
        emptyPanel.add(placeholder);

        JPanel contentPanel = new JPanel(new BorderLayout(0, 10));
        JPanel headerPanel = new JPanel(new GridLayout(2, 1));
        headerPanel.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Color.LIGHT_GRAY));
        headerLabel.setFont(headerLabel.getFont().deriveFont(Font.BOLD, 15f));
        participantLabel.setForeground(Color.DARK_GRAY);
        headerPanel.add(headerLabel);
        headerPanel.add(participantLabel);

        cancellationContainer.setLayout(new BoxLayout(cancellationContainer, BoxLayout.Y_AXIS));
        cancellationContainer.setBorder(new EmptyBorder(8, 8, 8, 8));
        JPanel alignedContent = new JPanel(new BorderLayout());
        alignedContent.add(cancellationContainer, BorderLayout.NORTH);
        JScrollPane scrollPane = new JScrollPane(alignedContent);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);

        contentPanel.add(headerPanel, BorderLayout.NORTH);
        contentPanel.add(scrollPane, BorderLayout.CENTER);

        add(emptyPanel, EMPTY_CARD);
        add(contentPanel, CONTENT_CARD);
        clearSelection();
    }

    public void clearSelection() {
        cardLayout.show(this, EMPTY_CARD);
    }

    public void displayReservation(BaseReservation reservation) {
        headerLabel.setText("Reserva #" + reservation.reservationId());
        participantLabel.setText("Participantes: " + reservation.participantIds().size()
                + " · Cancelaciones: " + reservation.cancellationInfoList().size());

        cancellationContainer.removeAll();
        reservation.cancellationInfoList().stream()
                .sorted(Comparator.comparing(info -> info.updatedAt()))
                .map(CancellationCardFactory::createCard)
                .forEach(card -> {
                    card.setAlignmentX(Component.LEFT_ALIGNMENT);
                    cancellationContainer.add(card);
                    cancellationContainer.add(Box.createVerticalStrut(8));
                });

        cancellationContainer.revalidate();
        cancellationContainer.repaint();
        cardLayout.show(this, CONTENT_CARD);
    }
}
