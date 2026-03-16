package com.library;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

public class RenameUser {
    public static void main(String[] args) throws Exception {
        if (args.length < 2) {
            System.err.println("Usage: RenameUser <oldUsername> <newUsername>");
            System.exit(1);
        }
        String oldU = args[0];
        String newU = args[1];
        String url = DbConfig.getUrl();
        String dbUser = DbConfig.getUser();
        String dbPass = DbConfig.getPassword();

        try (Connection c = DriverManager.getConnection(url, dbUser, dbPass)) {
            c.setAutoCommit(false);
            try {
                // ensure new username not already present in users
                try (PreparedStatement ps = c.prepareStatement("SELECT 1 FROM users WHERE username = ?")) {
                    ps.setString(1, newU);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            System.err.println("Target username already exists: " + newU);
                            System.exit(2);
                        }
                    }
                }

                try (PreparedStatement ps = c.prepareStatement("UPDATE users SET username = ? WHERE username = ?")) {
                    ps.setString(1, newU);
                    ps.setString(2, oldU);
                    ps.executeUpdate();
                }

                try (PreparedStatement ps = c.prepareStatement("UPDATE admin_users SET username = ? WHERE username = ?")) {
                    ps.setString(1, newU);
                    ps.setString(2, oldU);
                    ps.executeUpdate();
                }

                try (PreparedStatement ps = c.prepareStatement("UPDATE notifications SET user_to = CASE WHEN user_to = ? THEN ? ELSE user_to END, user_from = CASE WHEN user_from = ? THEN ? ELSE user_from END WHERE user_to = ? OR user_from = ?")) {
                    ps.setString(1, oldU);
                    ps.setString(2, newU);
                    ps.setString(3, oldU);
                    ps.setString(4, newU);
                    ps.setString(5, oldU);
                    ps.setString(6, oldU);
                    ps.executeUpdate();
                }

                c.commit();
                System.out.println("RENAMED:" + oldU + " -> " + newU);
            } catch (Throwable t) {
                try { c.rollback(); } catch (Exception ignore) {}
                throw t;
            }
        }
    }
}
