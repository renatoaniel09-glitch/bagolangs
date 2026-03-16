package com.library;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.sql.SQLException;
import java.util.List;
import java.net.URL;

/**
 * Small bell button with unread badge and popup list of recent unread notifications.
 */
public class NotificationBell extends JButton {
    private int unreadCount = 0;
    private final NotificationDao dao = new NotificationDao();
    private final Timer refreshTimer;
    private ImageIcon bellIcon;

    public NotificationBell() {
        setOpaque(false);
        setFocusable(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setPreferredSize(new Dimension(28, 28));
        setToolTipText("Notifications");

        // try load bell icon from common resource locations
        try {
            URL u = getClass().getResource("/com/library/icons/bell.png");
            if (u == null) {
                u = getClass().getResource("/com/library/logos/bell.png");
            }
            if (u == null) {
                // also try classpath-style (no leading slash)
                u = getClass().getResource("com/library/icons/bell.png");
            }
            if (u == null) {
                u = getClass().getResource("com/library/logos/bell.png");
            }
                if (u != null) {
                    bellIcon = new ImageIcon(u);
                }
        } catch (Exception ex) {
            // ignore and fall back to painted bell
        }

            // if we loaded an icon, set a scaled icon on the button so Swing draws it
            if (bellIcon != null && bellIcon.getImage() != null) {
                Image img = bellIcon.getImage();
                int target = 28; // icon pixel size (increased for better visibility)
                Image scaled = img.getScaledInstance(target, target, Image.SCALE_SMOOTH);
                setIcon(new ImageIcon(scaled));
                setHorizontalAlignment(SwingConstants.CENTER);
                setVerticalAlignment(SwingConstants.CENTER);
                // ensure preferred size fits icon
                setPreferredSize(new Dimension(target + 8, target + 8));
            }

        addActionListener(e -> showNotificationsPopup());

        // Refresh unread count every 30 seconds
        refreshTimer = new Timer(30000, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                refreshCountAsync();
            }
        });
        refreshTimer.setInitialDelay(0);
        refreshTimer.start();

        // listen for in-process new notification events
        NotificationBroadcaster.register((String username) -> {
            String current = UserContext.getCurrentUsername();
            if (current != null && current.equals(username)) SwingUtilities.invokeLater(this::refreshCountAsync);
        });
    }

    private void refreshCountAsync() {
        SwingUtilities.invokeLater(() -> {
            try {
                String user = UserContext.getCurrentUsername();
                if (user == null) {
                    setUnreadCount(0);
                    return;
                }
                int cnt = dao.fetchUnreadCountForUser(user);
                setUnreadCount(cnt);
            } catch (SQLException ex) {
                // ignore silently
            }
        });
    }

    public void setUnreadCount(int c) {
        this.unreadCount = Math.max(0, c);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            // smooth
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            // draw bell image if available, otherwise draw simple painted bell
            int bellW = Math.max(12, w - 10);
            int bellH = Math.max(12, h - 10);
            int x = (w - bellW) / 2;
            int y = (h - bellH) / 2;

            if (bellIcon == null || bellIcon.getImage() == null) {
                g2.setColor(new Color(60, 60, 60));
                g2.fillOval(x, y, bellW, bellH);
                g2.setColor(getBackground());
                g2.fillOval(x+2, y+2, bellW-4, bellH-4);

                // clapper
                int cx = w/2 - 2;
                int cy = y + bellH - 4;
                g2.setColor(new Color(60,60,60));
                g2.fillOval(cx, cy, 6, 6);
            }

            // badge
            if (unreadCount > 0) {
                String s = unreadCount > 99 ? "99+" : String.valueOf(unreadCount);
                int badgeW = Math.max(16, g2.getFontMetrics().stringWidth(s) + 10);
                int badgeH = 16;
                int bx = w - badgeW - 2;
                int by = 2;
                g2.setColor(new Color(220, 20, 60));
                g2.fillOval(bx, by, badgeW, badgeH);
                g2.setColor(Color.WHITE);
                g2.setFont(getFont().deriveFont(Font.BOLD, 12f));
                FontMetrics fm = g2.getFontMetrics();
                int tx = bx + (badgeW - fm.stringWidth(s)) / 2;
                int ty = by + ((badgeH - fm.getHeight()) / 2) + fm.getAscent();
                g2.drawString(s, tx, ty);
            }
        } finally {
            g2.dispose();
        }
    }

    private void showNotificationsPopup() {
        String user = UserContext.getCurrentUsername();
        if (user == null) {
            JOptionPane.showMessageDialog(this, "No user logged in.", "Notifications", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        Window owner = SwingUtilities.getWindowAncestor(this);
        try {
            NotificationListDialog dlg = new NotificationListDialog(owner, null);
            // position the popup anchored to this bell button (below-right)
            Point p = getLocationOnScreen();
            int dx = p.x + getWidth() - dlg.getWidth();
            int dy = p.y + getHeight() + 6;
            // ensure onscreen
            Rectangle screen = getGraphicsConfiguration().getBounds();
            if (dx < screen.x) dx = screen.x + 4;
            if (dy + dlg.getHeight() > screen.y + screen.height) dy = p.y - dlg.getHeight() - 6;
            dlg.setLocation(dx, dy);
            dlg.setVisible(true); // non-modal; will auto-close on focus lost
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Failed to load notifications: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        } finally {
            // refresh counts after popup shown/closed
            SwingUtilities.invokeLater(this::refreshCountAsync);
        }
    }
}
