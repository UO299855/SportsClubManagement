package ips.clubmanagement.ui.auditor.incident;

import ips.clubmanagement.model.entity.incident.Incident;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.time.format.DateTimeFormatter;

public final class AuditItemCardFactory {
    private static final DateTimeFormatter ITEM_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
    private static final Color COMMENT_BG = new Color(245, 249, 255);
    private static final Color COMMENT_BORDER = new Color(180, 205, 235);
    private static final Color CHANGE_BG = new Color(252, 248, 240);
    private static final Color CHANGE_BORDER = new Color(230, 205, 165);

    private AuditItemCardFactory() {
    }

    public static JComponent createCard(AuditTimelineItem item) {
        if (item instanceof AuditTimelineItem.CommentEntry entry) {
            return createCommentCard(entry.comment());
        }
        if (item instanceof AuditTimelineItem.ChangeEntry entry) {
            return createChangeCard(entry.change());
        }
        throw new IllegalArgumentException("Unsupported timeline item: " + item);
    }

    private static JComponent createCommentCard(Incident.Comment comment) {
        JPanel card = baseCardPanel(COMMENT_BG, COMMENT_BORDER);

        String author = comment.employeeId() != null ? "Empleado #" + comment.employeeId() : "Sistema";
        JPanel header = createCardHeader("💬 Comentario — " + author, comment.commentedAt().format(ITEM_FORMATTER));

        JTextArea body = new JTextArea(comment.content());
        body.setLineWrap(true);
        body.setWrapStyleWord(true);
        body.setEditable(false);
        body.setOpaque(false);
        body.setFont(UIManager.getFont("Label.font"));

        card.add(header, BorderLayout.NORTH);
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    private static JComponent createChangeCard(Incident.Change change) {
        JPanel card = baseCardPanel(CHANGE_BG, CHANGE_BORDER);

        String title = "⚙ Cambio (" + change.changeType() + ") — Empleado #" + change.authorId();
        JPanel header = createCardHeader(title, change.changedAt().format(ITEM_FORMATTER));

        String oldVal = change.oldValue() != null ? change.oldValue() : "—";
        String newVal = change.newValue() != null ? change.newValue() : "—";

        JLabel detailLabel = new JLabel(String.format("Valor anterior: %s   →   Nuevo valor: %s", oldVal, newVal));

        card.add(header, BorderLayout.NORTH);
        card.add(detailLabel, BorderLayout.CENTER);
        return card;
    }

    private static JPanel baseCardPanel(Color bg, Color borderColor) {
        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.setBackground(bg);
        panel.setBorder(new CompoundBorder(
                new LineBorder(borderColor, 1, true),
                new EmptyBorder(8, 10, 8, 10)
        ));
        return panel;
    }

    private static JPanel createCardHeader(String leftText, String rightDate) {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JLabel title = new JLabel(leftText);
        title.setFont(title.getFont().deriveFont(Font.BOLD));

        JLabel date = new JLabel(rightDate);
        date.setForeground(Color.GRAY);
        date.setFont(date.getFont().deriveFont(11f));

        header.add(title, BorderLayout.WEST);
        header.add(date, BorderLayout.EAST);
        return header;
    }
}