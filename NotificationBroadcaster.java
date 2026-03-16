package com.library;

import java.util.ArrayList;
import java.util.List;

/**
 * Simple in-process notification broadcaster. Components can register listeners
 * to be informed when a new notification is created for a given username.
 */
public class NotificationBroadcaster {
    public interface Listener { void onNewNotification(String username); }

    private static final List<Listener> listeners = new ArrayList<>();

    public static synchronized void register(Listener l) {
        if (l != null && !listeners.contains(l)) listeners.add(l);
    }

    public static synchronized void unregister(Listener l) {
        listeners.remove(l);
    }

    public static synchronized void notifyNew(String username) {
        // make a copy to avoid concurrent modification while notifying
        List<Listener> copy = new ArrayList<>(listeners);
        for (Listener l : copy) {
            try { l.onNewNotification(username); } catch (Throwable t) { /* ignore listener errors */ }
        }
    }
}
