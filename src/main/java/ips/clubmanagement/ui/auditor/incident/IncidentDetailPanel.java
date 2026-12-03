package ips.clubmanagement.ui.auditor.incident;

import ips.clubmanagement.model.entity.incident.Incident;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class IncidentDetailPanel extends JPanel {
    private static final String CARD_EMPTY = "EMPTY";
    private static final String CARD_CONTENT = "CONTENT";
    private static final DateTimeFormatter HEADER_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final CardLayout cardLayout;
    private final JLabel titleLabel;
    private final JLabel subtitleLabel;
    private final JComboBox<InterventionFilter> filterCombo;
    private final JPanel timelineContainer;
    private final JScrollPane timelineScrollPane;

    private Incident currentIncident;

    public IncidentDetailPanel() {
        this.cardLayout = new CardLayout();
        setLayout(cardLayout);
        setBorder(new EmptyBorder(10, 5, 10, 10));

        // 1. Empty state card
        JPanel emptyPanel = new JPanel(new GridBagLayout());
        JLabel placeholder = new JLabel("Seleccione una incidencia de la lista para auditar sus detalles");
        placeholder.setForeground(Color.GRAY);
        emptyPanel.add(placeholder);

        // 2. Content card
        JPanel contentPanel = new JPanel(new BorderLayout(0, 10));

        JPanel headerPanel = new JPanel(new BorderLayout(8, 4));
        headerPanel.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Color.LIGHT_GRAY));

        JPanel infoBox = new JPanel(new GridLayout(2, 1));
        titleLabel = new JLabel();
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 15f));
        subtitleLabel = new JLabel();
        subtitleLabel.setForeground(Color.DARK_GRAY);
        infoBox.add(titleLabel);
        infoBox.add(subtitleLabel);

        JPanel filterBox = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        filterBox.add(new JLabel("Mostrar:"));
        filterCombo = new JComboBox<>(InterventionFilter.values());
        filterCombo.addActionListener(e -> refreshTimeline());
        filterBox.add(filterCombo);

        headerPanel.add(infoBox, BorderLayout.CENTER);
        headerPanel.add(filterBox, BorderLayout.EAST);

        timelineContainer = new JPanel();
        timelineContainer.setLayout(new BoxLayout(timelineContainer, BoxLayout.Y_AXIS));
        timelineContainer.setBorder(new EmptyBorder(8, 8, 8, 8));

        // Wrapper keeps items aligned to the top when there are few entries
        JPanel topAlignedWrapper = new JPanel(new BorderLayout());
        topAlignedWrapper.add(timelineContainer, BorderLayout.NORTH);

        timelineScrollPane = new JScrollPane(topAlignedWrapper);
        timelineScrollPane.getVerticalScrollBar().setUnitIncrement(16);

        contentPanel.add(headerPanel, BorderLayout.NORTH);
        contentPanel.add(timelineScrollPane, BorderLayout.CENTER);

        add(emptyPanel, CARD_EMPTY);
        add(contentPanel, CARD_CONTENT);

        clearSelection();
    }

    public void clearSelection() {
        this.currentIncident = null;
        cardLayout.show(this, CARD_EMPTY);
    }

    public void displayIncident(Incident incident) {
        this.currentIncident = incident;
        titleLabel.setText("Incidencia #" + incident.id() + " — " + incident.type());
        subtitleLabel.setText("Registrada el " + incident.createdAt().format(HEADER_FORMATTER));
        refreshTimeline();
        cardLayout.show(this, CARD_CONTENT);
    }

    private void refreshTimeline() {
        timelineContainer.removeAll();
        if (currentIncident == null) {
            return;
        }

        InterventionFilter filter = (InterventionFilter) filterCombo.getSelectedItem();
        List<AuditTimelineItem> items = buildChronologicalItems(currentIncident, filter);

        if (items.isEmpty()) {
            JLabel emptyFilterLabel = new JLabel("No hay intervenciones registradas para el filtro seleccionado.");
            emptyFilterLabel.setForeground(Color.GRAY);
            timelineContainer.add(emptyFilterLabel);
        } else {
            for (AuditTimelineItem item : items) {
                JComponent card = AuditItemCardFactory.createCard(item);
                card.setAlignmentX(Component.LEFT_ALIGNMENT);
                timelineContainer.add(card);
                timelineContainer.add(Box.createVerticalStrut(8));
            }
        }

        timelineContainer.revalidate();
        timelineContainer.repaint();
        SwingUtilities.invokeLater(() -> timelineScrollPane.getVerticalScrollBar().setValue(0));
    }

    private List<AuditTimelineItem> buildChronologicalItems(Incident incident, InterventionFilter filter) {
        List<AuditTimelineItem> timeline = new ArrayList<>();

        if (filter == InterventionFilter.ALL || filter == InterventionFilter.COMMENTS_ONLY) {
            incident.comments().stream()
                    .map(AuditTimelineItem.CommentEntry::new)
                    .forEach(timeline::add);
        }

        if (filter == InterventionFilter.ALL || filter == InterventionFilter.CHANGES_ONLY) {
            incident.changes().stream()
                    .map(AuditTimelineItem.ChangeEntry::new)
                    .forEach(timeline::add);
        }

        timeline.sort(Comparator.comparing(AuditTimelineItem::timestamp));
        return timeline;
    }

    private enum InterventionFilter {
        ALL("Comentarios y cambios"),
        COMMENTS_ONLY("Solo comentarios"),
        CHANGES_ONLY("Solo cambios");

        private final String label;

        InterventionFilter(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }
}