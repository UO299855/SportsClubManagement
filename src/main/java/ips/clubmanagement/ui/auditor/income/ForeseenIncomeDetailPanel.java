package ips.clubmanagement.ui.auditor.income;

import ips.clubmanagement.model.entity.income.ForeseenIncome;
import ips.clubmanagement.model.entity.income.MadeIncome;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.Comparator;
import java.util.List;

public class ForeseenIncomeDetailPanel extends JPanel {
    private static final String CARD_EMPTY = "EMPTY";
    private static final String CARD_CONTENT = "CONTENT";

    private final CardLayout cardLayout;
    private final JLabel titleLabel;
    private final JLabel subtitleLabel;
    private final JLabel summaryLabel;
    private final JProgressBar progressBar;
    private final JPanel timelineContainer;
    private final JScrollPane timelineScrollPane;

    public ForeseenIncomeDetailPanel() {
        this.cardLayout = new CardLayout();
        setLayout(cardLayout);
        setBorder(new EmptyBorder(10, 5, 10, 10));

        titleLabel = new JLabel();
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 15f));
        subtitleLabel = new JLabel();
        subtitleLabel.setForeground(Color.DARK_GRAY);
        summaryLabel = new JLabel();
        progressBar = new JProgressBar(0, 100);
        progressBar.setStringPainted(true);
        timelineContainer = new JPanel();
        timelineContainer.setLayout(new BoxLayout(timelineContainer, BoxLayout.Y_AXIS));
        timelineContainer.setBorder(new EmptyBorder(8, 8, 8, 8));
        timelineScrollPane = createTimelineScrollPane();

        add(createEmptyCard(), CARD_EMPTY);
        add(createContentCard(), CARD_CONTENT);

        clearSelection();
    }

    public void clearSelection() {
        cardLayout.show(this, CARD_EMPTY);
    }

    public void displayIncome(ForeseenIncome income) {
        IncomeAuditRow row = IncomeAuditRow.from(income);

        titleLabel.setText("Ingreso #" + income.id() + " — " + income.type().getDisplayName());
        subtitleLabel.setText("Registrado el " + IncomeFormats.dateTime(income.createdAt())
                + " · Entidad #" + income.entityId());
        summaryLabel.setText("Previsto: " + IncomeFormats.money(income.amount())
                + "   |   Realizado: " + IncomeFormats.money(row.collected())
                + "   |   Diferencia: " + IncomeFormats.money(row.pending()));
        progressBar.setValue(row.collectedPercentage());
        progressBar.setString(row.collectedPercentage() + "% realizado"
                + (row.pending().signum() < 0 ? " (supera lo previsto)" : ""));

        renderTimeline(income.incomeMade());
        cardLayout.show(this, CARD_CONTENT);
    }

    // --- UI construction ---

    private JPanel createEmptyCard() {
        JPanel emptyPanel = new JPanel(new GridBagLayout());
        JLabel placeholder = new JLabel("Seleccione un ingreso de la lista para auditar sus detalles");
        placeholder.setForeground(Color.GRAY);
        emptyPanel.add(placeholder);
        return emptyPanel;
    }

    private JPanel createContentCard() {
        JPanel contentPanel = new JPanel(new BorderLayout(0, 10));
        contentPanel.add(createHeaderPanel(), BorderLayout.NORTH);
        contentPanel.add(timelineScrollPane, BorderLayout.CENTER);
        return contentPanel;
    }

    private JPanel createHeaderPanel() {
        JPanel infoBox = new JPanel(new GridLayout(3, 1));
        infoBox.add(titleLabel);
        infoBox.add(subtitleLabel);
        infoBox.add(summaryLabel);

        JPanel headerPanel = new JPanel(new BorderLayout(8, 6));
        headerPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Color.LIGHT_GRAY),
                new EmptyBorder(0, 0, 8, 0)
        ));
        headerPanel.add(infoBox, BorderLayout.CENTER);
        headerPanel.add(progressBar, BorderLayout.SOUTH);
        return headerPanel;
    }

    private JScrollPane createTimelineScrollPane() {
        // Wrapper keeps items aligned to the top when there are few entries
        JPanel topAlignedWrapper = new JPanel(new BorderLayout());
        topAlignedWrapper.add(timelineContainer, BorderLayout.NORTH);

        JScrollPane scrollPane = new JScrollPane(topAlignedWrapper);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        return scrollPane;
    }

    // --- Timeline ---

    private void renderTimeline(List<MadeIncome> madeIncomes) {
        timelineContainer.removeAll();

        List<MadeIncome> chronological = madeIncomes.stream()
                .sorted(Comparator.comparing(MadeIncome::madeAt))
                .toList();

        if (chronological.isEmpty()) {
            JLabel emptyLabel = new JLabel("Este ingreso previsto aún no tiene cobros registrados.");
            emptyLabel.setForeground(Color.GRAY);
            timelineContainer.add(emptyLabel);
        } else {
            for (MadeIncome madeIncome : chronological) {
                JComponent card = MadeIncomeCardFactory.createCard(madeIncome);
                card.setAlignmentX(Component.LEFT_ALIGNMENT);
                timelineContainer.add(card);
                timelineContainer.add(Box.createVerticalStrut(8));
            }
        }

        timelineContainer.revalidate();
        timelineContainer.repaint();
        SwingUtilities.invokeLater(() -> timelineScrollPane.getVerticalScrollBar().setValue(0));
    }
}
