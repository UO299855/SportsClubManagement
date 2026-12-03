package ips.clubmanagement.ui.auditor.income;

import ips.clubmanagement.model.entity.income.MadeIncome;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;

public final class MadeIncomeCardFactory {
    private static final Color CARD_BG = new Color(243, 250, 244);
    private static final Color CARD_BORDER = new Color(170, 215, 178);
    private static final String NO_DESCRIPTION = "Sin descripcion";

    private MadeIncomeCardFactory() {
    }

    public static JComponent createCard(MadeIncome madeIncome) {
        JPanel card = baseCardPanel();
        String operation = madeIncome.madeIncome() == null ? "Registro"
                : madeIncome.madeIncome().signum() > 0 ? "Ingreso"
                : madeIncome.madeIncome().signum() < 0 ? "Salida" : "Registro";

        JPanel header = createCardHeader(
                "💰 " + operation + " #" + madeIncome.id() + " — "
                        + IncomeFormats.money(madeIncome.madeIncome()),
                IncomeFormats.dateTimeWithSeconds(madeIncome.madeAt())
        );

        card.add(header, BorderLayout.NORTH);
        card.add(createDescriptionArea(madeIncome.description()), BorderLayout.CENTER);
        return card;
    }

    private static JTextArea createDescriptionArea(String description) {
        boolean blank = description == null || description.isBlank();

        JTextArea body = new JTextArea(blank ? NO_DESCRIPTION : description);
        body.setLineWrap(true);
        body.setWrapStyleWord(true);
        body.setEditable(false);
        body.setOpaque(false);
        body.setFont(UIManager.getFont("Label.font"));
        if (blank) {
            body.setForeground(Color.GRAY);
        }
        return body;
    }

    private static JPanel baseCardPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.setBackground(CARD_BG);
        panel.setBorder(new CompoundBorder(
                new LineBorder(CARD_BORDER, 1, true),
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
