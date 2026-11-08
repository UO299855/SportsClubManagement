package ips.clubmanagement.ui.member.voucher;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.text.ParseException;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;

import ips.clubmanagement.db.tdg.voucher.VoucherTypeGateway.VoucherTypeDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Member;
import ips.clubmanagement.model.service.voucher.entity.VoucherService;
import ips.clubmanagement.model.service.voucher.entity.VoucherService.PurchasePreview;
import ips.clubmanagement.ui.contract.AbstractTerminalScreen;
import ips.clubmanagement.ui.member.MemberPanel;

public class PurchaseVouchersPanel extends AbstractTerminalScreen<Member> {

    private static final String TITLE = "Comprar bonos";

    private final VoucherService service =
            Factories.service.createVoucherService();

    private final Map<Integer, JSpinner> spinners =
            new LinkedHashMap<>();

    private final NumberFormat moneyFormat =
            NumberFormat.getCurrencyInstance(
                    Locale.forLanguageTag("es-ES"));

    private JPanel centerPanel;
    private JPanel typesPanel;

    private JLabel memberLabel;
    private JLabel quantityLabel;
    private JLabel subtotalLabel;
    private JLabel quantityDiscountLabel;
    private JLabel memberDiscountLabel;
    private JLabel totalLabel;

    private JButton calculateButton;
    private JButton registerButton;

    private Member member;
    private PurchasePreview preview;
    private Map<Integer, Integer> previewQuantities = Map.of();

    public PurchaseVouchersPanel(MemberPanel parent) {
        super(parent);
    }

    @Override
    public String getScreenTitle() {
        return TITLE;
    }

    @Override
    public JPanel getCenterPanel() {

        if (centerPanel != null) {
            return centerPanel;
        }

        centerPanel = new JPanel(new BorderLayout(15, 15));
        centerPanel.setBorder(
                BorderFactory.createEmptyBorder(15, 20, 20, 20)
        );

        centerPanel.add(createHeader(), BorderLayout.NORTH);

        typesPanel = new JPanel(new GridBagLayout());

        JScrollPane scroll = new JScrollPane(typesPanel);
        scroll.getVerticalScrollBar().setUnitIncrement(16);

        JPanel catalog = new JPanel(new BorderLayout());
        catalog.setBorder(
                BorderFactory.createTitledBorder(
                        "Tipos de bono disponibles")
        );
        catalog.add(scroll, BorderLayout.CENTER);

        centerPanel.add(catalog, BorderLayout.CENTER);

        JPanel summary = createSummaryPanel();
        summary.setPreferredSize(new Dimension(330, 0));

        centerPanel.add(summary, BorderLayout.EAST);

        return centerPanel;
    }

    private JPanel createHeader() {

        JPanel header = new JPanel();
        header.setLayout(
                new BoxLayout(header, BoxLayout.Y_AXIS)
        );

        JLabel heading = new JLabel("Compra de bonos");
        heading.setFont(
                heading.getFont().deriveFont(Font.BOLD, 20f)
        );

        memberLabel = new JLabel("Socio: ");

        JLabel info = new JLabel(
                "Selecciona los bonos que deseas adquirir."
        );

        JLabel conditions = new JLabel(
                "Los bonos no caducan. "
                        + "Las compras registradas no se pueden cancelar."
        );

        header.add(heading);
        header.add(Box.createVerticalStrut(10));
        header.add(memberLabel);
        header.add(Box.createVerticalStrut(5));
        header.add(info);
        header.add(Box.createVerticalStrut(5));
        header.add(conditions);

        return header;
    }

