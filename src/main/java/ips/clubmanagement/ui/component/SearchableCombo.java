package ips.clubmanagement.ui.component;

import ips.clubmanagement.ui.util.ComboUtil;
import javafx.application.Platform;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.*;
import java.util.function.Function;

public class SearchableCombo<T> extends JComboBox<T> {

    private List<T> masterList;
    private Set<T> selectedSet = new HashSet<>();
    private final Function<T, String> displayNameFunc;
    private final DefaultComboBoxModel<T> model;


    public SearchableCombo(List<T> items, Function<T, String> displayNameFunc) {
        this.model = new DefaultComboBoxModel<>();
        setModel(model);

        this.masterList = new ArrayList<>(items);
        this.displayNameFunc = displayNameFunc;

        setEditable(true);
        setupRenderer();
        setupListeners();
        setChoices(this.masterList);
    }

    public SearchableCombo(Function<T, String> displayNameFunc) {
        this(List.of(), displayNameFunc);
    }

    public void setChoices(Collection<T> newChoices) {
        ComboUtil.deselectCombo(this);
        this.masterList = new ArrayList<>(newChoices);
        this.selectedSet.clear();
        this.selectedSet.addAll(masterList);
        resetModel();
        Platform.runLater((() ->setPreferredSize(getPreferredSize())));
    }

    private void setupRenderer() {
        setRenderer((list, value, index, isSelected, cellHasFocus) -> {
            JLabel label = new JLabel();
            if(!this.selectedSet.contains(value)) {
                label.setOpaque(false);
                return label;
            }
            if (value != null) {
                label.setText(displayNameFunc.apply(value));
            }
            if (isSelected) {
                label.setBackground(list.getSelectionBackground());
                label.setForeground(list.getSelectionForeground());
                label.setOpaque(true);
            }
            return label;
        });
    }

    private void setupListeners() {
        JTextField editor = (JTextField) getEditor().getEditorComponent();
        editor.getDocument().addDocumentListener(new FilterListener(editor));
        // Allows selection with the enter key
        editor.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER && getItemCount() > 0) {
                    setSelectedIndex(0);
                }
            }
        });
    }

    private void resetModel() {
        model.removeAllElements();
        model.addAll(this.selectedSet);
        revalidate();
        repaint();
    }

    public T getSelectedObject() {
        return ComboUtil.getSelected(this);
    }

    private class FilterListener implements DocumentListener{

        private final JTextField editor;
        private boolean isFiltering = false;

        public FilterListener(JTextField editor) {
            this.editor = editor;
        }

        @Override
        public void insertUpdate(DocumentEvent e) { filter(); }
        @Override
        public void removeUpdate(DocumentEvent e) { filter(); }
        @Override
        public void changedUpdate(DocumentEvent e) { filter(); }

        private void filter() {
            if (isFiltering) return;

            SwingUtilities.invokeLater(() -> {
                isFiltering = true;
                String text = editor.getText();

                int prevChoiceN = selectedSet.size();
                selectedSet = filterChoices(text);

                if(prevChoiceN != selectedSet.size()){
                    hidePopup();
                    resetModel();
                }
                editor.setText(text); // Preserves the text the user types
                if (!selectedSet.isEmpty() && !text.isEmpty()) {
                    showPopup();
                }
                isFiltering = false;
            });
        }

        private Set<T> filterChoices(String text) {
            return new HashSet<>(
                    masterList
                    .stream()
                    .filter(
                    choice -> displayNameFunc.apply(choice).toLowerCase().contains(
                            text.trim().toLowerCase()
                    )).toList()
            );
        }
    }
}