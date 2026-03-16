package com.library;

import javax.swing.*;
import java.awt.*;

public class Theme {
    public static void applyDark() {
        UIManager.put("Panel.background", new Color(45,45,48));
        UIManager.put("Label.foreground", Color.WHITE);
        UIManager.put("Button.background", new Color(63,63,70));
        UIManager.put("Button.foreground", Color.WHITE);
        UIManager.put("TextField.background", new Color(60,60,63));
        UIManager.put("TextField.foreground", Color.WHITE);
        UIManager.put("TextArea.background", new Color(60,60,63));
        UIManager.put("TextArea.foreground", Color.WHITE);
        UIManager.put("ScrollPane.background", new Color(45,45,48));
        UIManager.put("Separator.foreground", new Color(80,80,80));
        UIManager.put("ToggleButton.select", new Color(75,110,175));
        UIManager.put("Table.background", new Color(60,60,63));
        UIManager.put("Table.foreground", Color.WHITE);
        UIManager.put("Table.grid", new Color(80,80,80));
        UIManager.put("PasswordField.background", new Color(60,60,63));
        UIManager.put("PasswordField.foreground", Color.WHITE);
        refreshUI();
        // Ensure components that set explicit foregrounds also change to white
        try { setComponentForegrounds(Color.WHITE); } catch (Exception ignored) {}
    }

    public static void applyLight() {
        // restore to defaults by clearing overrides
        UIManager.put("Panel.background", null);
        UIManager.put("Label.foreground", null);
        UIManager.put("Button.background", null);
        UIManager.put("Button.foreground", null);
        UIManager.put("TextField.background", null);
        UIManager.put("TextField.foreground", null);
        UIManager.put("TextArea.background", null);
        UIManager.put("TextArea.foreground", null);
        UIManager.put("ScrollPane.background", null);
        UIManager.put("Separator.foreground", null);
        UIManager.put("ToggleButton.select", null);
        UIManager.put("Table.background", null);
        UIManager.put("Table.foreground", null);
        UIManager.put("Table.grid", null);
        UIManager.put("PasswordField.background", null);
        UIManager.put("PasswordField.foreground", null);
        refreshUI();
        // Reset explicit colors so components which had setBackground(...) revert to defaults
        try { resetComponentColors(); } catch (Exception ignored) {}
    }

    // Reset any explicitly-set component colors so Look-and-Feel defaults take effect
    private static void resetComponentColors() {
        for (Window w : Window.getWindows()) {
            resetRecursive(w);
        }
    }

    private static void resetRecursive(java.awt.Component comp) {
        if (comp == null) return;
        try {
            // For common Swing components, clear explicit foreground/background so UI defaults apply
            if (comp instanceof javax.swing.JComponent) {
                javax.swing.JComponent jc = (javax.swing.JComponent) comp;
                jc.setBackground(null);
                jc.setForeground(null);
            }
        } catch (Exception ignored) {}
        if (comp instanceof java.awt.Container) {
            for (java.awt.Component ch : ((java.awt.Container) comp).getComponents()) {
                resetRecursive(ch);
            }
        }
        try { comp.repaint(); } catch (Exception ignored) {}
    }

    private static void setComponentForegrounds(Color color) {
        for (Window w : Window.getWindows()) {
            setRecursiveForeground(w, color);
        }
    }

    private static void setRecursiveForeground(java.awt.Component comp, Color color) {
        if (comp == null) return;
        try {
            if (comp instanceof javax.swing.JComponent) {
                ((javax.swing.JComponent) comp).setForeground(color);
            }
        } catch (Exception ignored) {}
        if (comp instanceof java.awt.Container) {
            for (java.awt.Component ch : ((java.awt.Container) comp).getComponents()) {
                setRecursiveForeground(ch, color);
            }
        }
        try { comp.repaint(); } catch (Exception ignored) {}
    }

    public static boolean isDarkApplied() {
        Color bg = UIManager.getColor("Panel.background");
        return bg != null && bg.equals(new Color(45,45,48));
    }

    private static void refreshUI() {
        // update all open windows
        for (Window w : Window.getWindows()) {
            SwingUtilities.updateComponentTreeUI(w);
        }
    }
}
