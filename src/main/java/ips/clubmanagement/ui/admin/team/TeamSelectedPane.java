package ips.clubmanagement.ui.admin.team;
import org.jdesktop.swingx.JXTaskPane;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

public class TeamSelectedPane<T> extends JXTaskPane {

    private List<T> totalChoices;
    private List<T> selectedChoices;
    private String baseTitle;

    public TeamSelectedPane(String title) {
        setTitle(title);
        this.baseTitle = title;
        this.selectedChoices = new ArrayList<>();

        this.setAnimated(false);
    }

    private void updateTitle() {
        setTitle(String.format(
                "%s (%d/%d)",
                this.baseTitle,
                this.selectedChoices.size(),
                this.totalChoices.size()
        ));
    }

    List<T> getSelectedChoices() {
        return List.copyOf(this.selectedChoices);
    }

    void fill(List<T> choices, Function<T, String> naming) {
        this.removeAll();
        this.totalChoices = List.copyOf(choices);
        this.selectedChoices.clear();
        for(T choice : choices) {
            String name = naming.apply(choice);
            add(new TeamSelectedOption<T>(choice, this, name));
        }
        updateTitle();
    }

    void select(T choice, boolean selected) {
        if(selected) {
            this.selectedChoices.add(choice);
        } else {
            this.selectedChoices.remove(choice);
        }
        updateTitle();
    }

    @Override
    public void setCollapsed(boolean collapsed) {
        super.setCollapsed(collapsed);
        // Immediate collapsing
        if (this.getParent() != null) {
            this.getParent().revalidate();
            this.getParent().repaint();
        }
    }
}
