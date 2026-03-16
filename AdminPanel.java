package com.library;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

public class AdminPanel extends JPanel {
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel cardArea = new JPanel(cardLayout);

    public AdminPanel() {
        setLayout(new BorderLayout(6,6));

        // Show only these top buttons per request
        String[] buttons = new String[] {
            "Admin Summary", "Staff Admin", "Theme", "Helps"
        };

        // center the buttons horizontally and remove extra top padding
        // increase horizontal gap slightly for more balanced spacing
        JPanel topButtons = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 6));
        topButtons.setBorder(BorderFactory.createEmptyBorder(0,8,0,8));

        for (String name : buttons) {
            JButton b = new JButton(name);
            b.setActionCommand(name.replaceAll("\\s+","_").toUpperCase());
            b.setFocusable(false);
            // make buttons slightly larger to fill the header area
            b.setMargin(new Insets(8,18,8,18));
            b.setFocusPainted(false);
            b.setFont(b.getFont().deriveFont(Font.BOLD, 12f));
            b.setBorder(new RoundedBorder(14));
            b.setPreferredSize(new Dimension(130, 36));
            topButtons.add(b);

            // create panel for each section; use real AdminSummaryPanel for Admin Summary
            JPanel p;
            if ("Admin Summary".equals(name)) {
                p = new AdminSummaryPanel();
            } else if ("Staff Admin".equals(name)) {
                p = new StaffAdminPanel();
            } else if ("Theme".equals(name)) {
                p = new ThemePanel();
            } else {
                p = new JPanel(new BorderLayout());
                p.setBorder(BorderFactory.createEmptyBorder(12,12,12,12));
                JLabel lbl = new JLabel(name, SwingConstants.CENTER);
                lbl.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));
                p.add(lbl, BorderLayout.CENTER);
            }
            cardArea.add(p, b.getActionCommand());

            b.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    cardLayout.show(cardArea, e.getActionCommand());
                }
            });
        }

        // Put the horizontal buttons in a scroll pane in case they overflow
        JScrollPane topScroll = new JScrollPane(topButtons, JScrollPane.VERTICAL_SCROLLBAR_NEVER, JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        topScroll.setBorder(null);
        // increase header height so larger buttons fit and occupy the space
        topScroll.setPreferredSize(new Dimension(100, 64));

        add(topScroll, BorderLayout.NORTH);
        add(cardArea, BorderLayout.CENTER);

        // show first card by default
        if (buttons.length > 0) {
            cardLayout.show(cardArea, buttons[0].replaceAll("\\s+","_").toUpperCase());
        }
    }

    // Rounded border for header buttons
    private static class RoundedBorder implements javax.swing.border.Border {
        private final int radius;
        public RoundedBorder(int radius) { this.radius = radius; }
        @Override public Insets getBorderInsets(java.awt.Component c) { return new Insets(radius/2, radius/2, radius/2, radius/2); }
        @Override public boolean isBorderOpaque() { return false; }
        @Override public void paintBorder(java.awt.Component c, java.awt.Graphics g, int x, int y, int width, int height) {
            java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
            g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new java.awt.Color(160,160,160));
            g2.drawRoundRect(x, y, width-1, height-1, radius, radius);
            g2.dispose();
        }
    }
}
