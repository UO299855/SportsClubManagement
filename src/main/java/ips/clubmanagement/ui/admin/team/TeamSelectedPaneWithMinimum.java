
package ips.clubmanagement.ui.admin.team;

import ips.clubmanagement.ui.util.DialogUtil;

import javax.swing.*;
import java.awt.Toolkit;
import java.util.List;
import java.util.function.Function;

public class TeamSelectedPaneWithMinimum<T> extends TeamSelectedPane<T> {
    private final int minLeftOut;

    public TeamSelectedPaneWithMinimum(String title, boolean scroll, int minLeftOut) {
        super(title, scroll);
        if (minLeftOut < 0) {
            throw new IllegalArgumentException("minLeftOut cannot be negative");
        }
        this.minLeftOut = minLeftOut;
    }

    public TeamSelectedPaneWithMinimum(String title, int minLeftOut) {
        this(title, false, minLeftOut);
    }

    @Override
    public boolean select(T choice, boolean selected) {
        if (selected && !selectedChoices.contains(choice)
                && totalChoices.size() - selectedChoices.size() <= minLeftOut) {
            Toolkit.getDefaultToolkit().beep();
            // To visually cancel the choice immediately
            SwingUtilities.invokeLater(() -> {
                DialogUtil.showInfo(
                        String.format("Debe dejar al menos %d opción(es) sin seleccionar.", minLeftOut),
                        "Límite alcanzado"
                );
            });
            return false;
        }

        boolean result = super.select(choice, selected);
        updateTitleWithStatus();
        return result;
    }

    @Override
    public void fill(List<T> choices, Function<T, String> naming) {
        if (minLeftOut > choices.size()) {
            throw new IllegalArgumentException(
                    String.format("minLeftOut (%d) > available choices (%d)",
                            minLeftOut, choices.size())
            );
        }
        super.fill(choices, naming);
        updateTitleWithStatus();
    }

    private void updateTitleWithStatus() {
        int selected = selectedChoices.size();
        int total = totalChoices.size();
        setTitle(String.format("%s (%d/%d) — escoja hasta %d",
                baseTitle, selected, total, total - this.minLeftOut));
    }

    public boolean isMinimumMet() {
        return totalChoices.size() - selectedChoices.size() >= minLeftOut;
    }

    public int getRemainingToMinimum() {
        return Math.max(0, minLeftOut - (totalChoices.size() - selectedChoices.size()));
    }
}
