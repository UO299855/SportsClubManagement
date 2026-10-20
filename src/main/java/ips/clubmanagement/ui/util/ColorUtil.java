package ips.clubmanagement.ui.util;

import javax.swing.UIManager;
import java.awt.Color;

public class ColorUtil {

    private ColorUtil() {
        // Utility class, not meant to be instantiated
    }

    /**
     * Returns the color registered under the given key in the current Look and Feel,
     * or the fallback if the key is not defined.
     */
    public static Color getFromLaf(String key, Color fallback) {
        Color color = UIManager.getColor(key);
        return color != null ? color : fallback;
    }

    /**
     * Returns the first non-null color found among the given keys in the current
     * Look and Feel, or the fallback if none of them is defined.
     */
    public static Color getFromLaf(String[] keys, Color fallback) {
        for (String key : keys) {
            Color color = UIManager.getColor(key);
            if (color != null) {
                return color;
            }
        }
        return fallback;
    }

    /**
     * Returns a copy of the color with the given alpha (0-255).
     */
    public static Color withAlpha(Color color, int alpha) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
    }

    /**
     * Linearly interpolates between two colors. t = 0 returns a, t = 1 returns b.
     * The alpha of a is kept.
     */
    public static Color blend(Color a, Color b, float t) {
        float inv = 1f - t;
        return new Color(
                Math.round(a.getRed() * inv + b.getRed() * t),
                Math.round(a.getGreen() * inv + b.getGreen() * t),
                Math.round(a.getBlue() * inv + b.getBlue() * t),
                a.getAlpha());
    }

    /**
     * Returns the accent color of the current Look and Feel, or the fallback.
     */
    public static Color accent(Color fallback) {
        return getFromLaf(
                new String[] {"Component.accentColor", "Actions.Blue", "Button.default.background", "textHighlight"},
                fallback);
    }
}