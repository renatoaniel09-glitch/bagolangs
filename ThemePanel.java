package com.library;

import javax.swing.*;
import java.awt.*;

public class ThemePanel extends JPanel {
    private final JCheckBox cbDark = new JCheckBox("Enable Dark Mode");

    public ThemePanel() {
        setLayout(new FlowLayout(FlowLayout.LEFT, 12, 12));
        add(cbDark);

        // Immediately apply theme when checkbox is toggled so a single click
        // switches between dark and light modes.
        cbDark.addActionListener(e -> {
            if (cbDark.isSelected()) {
                Theme.applyDark();
                Config.saveProperty("ui.theme", "dark");
            } else {
                Theme.applyLight();
                Config.saveProperty("ui.theme", "light");
            }
        });

        // Initialize checkbox from saved config
        String pref = Config.getProperty("ui.theme", "light");
        boolean dark = "dark".equalsIgnoreCase(pref) || Theme.isDarkApplied();
        cbDark.setSelected(dark);
        if (dark) Theme.applyDark();
    }
}
