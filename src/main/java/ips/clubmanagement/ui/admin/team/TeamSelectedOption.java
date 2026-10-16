package ips.clubmanagement.ui.admin.team;

import javax.swing.*;

public class TeamSelectedOption<T> extends JCheckBox {

    private T choice;

    public TeamSelectedOption(T choice, TeamSelectedPane selection, String text) {
        this.choice = choice;
        setText(text);
        addActionListener((e) -> {
            selection.select(this.choice, this.isSelected());
        });
    }
}
