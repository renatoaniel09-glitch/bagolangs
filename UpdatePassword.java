package com.library;

public class UpdatePassword {
    public static void main(String[] args) throws Exception {
        if (args.length < 2) {
            System.err.println("Usage: UpdatePassword <username> <newPassword>");
            System.exit(1);
        }
        String username = args[0];
        String newPassword = args[1];
        boolean ok = new UserDao().updatePassword(username, newPassword);
        if (ok) System.out.println("UPDATED:" + username);
        else { System.err.println("Failed to update password for: " + username); System.exit(2); }
    }
}
