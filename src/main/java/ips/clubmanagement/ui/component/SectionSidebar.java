package ips.clubmanagement.ui.component;

import ips.clubmanagement.ui.contract.NavMenuElement;
import ips.clubmanagement.ui.util.ColorUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.ArrayList;
import java.util.Collections;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Menú lateral que utiliza los colores del Look and Feel activo.
 * No modifica la navegación ni los permisos definidos en las pantallas.
 */
public class SectionSidebar<T> extends JPanel {

    private final Map<NavMenuElement<T>, NavigationButton> buttons =
            new LinkedHashMap<>();

    /** Grupos definidos en main mediante AbstractIntermediateMenu. */
    private final Map<NavMenuElement<T>, GroupBlock> groups = new LinkedHashMap<>();

    private T permissionsForUser;
    private boolean permissionsInitialized;

    private JPanel brand;
    private JPanel menu;
    private JPanel bottom;
    private JPanel profile;
    private JScrollPane scroll;
    private JLabel logo;
    private JLabel tagline;
    private JLabel section;
    private JButton logout;

    private final JLabel initialsLabel = new RoundInitialsLabel();
    private final JLabel userNameLabel = new JLabel("Sin sesión");
    private final JLabel userInfoLabel = new JLabel("Selecciona un perfil");

    private Color sidebarBackground = new Color(240, 242, 246);
    private Color textColor = Color.BLACK;
    private Color mutedColor = Color.DARK_GRAY;
    private Color disabledColor = Color.GRAY;
    private Color hoverColor = new Color(225, 230, 240);
    private Color selectionColor = new Color(208, 224, 247);
    private Color selectionTextColor = Color.BLACK;
    private Color accentColor = new Color(55, 110, 180);

