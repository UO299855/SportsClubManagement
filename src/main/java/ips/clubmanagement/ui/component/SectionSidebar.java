package ips.clubmanagement.ui.component;

import ips.clubmanagement.ui.contract.NavMenuElement;
import ips.clubmanagement.ui.util.ColorUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Navegación lateral reutilizable para las áreas de socios y empleados.
 * No crea pantallas: utiliza las opciones y acciones de navegación existentes.
 */
public class SectionSidebar<T> extends JPanel {

    private static final Color BACKGROUND = new Color(23, 49, 75);
    private static final Color MUTED = new Color(167, 189, 207);
    private static final Color WHITE = new Color(245, 250, 255);
    private static final Color BORDER = new Color(53, 83, 110);

    private final Map<NavMenuElement<T>, NavigationButton> buttons =
            new LinkedHashMap<>();
    // Los permisos se recalculan al cambiar de usuario, no en cada clic.
    private T permissionsForUser;
    private boolean permissionsInitialized;

    private final JLabel initialsLabel = new RoundInitialsLabel();
    private final JLabel userNameLabel = new JLabel("Sin sesión");
    private final JLabel userInfoLabel = new JLabel("Selecciona un perfil");

    public SectionSidebar(List<NavMenuElement<T>> elements,
                          String areaTitle,
                          Function<NavMenuElement<T>, String> labelFor,
                          Consumer<NavMenuElement<T>> navigate,
                          Runnable backToLogin) {
        super(new BorderLayout());
        setBackground(BACKGROUND);
        setPreferredSize(new Dimension(240, 0));
        setMinimumSize(new Dimension(205, 0));

        JPanel brand = new JPanel();
        brand.setLayout(new BoxLayout(brand, BoxLayout.Y_AXIS));
        brand.setBackground(BACKGROUND);
        brand.setBorder(new EmptyBorder(20, 18, 18, 12));

        JLabel logo = new JLabel("CLUB  Management");
        logo.setFont(new Font("SansSerif", Font.BOLD, 16));
        logo.setForeground(WHITE);
        logo.setAlignmentX(Component.LEFT_ALIGNMENT);
        brand.add(logo);

        JLabel tagline = new JLabel("SISTEMA DE GESTIÓN");
        tagline.setFont(new Font("SansSerif", Font.BOLD, 9));
        tagline.setForeground(MUTED);
        tagline.setAlignmentX(Component.LEFT_ALIGNMENT);
        tagline.setBorder(new EmptyBorder(5, 0, 0, 0));
        brand.add(tagline);
        add(brand, BorderLayout.NORTH);

        JPanel menu = new JPanel();
        menu.setLayout(new BoxLayout(menu, BoxLayout.Y_AXIS));
        menu.setBackground(BACKGROUND);
        menu.setBorder(new EmptyBorder(24, 10, 15, 10));

        JLabel section = new JLabel(areaTitle.toUpperCase());
        section.setFont(new Font("SansSerif", Font.BOLD, 10));
        section.setForeground(MUTED);
        section.setBorder(new EmptyBorder(0, 9, 16, 0));
        section.setAlignmentX(Component.LEFT_ALIGNMENT);
        menu.add(section);

        for (NavMenuElement<T> element : elements) {
            NavigationButton button = new NavigationButton(
                    labelFor.apply(element), iconFor(labelFor.apply(element)));
            button.setAlignmentX(Component.LEFT_ALIGNMENT);
            button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
            button.setPreferredSize(new Dimension(215, 38));
            button.addActionListener(e -> navigate.accept(element));
            buttons.put(element, button);
            menu.add(button);
            menu.add(Box.createVerticalStrut(5));
        }
        menu.add(Box.createVerticalGlue());

        JScrollPane scroll = new JScrollPane(menu,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(BACKGROUND);
        scroll.setBackground(BACKGROUND);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        add(scroll, BorderLayout.CENTER);

        JPanel bottom = new JPanel();
        bottom.setLayout(new BoxLayout(bottom, BoxLayout.Y_AXIS));
        bottom.setBackground(BACKGROUND);
        bottom.setBorder(new EmptyBorder(12, 10, 14, 10));

        JButton logout = new JButton("Cambiar de usuario");
        logout.setFocusPainted(false);
        logout.setBorder(new EmptyBorder(10, 8, 10, 8));
        logout.setFont(new Font("SansSerif", Font.PLAIN, 12));
        logout.setForeground(MUTED);
        logout.setBackground(BACKGROUND);
        logout.setContentAreaFilled(false);
        logout.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        logout.setToolTipText("Volver a la pantalla de inicio de sesión");
        logout.setAlignmentX(Component.LEFT_ALIGNMENT);
        logout.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        logout.addActionListener(e -> backToLogin.run());
        bottom.add(logout);
        bottom.add(Box.createVerticalStrut(10));

        JPanel profile = new JPanel(new BorderLayout(9, 0));
        profile.setBackground(new Color(35, 66, 95));
        profile.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER, 1, true),
                new EmptyBorder(10, 10, 10, 10)));
        profile.setMaximumSize(new Dimension(Integer.MAX_VALUE, 66));
        profile.setPreferredSize(new Dimension(215, 66));
        profile.setAlignmentX(Component.LEFT_ALIGNMENT);

        initialsLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        initialsLabel.setForeground(BACKGROUND);
        initialsLabel.setOpaque(false);
        initialsLabel.setBackground(new Color(143, 185, 220));
        initialsLabel.setPreferredSize(new Dimension(34, 34));
        profile.add(initialsLabel, BorderLayout.WEST);

        JPanel userTexts = new JPanel(new GridLayout(2, 1, 0, 2));
        userTexts.setOpaque(false);
        userNameLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        userNameLabel.setForeground(WHITE);
        userInfoLabel.setFont(new Font("SansSerif", Font.PLAIN, 10));
        userInfoLabel.setForeground(MUTED);
        userTexts.add(userNameLabel);
        userTexts.add(userInfoLabel);
        profile.add(userTexts, BorderLayout.CENTER);
        bottom.add(profile);
        add(bottom, BorderLayout.SOUTH);
    }

    /** Sincroniza permisos, pestaña activa y perfil al cambiar de pantalla o usuario. */
    public void refresh(T user, NavMenuElement<T> selected, String name, String detail) {
        if (!permissionsInitialized || permissionsForUser != user) {
            permissionsForUser = user;
            permissionsInitialized = true;
            for (var entry : buttons.entrySet()) {
                entry.getValue().setEnabled(user != null && entry.getKey().isAvailable(user));
            }
        }
        for (var entry : buttons.entrySet()) {
            entry.getValue().setActive(entry.getKey() == selected);
        }
        userNameLabel.setText(name == null || name.isBlank() ? "Sin sesión" : name);
        userNameLabel.setToolTipText(userNameLabel.getText());
        userInfoLabel.setText(detail == null ? "" : detail);
        userInfoLabel.setToolTipText(userInfoLabel.getText());
        initialsLabel.setText(initials(name));
        repaint();
    }

    private static String initials(String name) {
        if (name == null || name.isBlank()) return "–";
        String[] words = name.trim().split("\\s+");
        String first = words[0].substring(0, 1);
        String last = words.length > 1 ? words[1].substring(0, 1) : "";
        return (first + last).toUpperCase();
    }

    private static Icon iconFor(String label) {
        String lower = label.toLowerCase(java.util.Locale.ROOT);
        String type = lower.contains("reserva") || lower.contains("cursillo")
                || lower.contains("horario") || lower.contains("ausencia")
                ? "calendar"
                : lower.contains("incidencia") || lower.contains("reparaci")
                ? "tool"
                : lower.contains("bono") || lower.contains("recibo")
                ? "ticket"
                : lower.contains("notific") ? "bell"
                : lower.contains("plano") || lower.contains("instalaci") ? "map"
                : "lines";
        return new SidebarIcon(type);
    }

    private static final class NavigationButton extends JButton {
        private boolean active;

        NavigationButton(String title, Icon icon) {
            super(title, icon);
            setFont(new Font("SansSerif", Font.PLAIN, 12));
            setForeground(WHITE);
            setHorizontalAlignment(SwingConstants.LEFT);
            setVerticalAlignment(SwingConstants.CENTER);
            setIconTextGap(12);
            setMargin(new Insets(0, 13, 0, 8));
            setBorder(new EmptyBorder(0, 12, 0, 7));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText(title);
        }

        @Override
        public void setEnabled(boolean enabled) {
            super.setEnabled(enabled);
            setForeground(enabled ? WHITE : new Color(110, 137, 159));
        }

        void setActive(boolean active) {
            this.active = active;
            setFont(getFont().deriveFont(active ? Font.BOLD : Font.PLAIN));
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            if (active) {
                Color accent = ColorUtil.accent(new Color(69, 128, 178));
                g.setColor(ColorUtil.blend(BACKGROUND, accent, 0.57f));
                g.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 9, 9));
                g.setColor(new Color(160, 203, 236));
                g.fillRoundRect(0, 3, 3, getHeight() - 6, 3, 3);
            } else if (isEnabled() && getModel().isRollover()) {
                g.setColor(new Color(40, 76, 106));
                g.fillRoundRect(0, 0, getWidth(), getHeight(), 9, 9);
            }
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    private static final class RoundInitialsLabel extends JLabel {
        RoundInitialsLabel() {
            super("–", SwingConstants.CENTER);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(getBackground());
            int diameter = Math.min(getWidth(), getHeight()) - 2;
            g.fillOval((getWidth() - diameter) / 2,
                    (getHeight() - diameter) / 2, diameter, diameter);
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    /** Iconos vectoriales simples: no dependen de imágenes ni librerías externas. */
    private static final class SidebarIcon implements Icon {
        private final String type;
        SidebarIcon(String type) { this.type = type; }
        public int getIconWidth() { return 15; }
        public int getIconHeight() { return 15; }

        @Override
        public void paintIcon(Component c, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.translate(x, y);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND,
                    BasicStroke.JOIN_ROUND));
            g.setColor(c.isEnabled() ? new Color(193, 215, 232) : new Color(91, 121, 144));
            switch (type) {
                case "calendar" -> {
                    g.drawRoundRect(2, 3, 11, 10, 2, 2);
                    g.drawLine(2, 6, 13, 6);
                    g.drawLine(5, 1, 5, 4);
                    g.drawLine(10, 1, 10, 4);
                }
                case "ticket" -> {
                    g.drawRoundRect(1, 3, 13, 9, 3, 3);
                    g.drawLine(8, 4, 8, 11);
                }
                case "tool" -> {
                    g.drawLine(3, 12, 12, 3);
                    g.drawLine(3, 3, 12, 12);
                    g.drawOval(1, 10, 4, 4);
                }
                case "map" -> {
                    g.drawRect(2, 2, 11, 11);
                    g.drawLine(6, 2, 6, 13);
                    g.drawLine(10, 2, 10, 13);
                }
                case "bell" -> {
                    g.drawArc(3, 2, 9, 10, 5, 170);
                    g.drawLine(3, 11, 12, 11);
                    g.drawLine(6, 13, 9, 13);
                }
                default -> {
                    g.drawRoundRect(2, 2, 11, 11, 2, 2);
                    g.drawLine(5, 6, 11, 6);
                    g.drawLine(5, 9, 11, 9);
                }
            }
            g.dispose();
        }
    }
}
