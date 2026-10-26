package ips.clubmanagement.ui.util;

import javax.swing.*;
import java.awt.*;
import java.util.Collection;
import java.util.function.Consumer;
import java.util.function.Function;

public class ComboUtil {

    /**
     * Modifies the way elements are displayed in a given combobox
     * @param comboBox The combobox we wish to modify
     * @param displayFunction The function that maps stored objects to their display names
     * @param <T> Type of objects stored in the combobox
     */
    public static <T> void setComboBoxDisplay(JComboBox<T> comboBox, Function<T, String> displayFunction) {
        comboBox.setRenderer(new DefaultListCellRenderer() {
            @SuppressWarnings("unchecked")
            @Override
            public Component getListCellRendererComponent(JList<?> list,
                Object value, int index, boolean isSelected, boolean cellHasFocus) {

                // Keep default visual behavior
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);

                // If the value is not null, we apply the given function to get the display alias
                if (value != null) {
                    T item = (T) value;
                    setText(displayFunction.apply(item));
                }
                return this;
            }
        });
    }

    /**
     * Wraps the cast to get a combo-box's selected item
     * @param combo The combo from which we want the selected item
     * @return The selected item, if present, or null otherwise
     * @param <E> Type of the combobox
     */
    public static <E> E getSelected(JComboBox<E> combo) {
        return combo.getItemCount() == 0
                ? null
                : combo.getItemAt(combo.getSelectedIndex());
    }

    public static <E> JComboBox<E> comboFromValues(Collection<E> values) {
        JComboBox<E> combo = new JComboBox<>();
        DefaultComboBoxModel<E> model = new DefaultComboBoxModel<>();
        model.addAll(values);
        combo.setModel(model);
        return combo;
    }

    public static <E> void resetComboValues(JComboBox<E> combo, Collection<E> newValues) {
        DefaultComboBoxModel<E> model = new DefaultComboBoxModel<>();
        model.addAll(newValues);
        combo.setModel(model);
    }

    public static <E> JComboBox<E> comboFromValues(Collection<E> values, E defaultChoice) {
        if(!values.contains(defaultChoice)) values.add(defaultChoice);
        JComboBox<E> combo = new JComboBox<>();
        DefaultComboBoxModel<E> model = new DefaultComboBoxModel<>();
        model.addAll(values);
        combo.setModel(model);
        combo.setSelectedItem(defaultChoice);
        return combo;
    }

    public static <T> void onSelect(JComboBox<T> combo, Consumer<T> action) {
        combo.addActionListener((event) ->
            action.accept(getSelected(combo))
        );
    }

    public static void deselectCombo(JComboBox<?> combo) {
        combo.setSelectedIndex(-1);
    }

    public static <T> void selectCombo(JComboBox<T> combo, T choice) {
        if (choice == null) {
            combo.setSelectedIndex(-1);
            return;
        }

        ComboBoxModel<T> model = combo.getModel();
        for (int i = 0; i < model.getSize(); i++) {
            T item = model.getElementAt(i);
            if (choice.equals(item)) {
                combo.setSelectedIndex(i);
                return;
            }
        }
    }
}