    private JPanel createSummaryPanel() {

        JPanel summary = new JPanel(new BorderLayout(0, 15));

        summary.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createTitledBorder(
                                "Resumen de compra"
                        ),
                        BorderFactory.createEmptyBorder(
                                12, 10, 10, 10
                        )
                )
        );

        JPanel amounts = new JPanel(new GridBagLayout());

        quantityLabel = new JLabel("-");
        subtotalLabel = new JLabel("-");
        quantityDiscountLabel = new JLabel("-");
        memberDiscountLabel = new JLabel("-");
        totalLabel = new JLabel("-");

        totalLabel.setFont(
                totalLabel.getFont().deriveFont(Font.BOLD, 17f)
        );

        addSummaryRow(
                amounts, 0,
                "Bonos seleccionados:", quantityLabel);

        addSummaryRow(
                amounts, 1,
                "Subtotal:", subtotalLabel);

        addSummaryRow(
                amounts, 2,
                "Descuento por cantidad:",
                quantityDiscountLabel);

        addSummaryRow(
                amounts, 3,
                "Descuento del socio:",
                memberDiscountLabel);

        addSummaryRow(
                amounts, 4,
                "Importe final:", totalLabel);

        summary.add(amounts, BorderLayout.NORTH);

        calculateButton = new JButton("Calcular importe");
        calculateButton.addActionListener(
                e -> calculateAmount()
        );

        registerButton = new JButton("Registrar compra");
        registerButton.setEnabled(false);
        registerButton.addActionListener(
                e -> registerPurchase()
        );

        JPanel actions = new JPanel(
                new FlowLayout(FlowLayout.RIGHT)
        );

        actions.add(calculateButton);
        actions.add(registerButton);

        summary.add(actions, BorderLayout.SOUTH);

        return summary;
    }

    private void addSummaryRow(
            JPanel panel,
            int row,
            String label,
            JLabel value) {

        GridBagConstraints left =
                new GridBagConstraints();

        left.gridx = 0;
        left.gridy = row;
        left.weightx = 1;
        left.anchor = GridBagConstraints.WEST;
        left.insets = new Insets(8, 0, 8, 8);

        panel.add(new JLabel(label), left);

        GridBagConstraints right =
                new GridBagConstraints();

        right.gridx = 1;
        right.gridy = row;
        right.anchor = GridBagConstraints.EAST;
        right.insets = new Insets(8, 0, 8, 0);

        panel.add(value, right);
    }

    @Override
    public void onShow(Member member) {

        this.member = member;

        memberLabel.setText(
                member == null
                        ? "Socio: -"
                        : "Socio: " + member.getName()
        );

        loadVoucherTypes();
    }

    @Override
    public void onLeave() {
        member = null;
        invalidatePreview();
    }

    private void loadVoucherTypes() {

        typesPanel.removeAll();
        spinners.clear();
        invalidatePreview();

        try {
            var types = service.findAllVoucherTypes()
                    .stream()
                    .sorted(
                            Comparator.comparing(
                                    VoucherTypeDto::name
                            )
                    )
                    .toList();

            int row = 0;

            for (VoucherTypeDto type : types) {
                addVoucherRow(type, row++);
            }

            if (types.isEmpty()) {
                typesPanel.add(
                        new JLabel(
                                "No hay tipos de bono disponibles."
                        )
                );
            }

            calculateButton.setEnabled(
                    !types.isEmpty() && member != null
            );

        } catch (RuntimeException ex) {

            calculateButton.setEnabled(false);

            showError(
                    "No se han podido cargar los bonos.",
                    ex
            );
        }

        typesPanel.revalidate();
        typesPanel.repaint();
    }

    private void addVoucherRow(
            VoucherTypeDto type,
            int row) {

        JPanel item = new JPanel(
                new BorderLayout(15, 5)
        );

        item.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createEtchedBorder(),
                        BorderFactory.createEmptyBorder(
                                12, 12, 12, 12
                        )
                )
        );

        JPanel information = new JPanel();
        information.setLayout(
                new BoxLayout(
                        information, BoxLayout.Y_AXIS
                )
        );

        JLabel name = new JLabel(type.name());
        name.setFont(
                name.getFont().deriveFont(Font.BOLD)
        );

        JLabel price = new JLabel(
                "Precio: " + formatMoney(type.price())
        );

        JLabel uses = new JLabel(
                "Usos incluidos: " + type.includedUses()
                        + " (sin caducidad)"
        );

        information.add(name);
        information.add(Box.createVerticalStrut(6));
        information.add(price);
        information.add(Box.createVerticalStrut(6));
        information.add(uses);

        item.add(information, BorderLayout.CENTER);

        JPanel selection = new JPanel(
                new FlowLayout(FlowLayout.RIGHT)
        );

        selection.add(new JLabel("Cantidad:"));

        JSpinner spinner = new JSpinner(
                new SpinnerNumberModel(
                        0, 0, Integer.MAX_VALUE, 1
                )
        );

        spinner.setPreferredSize(
                new Dimension(85, 30)
        );

        spinner.addChangeListener(
                e -> invalidatePreview()
        );

        selection.add(spinner);

        item.add(selection, BorderLayout.EAST);

        spinners.put(type.id(), spinner);

        GridBagConstraints constraints =
                new GridBagConstraints();

        constraints.gridx = 0;
        constraints.gridy = row;
        constraints.weightx = 1;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.insets = new Insets(5, 8, 5, 8);

        typesPanel.add(item, constraints);
    }

    private Map<Integer, Integer> getQuantities() {

        Map<Integer, Integer> quantities =
                new LinkedHashMap<>();

        for (var entry : spinners.entrySet()) {

            JSpinner spinner = entry.getValue();

            try {
                spinner.commitEdit();
            } catch (ParseException ex) {
                throw new IllegalArgumentException(
                        "Introduce una cantidad válida.",
                        ex
                );
            }

            int quantity = (Integer) spinner.getValue();

            if (quantity > 0) {
                quantities.put(entry.getKey(), quantity);
            }
        }

        return quantities;
    }

    private void calculateAmount() {

        if (member == null || member.getId() == null) {
            return;
        }

        try {
            Map<Integer, Integer> quantities =
                    getQuantities();

            if (quantities.isEmpty()) {
                JOptionPane.showMessageDialog(
                        hostPanel.getParentWindow(),
                        "Selecciona al menos un bono."
                );
                return;
            }

            preview = service.previewPurchase(
                    member.getId(),
                    quantities
            );

            previewQuantities = Map.copyOf(quantities);

            quantityLabel.setText(
                    String.valueOf(preview.quantity())
            );

            subtotalLabel.setText(
                    formatMoney(preview.subtotal())
            );

            quantityDiscountLabel.setText(
                    preview.quantityDiscountPct() + " %"
            );

            memberDiscountLabel.setText(
                    preview.memberDiscountPct() + " %"
            );

            totalLabel.setText(
                    formatMoney(preview.totalPaid())
            );

            registerButton.setEnabled(true);

        } catch (RuntimeException ex) {

            invalidatePreview();

            showError(
                    "No se ha podido calcular el importe.",
                    ex
            );
        }
    }

    private void registerPurchase() {

        if (member == null
                || member.getId() == null
                || preview == null) {
            return;
        }

        Map<Integer, Integer> quantities;

        try {
            quantities = getQuantities();

            if (!quantities.equals(previewQuantities)) {
                invalidatePreview();
                return;
            }

        } catch (RuntimeException ex) {
            invalidatePreview();
            showError("Cantidad no válida.", ex);
            return;
        }

        int answer = JOptionPane.showConfirmDialog(
                hostPanel.getParentWindow(),
                "¿Deseas registrar la compra de "
                        + preview.quantity()
                        + " bonos por "
                        + formatMoney(preview.totalPaid())
                        + "?\n"
                        + "Esta compra no podrá cancelarse.",
                TITLE,
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE
        );

        if (answer != JOptionPane.YES_OPTION) {
            return;
        }

        registerButton.setEnabled(false);
        calculateButton.setEnabled(false);

        try {
            var result = service.purchaseVouchers(
                    member.getId(),
                    quantities
            );

            JOptionPane.showMessageDialog(
                    hostPanel.getParentWindow(),
                    "Compra registrada correctamente.\n"
                            + "Identificador: "
                            + result.purchaseId()
                            + "\n"
                            + "Bonos adquiridos: "
                            + result.quantity()
                            + "\n"
                            + "Importe final: "
                            + formatMoney(result.totalPaid()),
                    TITLE,
                    JOptionPane.INFORMATION_MESSAGE
            );

            // Limpiar la selección
            for (JSpinner spinner : spinners.values()) {
                spinner.setValue(0);
            }

            invalidatePreview();

        } catch (RuntimeException ex) {

            invalidatePreview();

            showError(
                    "No se ha podido registrar la compra.",
                    ex
            );

        } finally {

            calculateButton.setEnabled(
                    !spinners.isEmpty()
                            && member != null
            );
        }
    }

    private void invalidatePreview() {

        preview = null;
        previewQuantities = Map.of();

        if (quantityLabel != null) {
            quantityLabel.setText("-");
            subtotalLabel.setText("-");
            quantityDiscountLabel.setText("-");
            memberDiscountLabel.setText("-");
            totalLabel.setText("-");
        }

        if (registerButton != null) {
            registerButton.setEnabled(false);
        }
    }

    private String formatMoney(BigDecimal amount) {
        return moneyFormat.format(amount);
    }

    private void showError(
            String message,
            RuntimeException ex) {

        JOptionPane.showMessageDialog(
                hostPanel.getParentWindow(),
                message + "\n" + ex.getMessage(),
                TITLE,
                JOptionPane.ERROR_MESSAGE
        );
    }
}
