package ips.clubmanagement.ui.util;

import javax.swing.*;
import java.awt.*;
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
}
