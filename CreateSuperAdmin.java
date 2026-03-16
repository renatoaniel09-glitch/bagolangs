package com.library;

import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.DriverManager;

public class CreateSuperAdmin {
    public static void main(String[] args) {
        String username = "superadmin_" + Math.abs(new SecureRandom().nextInt() % 100000);
        String password = generatePassword(12);
        try {
            // create login
            boolean created = new UserDao().createUser(username, password);
            if (!created) {
                System.err.println("Failed to create user login for " + username);
                System.exit(2);
            }

            // create admin_users row
            AdminUser u = new AdminUser();
            u.setUsername(username);
            u.setDisplayName("Super Admin");
            u.setRole("superadmin");
            u.setPermissions("report");

            String url = DbConfig.getUrl();
            String dbUser = DbConfig.getUser();
            String dbPass = DbConfig.getPassword();
            try (Connection c = DriverManager.getConnection(url, dbUser, dbPass)) {
                long id = new AdminDao().create(c, u);
                if (id <= 0) {
                    System.err.println("Failed to insert admin_users row for " + username);
                    System.exit(3);
                }
            }

            // Print credentials (caller can capture)
            System.out.println("CREATED_SUPERADMIN");
            System.out.println("username=" + username);
            System.out.println("password=" + password);
            System.out.flush();
        } catch (Throwable t) {
            t.printStackTrace(System.err);
            System.exit(4);
        }
    }

    private static String generatePassword(int len) {
        final String chars = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789@#$%";
        SecureRandom r = new SecureRandom();
        StringBuilder sb = new StringBuilder(len);
        for (int i = 0; i < len; i++) sb.append(chars.charAt(r.nextInt(chars.length())));
        return sb.toString();
    }
}