    public SectionSidebar(List<NavMenuElement<T>> elements,
                          String areaTitle,
                          Function<NavMenuElement<T>, String> labelFor,
                          Function<NavMenuElement<T>, List<NavMenuElement<T>>> childrenFor,
                          Consumer<NavMenuElement<T>> navigate,
                          Runnable backToLogin) {
        super(new BorderLayout());
        setPreferredSize(new Dimension(240, 0));
        setMinimumSize(new Dimension(205, 0));

        brand = new JPanel();
        brand.setLayout(new BoxLayout(brand, BoxLayout.Y_AXIS));
        brand.setBorder(new EmptyBorder(20, 18, 18, 12));

        logo = new JLabel("CLUB  Management");
        logo.setFont(new Font("SansSerif", Font.BOLD, 16));
        logo.setAlignmentX(Component.LEFT_ALIGNMENT);
        brand.add(logo);

        tagline = new JLabel("SISTEMA DE GESTIÓN");
        tagline.setFont(new Font("SansSerif", Font.BOLD, 9));
        tagline.setAlignmentX(Component.LEFT_ALIGNMENT);
        tagline.setBorder(new EmptyBorder(5, 0, 0, 0));
        brand.add(tagline);
        add(brand, BorderLayout.NORTH);

        menu = new JPanel();
        menu.setLayout(new BoxLayout(menu, BoxLayout.Y_AXIS));
        menu.setBorder(new EmptyBorder(24, 10, 15, 10));

        section = new JLabel(areaTitle.toUpperCase(Locale.ROOT));
        section.setFont(new Font("SansSerif", Font.BOLD, 10));
        section.setBorder(new EmptyBorder(0, 9, 16, 0));
        section.setAlignmentX(Component.LEFT_ALIGNMENT);
        menu.add(section);

        // Recibir la jerarquía ORIGINAL; no aplanar los submenús de main.
        buildMenu(elements, menu, 0, labelFor, childrenFor, navigate);
        updateGroupHeights();
        menu.add(Box.createVerticalGlue());

        scroll = new JScrollPane(menu,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(new EmptyBorder(0, 0, 0, 0));
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        add(scroll, BorderLayout.CENTER);

        bottom = new JPanel();
        bottom.setLayout(new BoxLayout(bottom, BoxLayout.Y_AXIS));
        bottom.setBorder(new EmptyBorder(12, 10, 14, 10));

        logout = new JButton("Cambiar de usuario");
        logout.setFocusPainted(false);
        logout.setBorder(new EmptyBorder(10, 8, 10, 8));
        logout.setFont(new Font("SansSerif", Font.PLAIN, 12));
        logout.setContentAreaFilled(false);
        logout.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        logout.setToolTipText("Volver a la pantalla de inicio de sesión");
        logout.setAlignmentX(Component.LEFT_ALIGNMENT);
        logout.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        logout.addActionListener(event -> backToLogin.run());
        bottom.add(logout);
        bottom.add(Box.createVerticalStrut(10));

        profile = new JPanel(new BorderLayout(9, 0));
        profile.setMaximumSize(new Dimension(Integer.MAX_VALUE, 66));
        profile.setPreferredSize(new Dimension(215, 66));
        profile.setAlignmentX(Component.LEFT_ALIGNMENT);

        initialsLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        initialsLabel.setOpaque(false);
        initialsLabel.setPreferredSize(new Dimension(34, 34));
        profile.add(initialsLabel, BorderLayout.WEST);

        JPanel userTexts = new JPanel(new GridLayout(2, 1, 0, 2));
        userTexts.setOpaque(false);
        userNameLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        userInfoLabel.setFont(new Font("SansSerif", Font.PLAIN, 10));
        userTexts.add(userNameLabel);
        userTexts.add(userInfoLabel);
        profile.add(userTexts, BorderLayout.CENTER);
        bottom.add(profile);
        add(bottom, BorderLayout.SOUTH);

        applyThemeColors();
    }

    /** Construye recursivamente solo los grupos que existen en main. */
    private void buildMenu(
            List<NavMenuElement<T>> elements,
            JPanel container,
            int depth,
            Function<NavMenuElement<T>, String> labelFor,
            Function<NavMenuElement<T>, List<NavMenuElement<T>>> childrenFor,
            Consumer<NavMenuElement<T>> navigate) {

        for (NavMenuElement<T> element : elements) {
            List<NavMenuElement<T>> children = childrenFor.apply(element);
            boolean grouped = children != null && !children.isEmpty();
            String label = labelFor.apply(element);
            if (grouped && label.endsWith("...")) {
                label = label.substring(0, label.length() - 3);
            }

            NavigationButton button = new NavigationButton(label, iconFor(label), grouped, depth);
            button.setAlignmentX(Component.LEFT_ALIGNMENT);
            button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
            button.setPreferredSize(new Dimension(215, 38));
            buttons.put(element, button);
            container.add(button);
            container.add(Box.createVerticalStrut(depth == 0 ? 5 : 3));

            if (grouped) {
                JPanel childContainer = new JPanel();
                childContainer.setLayout(new BoxLayout(childContainer, BoxLayout.Y_AXIS));
                childContainer.setOpaque(false);
                childContainer.setAlignmentX(Component.LEFT_ALIGNMENT);
                childContainer.setMaximumSize(new Dimension(Integer.MAX_VALUE, 0));
                childContainer.setVisible(false);

                GroupBlock group = new GroupBlock(button, childContainer, children);
                groups.put(element, group);
                button.addActionListener(event -> setGroupExpanded(group, !group.expanded));
                container.add(childContainer);

                buildMenu(children, childContainer, depth + 1,
                        labelFor, childrenFor, navigate);
            } else {
                button.addActionListener(event -> navigate.accept(element));
            }
        }
    }

    /** Pulsar un grupo no navega: solo muestra u oculta sus subopciones. */
    private void setGroupExpanded(GroupBlock group, boolean expanded) {
        group.expanded = expanded;
        group.childrenPanel.setVisible(expanded);
        group.button.setExpanded(expanded);
        updateGroupHeights();
        menu.revalidate();
        scroll.revalidate();
        repaint();
    }

    /** Cada nuevo usuario comienza con los grupos internos contraídos. */
    public void resetGroups() {
        for (GroupBlock group : groups.values()) {
            group.expanded = false;
            group.childrenPanel.setVisible(false);
            group.button.setExpanded(false);
        }
        updateGroupHeights();
        menu.revalidate();
        repaint();
    }

    /** Evita que BoxLayout estire los submenús y desplace los demás botones. */
    private void updateGroupHeights() {
        List<GroupBlock> ordered = new ArrayList<>(groups.values());
        Collections.reverse(ordered);
        for (GroupBlock group : ordered) {
            JPanel panel = group.childrenPanel;
            panel.setMaximumSize(new Dimension(
                    Integer.MAX_VALUE, panel.getPreferredSize().height));
        }
    }

    private final class GroupBlock {
        private final NavigationButton button;
        private final JPanel childrenPanel;
        private final List<NavMenuElement<T>> descendants;
        private boolean expanded;

        private GroupBlock(NavigationButton button,
                           JPanel childrenPanel,
                           List<NavMenuElement<T>> descendants) {
            this.button = button;
            this.childrenPanel = childrenPanel;
            this.descendants = descendants;
        }
    }

    /** Indica si un grupo contiene la opción activa, incluso con subgrupos. */
    private boolean containsSelected(GroupBlock group, NavMenuElement<T> selected) {
        if (selected == null) return false;
        if (group.descendants.contains(selected)) return true;
        for (NavMenuElement<T> descendant : group.descendants) {
            GroupBlock nested = groups.get(descendant);
            if (nested != null && containsSelected(nested, selected)) return true;
        }
        return false;
    }

    /** FlatLaf.updateUI() invokes this method when switching theme */
    @Override
    public void updateUI() {
        super.updateUI();
        // Durante el constructor de JPanel estos componentes aún no existen.
        if (brand != null) {
            applyThemeColors();
        }
    }

    private void applyThemeColors() {
        Color panel = ColorUtil.getFromLaf(
                new String[]{"Panel.background", "MenuBar.background"},
                new Color(245, 246, 248));
        Color foreground = ColorUtil.getFromLaf(
                new String[]{"Label.foreground", "Panel.foreground"},
                Color.BLACK);
        Color accent = ColorUtil.accent(new Color(55, 110, 180));
        boolean dark = luminance(panel) < 0.42;

        // Tintados muy suaves que respetan los colores de cada tema.
        sidebarBackground = solid(ColorUtil.blend(panel, accent, dark ? 0.10f : 0.045f));
        accentColor = solid(accent);
        textColor = readable(foreground, sidebarBackground, 4.5);
        mutedColor = readable(ColorUtil.blend(textColor, sidebarBackground, 0.30f),
                sidebarBackground, 4.5);
        disabledColor = solid(ColorUtil.getFromLaf(
                new String[]{"Label.disabledForeground", "Button.disabledText"},
                ColorUtil.blend(textColor, sidebarBackground, 0.50f)));
        hoverColor = solid(ColorUtil.blend(sidebarBackground, accent, dark ? 0.25f : 0.16f));

        Color lafSelection = ColorUtil.getFromLaf(
                new String[]{"List.selectionBackground", "Tree.selectionBackground"},
                ColorUtil.blend(sidebarBackground, accent, dark ? 0.40f : 0.24f));
        selectionColor = solid(lafSelection);
        Color lafSelectionText = ColorUtil.getFromLaf(
                new String[]{"List.selectionForeground", "Tree.selectionForeground"}, textColor);
        selectionTextColor = readable(lafSelectionText, selectionColor, 4.5);

        Color border = solid(ColorUtil.getFromLaf(
                new String[]{"Component.borderColor", "Separator.foreground"},
                ColorUtil.blend(textColor, sidebarBackground, 0.80f)));
        Color profileBackground = solid(ColorUtil.blend(
                sidebarBackground, accent, dark ? 0.16f : 0.08f));
        Color avatarBackground = solid(ColorUtil.blend(
                sidebarBackground, accent, dark ? 0.50f : 0.30f));

        setBackground(sidebarBackground);
        brand.setBackground(sidebarBackground);
        menu.setBackground(sidebarBackground);
        bottom.setBackground(sidebarBackground);
        scroll.setBackground(sidebarBackground);
        scroll.getViewport().setBackground(sidebarBackground);

        logo.setForeground(textColor);
        tagline.setForeground(mutedColor);
        section.setForeground(mutedColor);
        logout.setForeground(textColor);
        logout.setBackground(sidebarBackground);
        logout.setContentAreaFilled(false);
        userNameLabel.setForeground(textColor);
        userInfoLabel.setForeground(mutedColor);

        profile.setBackground(profileBackground);
        profile.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(border, 1, true),
                new EmptyBorder(10, 10, 10, 10)));
        initialsLabel.setBackground(avatarBackground);
        initialsLabel.setForeground(readable(textColor, avatarBackground, 4.5));

