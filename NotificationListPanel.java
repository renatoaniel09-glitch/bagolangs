package com.library;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.sql.SQLException;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;

/**
 * A vertical list of notifications styled similarly to common social UIs:
 * avatar, wrapped message, timestamp, unread dot, optional action buttons.
 */
public class NotificationListPanel extends JPanel {
    private final NotificationDao dao = new NotificationDao();
    private final JPanel content = new JPanel();
    // track previously-seen notification ids so we can highlight newly arrived items
    private final java.util.Set<Integer> previousIds = new java.util.HashSet<>();
    private final java.util.Set<Integer> highlightedIds = new java.util.HashSet<>();

    public NotificationListPanel(List<Notification> list) {
        setLayout(new BorderLayout());
        // header with title and settings icon
        JPanel header = new JPanel(new BorderLayout());
        header.setBorder(BorderFactory.createEmptyBorder(8,12,8,12));
        JLabel title = new JLabel("Notifications");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 16f));
        header.add(title, BorderLayout.WEST);
        JButton gear = new JButton("\u2699"); // simple gear glyph
        gear.setBorderPainted(false); gear.setContentAreaFilled(false); gear.setFocusable(false);
        header.add(gear, BorderLayout.EAST);
        // tabs row: All / Unread and See all
        JPanel tabs = new JPanel(new BorderLayout());
        JPanel leftTabs = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        JToggleButton allBtn = new JToggleButton("All");
        JToggleButton unreadBtn = new JToggleButton("Unread");
        ButtonGroup g = new ButtonGroup(); g.add(allBtn); g.add(unreadBtn); allBtn.setSelected(true);
        leftTabs.add(allBtn); leftTabs.add(unreadBtn);
        tabs.add(leftTabs, BorderLayout.WEST);
        JLabel seeAll = new JLabel("See all"); seeAll.setForeground(new Color(11,61,145)); seeAll.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        tabs.add(seeAll, BorderLayout.EAST);

        JPanel top = new JPanel(new BorderLayout());
        top.add(header, BorderLayout.NORTH);
        top.add(tabs, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);

        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        JScrollPane sp = new JScrollPane(content, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        sp.setBorder(BorderFactory.createEmptyBorder());
        add(sp, BorderLayout.CENTER);

        // initial population
        populate(list);

        // listen for in-process new notification events while this panel is active
        NotificationBroadcaster.register((String username) -> {
            String current = UserContext.getCurrentUsername();
            if (current != null && current.equals(username)) SwingUtilities.invokeLater(() -> {
                // reload and determine newly arrived notifications so we can highlight
                List<Notification> fresh;
                try { fresh = dao.fetchAllForUser(current); } catch (java.sql.SQLException ex) { fresh = java.util.Collections.emptyList(); }
                java.util.Set<Integer> freshIds = new java.util.HashSet<>();
                for (Notification n : fresh) if (n.id != null) freshIds.add(n.id);
                // newly arrived = freshIds - previousIds
                java.util.Set<Integer> newly = new java.util.HashSet<>(freshIds);
                newly.removeAll(previousIds);
                if (!newly.isEmpty()) {
                    highlightedIds.addAll(newly);
                    // schedule highlight removal after 6 seconds
                    Timer clear = new Timer(6000, ev -> {
                        highlightedIds.removeAll(newly);
                        populate(null);
                    });
                    clear.setRepeats(false);
                    clear.start();
                }
                // update previousIds and repopulate
                previousIds.clear(); previousIds.addAll(freshIds);
                populate(fresh);
            });
        });

        // filter listeners
        allBtn.addActionListener(e -> populate(list));
        unreadBtn.addActionListener(e -> {
            if (list == null) {
                // when no preloaded list was provided, fetch unread directly
                try {
                    List<Notification> unread = dao.fetchUnreadForUser(UserContext.getCurrentUsername());
                    populate(unread);
                } catch (java.sql.SQLException ex) { populate(java.util.Collections.emptyList()); }
            } else {
                java.util.List<Notification> filtered = new java.util.ArrayList<>();
                for (Notification n : list) if (!n.isRead) filtered.add(n);
                populate(filtered);
            }
        });

        // seeAll: reload everything from DB
        seeAll.addMouseListener(new java.awt.event.MouseAdapter() { @Override public void mouseClicked(java.awt.event.MouseEvent e) { populate(null); } });
    }

    private void populate(List<Notification> list) {
        content.removeAll();
        List<Notification> toShow = list;
        if (toShow == null) {
            try { toShow = dao.fetchAllForUser(UserContext.getCurrentUsername()); } catch (SQLException ex) { toShow = java.util.Collections.emptyList(); }
        }

        if (toShow.isEmpty()) {
            JLabel none = new JLabel("No notifications."); none.setBorder(BorderFactory.createEmptyBorder(12,12,12,12));
            content.add(none);
        } else {
            for (Notification n : toShow) {
                NotificationItemPanel item = new NotificationItemPanel(n);
                item.setAlignmentX(Component.LEFT_ALIGNMENT);
                content.add(item);
                content.add(Box.createVerticalStrut(6));
                content.add(new JSeparator(SwingConstants.HORIZONTAL));
            }
        }

        revalidate(); repaint();
    }

    public void markAllRead() {
        try { String user = UserContext.getCurrentUsername(); if (user!=null) dao.markAllReadForUser(user); } catch (SQLException ex) {}
        // refresh
        populate(null);
    }

    private class NotificationItemPanel extends JPanel {
        public NotificationItemPanel(Notification n) {
            setLayout(new BorderLayout());
            setBorder(BorderFactory.createEmptyBorder(10,12,10,12));
            setBackground(Color.WHITE);

            // highlight newly arrived notifications
            if (n.id != null && highlightedIds.contains(n.id)) {
                setBackground(new Color(255, 250, 205)); // pale yellow
            }

            // left: unread dot
            if (!n.isRead) {
                JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT,0,0));
                left.setOpaque(false);
                JLabel dot = new JLabel("\u2B24"); // small circle
                dot.setForeground(new Color(220,20,60));
                dot.setFont(dot.getFont().deriveFont(10f));
                left.add(dot);
                add(left, BorderLayout.WEST);
            }

            // center: message and time (no avatar/thumb column)
            JPanel center = new JPanel(new BorderLayout()); center.setOpaque(false);
            center.setBorder(BorderFactory.createEmptyBorder(0,0,0,0));
            String from = n.userFrom == null ? "" : n.userFrom;
            String msg = n.message == null ? "" : n.message;
            JLabel lblMsg = new JLabel("<html><b>" + escape(from) + "</b> " + escape(msg) + "</html>");
            lblMsg.setFont(lblMsg.getFont().deriveFont(13f));
            center.add(lblMsg, BorderLayout.CENTER);

            JLabel time = new JLabel(prettyTime(n.createdAt)); time.setForeground(Color.GRAY); time.setFont(time.getFont().deriveFont(11f));
            center.add(time, BorderLayout.SOUTH);
            add(center, BorderLayout.CENTER);

            // clicking an unread notification marks it read and moves it out of Unread
            addMouseListener(new java.awt.event.MouseAdapter() {
                @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                    if (!n.isRead && n.id != null) {
                        try { dao.markReadById(n.id); } catch (Exception ex) { /* ignore */ }
                        // refresh lists: mark this id as no longer highlighted and reload
                        highlightedIds.remove(n.id);
                        SwingUtilities.invokeLater(() -> populate(null));
                    }
                }
            });
        }
    }

    private static String escape(String s) {
        return s == null ? "" : s.replaceAll("&","&amp;").replaceAll("<","&lt;").replaceAll(">","&gt;").replaceAll("\n","<br/>");
    }

    private static String prettyTime(OffsetDateTime dt) {
        if (dt == null) return "";
        try {
            OffsetDateTime now = OffsetDateTime.now(ZoneId.systemDefault());
            Duration d = Duration.between(dt, now);
            long minutes = d.toMinutes();
            if (minutes < 60) return minutes + "m";
            long hours = minutes/60; if (hours < 24) return hours + "h";
            long days = hours/24; return days + "d";
        } catch (Exception ex) {
            return dt.toLocalDate().toString();
        }
    }

}
