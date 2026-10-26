package ips.clubmanagement.ui.admin.team;

import ips.clubmanagement.ui.util.PanelUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

public class TeamSelectedPane<T> extends JPanel {

    private JButton toggleButton;
    private JPanel contentPanel;
    private JScrollPane scrollPane;

    protected List<T> totalChoices;
    protected final List<T> selectedChoices;
    protected final String baseTitle;
    private boolean collapsed = false;
    private JLabel titleLabel;

    public TeamSelectedPane(String title) {
        this(title,true);
    }

    public TeamSelectedPane(String title, boolean scroll) {
        this.baseTitle = title;
        this.selectedChoices = new ArrayList<>();

        setLayout(new BorderLayout());
        initComponents(scroll);
        updateTitle();
    }

    private void initComponents(boolean scroll) {
        // Header expand/collapse button
        JPanel headerPanel = new JPanel(new BorderLayout(8, 0));
        headerPanel.setBorder(BorderFactory.createEmptyBorder(12, 8, 8, 8));

        toggleButton = new JButton("▼");
        toggleButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        toggleButton.setPreferredSize(new Dimension(24, 24));
        toggleButton.setFocusPainted(false);
        toggleButton.addActionListener(e -> toggleCollapsed());

        this.titleLabel = new JLabel();

        headerPanel.add(toggleButton, BorderLayout.WEST);
        headerPanel.add(titleLabel, BorderLayout.CENTER);
        //headerPanel.setBorder(new LineBorder(Color.black,1));

        // Content
        contentPanel = PanelUtil.panelBoxY();
        contentPanel.setBorder(new EmptyBorder(0,20,10,0));

        if(scroll) {
            scrollPane = new JScrollPane(contentPanel);
            scrollPane.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0,
                    UIManager.getColor("Component.borderColor")));
            add(scrollPane, BorderLayout.CENTER);
        } else {
            scrollPane = new JScrollPane();
            add(contentPanel, BorderLayout.CENTER);
        }

        add(headerPanel, BorderLayout.NORTH);
    }

    private void toggleCollapsed() {
        setCollapsed(!collapsed);
    }

    private void updateTitle() {
        String titleText = String.format(
                "%s (%d/%d)",
                this.baseTitle,
                this.selectedChoices.size(),
                this.totalChoices != null ? this.totalChoices.size() : 0
        );
        titleLabel.setText(titleText);
    }

    public List<T> getSelectedChoices() {
        return List.copyOf(this.selectedChoices);
    }

    public void fill(List<T> choices, Function<T, String> naming) {
        contentPanel.removeAll();
        this.totalChoices = List.copyOf(choices);
        this.selectedChoices.clear();

        for(T choice : choices) {
            String name = naming.apply(choice);
            contentPanel.add(new TeamSelectedOption<>(choice, this, name));
        }

        contentPanel.add(Box.createVerticalGlue());
        updateTitle();
        revalidate();
        repaint();
    }

    public boolean select(T choice, boolean selected) {
        if(selected) {
            if (!this.selectedChoices.contains(choice)) {
                this.selectedChoices.add(choice);
            }
        } else {
            this.selectedChoices.remove(choice);
        }
        updateTitle();
        return true;
    }

    public void setCollapsed(boolean collapsed) {
        this.collapsed = collapsed;
        scrollPane.setVisible(!collapsed);
        contentPanel.setVisible(!collapsed);
        toggleButton.setText(collapsed ? "▶" : "▼");
        revalidate();
        repaint();
    }

    public boolean isCollapsed() {
        return collapsed;
    }

    protected void setTitle(String title) {
        titleLabel.setText(title);
    }
}