        for (NavigationButton button : buttons.values()) {
            button.applyColors();
        }
        repaint();
    }

    private static Color solid(Color color) {
        // Evita ColorUIResource para que FlatLaf no sobrescriba el color
        // establecido explícitamente cuando actualiza cada componente.
        return new Color(color.getRed(), color.getGreen(), color.getBlue());
    }

    private static double luminance(Color c) {
        return (0.2126 * linear(c.getRed())
                + 0.7152 * linear(c.getGreen())
                + 0.0722 * linear(c.getBlue()));
    }

    private static double linear(int channel) {
        double c = channel / 255.0;
        return c <= 0.04045 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    }

    private static double contrast(Color a, Color b) {
        double x = luminance(a);
        double y = luminance(b);
        return (Math.max(x, y) + 0.05) / (Math.min(x, y) + 0.05);
    }

    private static Color readable(Color preferred, Color background, double minimum) {
        if (contrast(preferred, background) >= minimum) return solid(preferred);
        Color black = Color.BLACK;
        Color white = Color.WHITE;
        return contrast(black, background) >= contrast(white, background) ? black : white;
    }

    /** Mantiene el comportamiento original de permisos y navegación. */
    public void refresh(T user, NavMenuElement<T> selected, String name, String detail) {
        if (!permissionsInitialized || permissionsForUser != user) {
            permissionsForUser = user;
            permissionsInitialized = true;
            for (Map.Entry<NavMenuElement<T>, NavigationButton> entry : buttons.entrySet()) {
                entry.getValue().setEnabled(
                        user != null && entry.getKey().isAvailable(user));
            }
        }
        for (Map.Entry<NavMenuElement<T>, NavigationButton> entry : buttons.entrySet()) {
            entry.getValue().setActive(entry.getKey() == selected);
        }
        for (GroupBlock group : groups.values()) {
            group.button.setGroupHasSelection(containsSelected(group, selected));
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
        return (first + last).toUpperCase(Locale.ROOT);
    }

    private static Icon iconFor(String label) {
        String lower = label.toLowerCase(Locale.ROOT);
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

    private final class NavigationButton extends JButton {
        private boolean active;
        private boolean expanded;
        private boolean groupHasSelection;
        private final boolean group;

        NavigationButton(String title, Icon icon, boolean group, int depth) {
            super(title, icon);
            this.group = group;
            setFont(new Font("SansSerif", Font.PLAIN, 12));
            setHorizontalAlignment(SwingConstants.LEFT);
            setVerticalAlignment(SwingConstants.CENTER);
            setIconTextGap(12);
            setMargin(new Insets(0, 13, 0, 8));
            setBorder(new EmptyBorder(0, 12 + Math.min(depth, 3) * 12, 0, group ? 25 : 7));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText(title);
            if (group) updateGroupAccessibility();
        }

        private void setExpanded(boolean expanded) {
            this.expanded = expanded;
            updateGroupAccessibility();
            repaint();
        }

        private void updateGroupAccessibility() {
            if (group) {
                String action = expanded ? "Contraer " : "Desplegar ";
                getAccessibleContext().setAccessibleName(action + getText());
                setToolTipText(action + getText());
            }
        }

        private void setGroupHasSelection(boolean groupHasSelection) {
            this.groupHasSelection = groupHasSelection;
            applyColors();
        }

        @Override
        public void setEnabled(boolean enabled) {
            super.setEnabled(enabled);
            applyColors();
        }

        void setActive(boolean active) {
            this.active = active;
            setFont(getFont().deriveFont(active || group ? Font.BOLD : Font.PLAIN));
            applyColors();
        }

        void applyColors() {
            setForeground(!isEnabled() ? disabledColor
                    : active ? selectionTextColor
                    : groupHasSelection ? accentColor : textColor);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            try {
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                if (active) {
                    g.setColor(selectionColor);
                    g.fill(new RoundRectangle2D.Float(
                            0, 0, getWidth(), getHeight(), 9, 9));
                    g.setColor(accentColor);
                    g.fillRoundRect(0, 3, 3, Math.max(0, getHeight() - 6), 3, 3);
                } else if (isEnabled() && getModel().isRollover()) {
                    g.setColor(hoverColor);
                    g.fillRoundRect(0, 0, getWidth(), getHeight(), 9, 9);
                }
                if (group) {
                    g.setStroke(new BasicStroke(1.8f,
                            BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g.setColor(getForeground());
                    int x = getWidth() - 20;
                    int y = getHeight() / 2;
                    if (expanded) {
                        g.drawLine(x - 4, y - 2, x, y + 2);
                        g.drawLine(x, y + 2, x + 4, y - 2);
                    } else {
                        g.drawLine(x - 2, y - 4, x + 2, y);
                        g.drawLine(x + 2, y, x - 2, y + 4);
                    }
                }
            } finally {
                g.dispose();
            }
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
            try {
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(getBackground());
                int diameter = Math.min(getWidth(), getHeight()) - 2;
                g.fillOval((getWidth() - diameter) / 2,
                        (getHeight() - diameter) / 2, diameter, diameter);
            } finally {
                g.dispose();
            }
            super.paintComponent(graphics);
        }
    }

    private static final class SidebarIcon implements Icon {
        private final String type;

        SidebarIcon(String type) {
            this.type = type;
        }

        @Override
        public int getIconWidth() { return 15; }

        @Override
        public int getIconHeight() { return 15; }

        @Override
        public void paintIcon(Component c, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            try {
                g.translate(x, y);
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND,
                        BasicStroke.JOIN_ROUND));
                g.setColor(c.getForeground());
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
            } finally {
                g.dispose();
            }
        }
    }
}
