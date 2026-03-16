package com.library;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class NotificationListDialog extends JDialog {
    private final NotificationDao dao = new NotificationDao();

    public NotificationListDialog(Window owner, List<Notification> list) {
        super(owner);
        // popup-style, anchored, non-modal
        setUndecorated(true);
        setAlwaysOnTop(true);
        setModalityType(ModalityType.MODELESS);
        setBackground(new Color(0,0,0,0));

        // preferred popup size similar to social apps
        int w = 340; int h = 420;
        setSize(w, h);

        // panel with light border and rounded background
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBorder(BorderFactory.createLineBorder(new Color(210,210,210)));
        wrapper.setBackground(Color.WHITE);

        // Use the rich list panel for display
        NotificationListPanel panel = new NotificationListPanel(list);
        wrapper.add(panel, BorderLayout.CENTER);

        JPanel foot = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        foot.setOpaque(false);
        JButton markRead = new JButton("Mark all as read");
        JButton close = new JButton("Close");
        foot.add(markRead);
        foot.add(close);
        wrapper.add(foot, BorderLayout.SOUTH);

        markRead.addActionListener(e -> panel.markAllRead());
        close.addActionListener(e -> dispose());

        setContentPane(wrapper);

        // auto-close when focus lost to mimic popup behavior
        addWindowFocusListener(new java.awt.event.WindowFocusListener() {
            @Override public void windowGainedFocus(java.awt.event.WindowEvent e) {}
            @Override public void windowLostFocus(java.awt.event.WindowEvent e) { dispose(); }
        });
    }
}
