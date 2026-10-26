package ips.clubmanagement.ui.util;

import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;

public class DecimalDocumentFilter extends DocumentFilter {

    @Override
    public void insertString(
            FilterBypass fb,
            int offset,
            String string,
            AttributeSet attr) throws BadLocationException {

        if (string == null) {
            return;
        }

        String currentText = fb.getDocument().getText(
                0,
                fb.getDocument().getLength()
        );

        String newText =
                currentText.substring(0, offset)
                        + string
                        + currentText.substring(offset);

        if (isValidDecimalInput(newText)) {
            fb.insertString(offset, string, attr);
        }
    }

    @Override
    public void replace(
            FilterBypass fb,
            int offset,
            int length,
            String text,
            AttributeSet attrs) throws BadLocationException {

        String currentText = fb.getDocument().getText(
                0,
                fb.getDocument().getLength()
        );

        String newText =
                currentText.substring(0, offset)
                        + (text == null ? "" : text)
                        + currentText.substring(offset + length);

        if (isValidDecimalInput(newText)) {
            fb.replace(offset, length, text, attrs);
        }
    }

    @Override
    public void remove(
            FilterBypass fb,
            int offset,
            int length) throws BadLocationException {

        fb.remove(offset, length);
    }

    private boolean isValidDecimalInput(String text) {
        if (text.isEmpty()) {
            return true;
        }

        return text.matches("\\d*(\\.\\d*)?");
    }
}