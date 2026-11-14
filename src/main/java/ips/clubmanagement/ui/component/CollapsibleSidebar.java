package ips.clubmanagement.ui.component;

import ips.clubmanagement.ui.util.ColorUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

/**
 * Contenedor plegable para SectionSidebar.
 *
 * Conserva una franja estrecha con el botón de apertura/cierre incluso
 * cuando el menú está oculto. No modifica las acciones ni los permisos
 * gestionados por SectionSidebar.
 */
public class CollapsibleSidebar extends JPanel {

    private static final int EXPANDED_WIDTH = 240;
    private static final int COLLAPSED_WIDTH = 50;

    private final SectionSidebar<?> navigation;
    private JPanel header;
    private JButton toggleButton;
    private JLabel menuLabel;
    private boolean expanded;
    private Color hoverBackground = new Color(220, 228, 237);

    public CollapsibleSidebar(SectionSidebar<?> navigation) {
        super(new BorderLayout());
        this.navigation = navigation;

        header = new JPanel(new BorderLayout(6, 0));
        header.setBorder(new EmptyBorder(6, 6, 6, 6));

        toggleButton = new JButton(new ToggleIcon()) {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                try {
                    g.setRenderingHint(
                            RenderingHints.KEY_ANTIALIASING,
                            RenderingHints.VALUE_ANTIALIAS_ON
                    );

                    if (getModel().isRollover()
                            || getModel().isPressed()) {
                        g.setColor(hoverBackground);
                        g.fill(new RoundRectangle2D.Float(
                                0, 0,
                                getWidth(), getHeight(),
                                10, 10
                        ));
                    }
                } finally {
                    g.dispose();
                }
                super.paintComponent(graphics);
            }
        };

        toggleButton.setPreferredSize(new Dimension(38, 38));
        toggleButton.setMinimumSize(new Dimension(38, 38));
        toggleButton.setBorderPainted(false);
        toggleButton.setContentAreaFilled(false);
        toggleButton.setFocusPainted(false);
        toggleButton.setRolloverEnabled(true);
        toggleButton.setCursor(
                Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
        );

        toggleButton.addActionListener(
                event -> setExpanded(!expanded)
        );

        header.add(toggleButton, BorderLayout.WEST);

        menuLabel = new JLabel("Navegación");
        menuLabel.setFont(
                menuLabel.getFont().deriveFont(Font.BOLD, 12f)
        );
        header.add(menuLabel, BorderLayout.CENTER);

        add(header, BorderLayout.NORTH);
        add(navigation, BorderLayout.CENTER);

        // Inicialmente cerrado, con el botón siempre visible.
        setExpanded(false);
        applyTheme();
    }

    public void collapse() {
        setExpanded(false);
    }

    public boolean isExpanded() {
        return expanded;
    }

    public void setExpanded(boolean expanded) {
        this.expanded = expanded;

        if (navigation == null
                || menuLabel == null
                || toggleButton == null) {
            return;
        }

        navigation.setVisible(expanded);
        menuLabel.setVisible(expanded);

        int width = expanded
                ? EXPANDED_WIDTH
                : COLLAPSED_WIDTH;

        setPreferredSize(new Dimension(width, 0));
        setMinimumSize(new Dimension(width, 0));

        String action = expanded
                ? "Ocultar menú de navegación"
                : "Mostrar menú de navegación";

        toggleButton.setToolTipText(action);
        toggleButton.getAccessibleContext()
                .setAccessibleName(action);

        toggleButton.repaint();
        revalidate();
        repaint();
    }

    @Override
    public void updateUI() {
        super.updateUI();

        if (header != null) {
            applyTheme();
        }
    }

    private void applyTheme() {
        Color panel = ColorUtil.getFromLaf(
                new String[]{
                        "Panel.background",
                        "MenuBar.background"
                },
                new Color(245, 246, 248)
        );

        Color accent = ColorUtil.accent(
                new Color(55, 110, 180)
        );

        Color foreground = ColorUtil.getFromLaf(
                new String[]{
                        "Label.foreground",
                        "Panel.foreground"
                },
                Color.BLACK
        );

        boolean dark = luminance(panel) < 0.42;

        Color background = ColorUtil.blend(
                panel,
                accent,
                dark ? 0.10f : 0.045f
        );

        hoverBackground = ColorUtil.blend(
                background,
                accent,
                dark ? 0.25f : 0.16f
        );

        setBackground(background);
        header.setBackground(background);

        menuLabel.setForeground(foreground);
        toggleButton.setForeground(foreground);
        toggleButton.repaint();
    }

    private static double luminance(Color color) {
        return 0.2126 * linear(color.getRed())
                + 0.7152 * linear(color.getGreen())
                + 0.0722 * linear(color.getBlue());
    }

    private static double linear(int channel) {
        double c = channel / 255.0;

        return c <= 0.04045
                ? c / 12.92
                : Math.pow((c + 0.055) / 1.055, 2.4);
    }

    /**
     * Dibuja un panel izquierdo con una flecha
     * que indica si hay que abrirlo o cerrarlo.
     */
    private final class ToggleIcon implements Icon {

        @Override
        public int getIconWidth() {
            return 20;
        }

        @Override
        public int getIconHeight() {
            return 18;
        }

        @Override
        public void paintIcon(
                Component component,
                Graphics graphics,
                int x,
                int y) {

            Graphics2D g = (Graphics2D) graphics.create();

            try {
                g.translate(x, y);

                g.setRenderingHint(
                        RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON
                );

                g.setStroke(new BasicStroke(
                        1.7f,
                        BasicStroke.CAP_ROUND,
                        BasicStroke.JOIN_ROUND
                ));

                g.setColor(toggleButton.getForeground());

                g.drawRoundRect(1, 2, 18, 14, 3, 3);
                g.drawLine(7, 2, 7, 16);

                if (expanded) {
                    // Menú abierto: flecha hacia la izquierda.
                    g.drawLine(15, 6, 11, 9);
                    g.drawLine(11, 9, 15, 12);
                } else {
                    // Menú cerrado: flecha hacia la derecha.
                    g.drawLine(11, 6, 15, 9);
                    g.drawLine(15, 9, 11, 12);
                }
            } finally {
                g.dispose();
            }
        }
    }
}
