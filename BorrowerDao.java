package com.library;

import java.sql.*;
import java.time.OffsetDateTime;

public class BorrowerDao {
    private final String url = DbConfig.getUrl();
    private final String user = DbConfig.getUser();
    private final String pass = DbConfig.getPassword();

    public BorrowerDao() {
        try { Class.forName("org.postgresql.Driver"); } catch (Exception ignore) {}
    }

    private void ensureSchema(Connection c) throws SQLException {
        try (Statement s = c.createStatement()) {
            s.executeUpdate("CREATE TABLE IF NOT EXISTS borrowers (" +
                    "borrower_id VARCHAR(100) PRIMARY KEY, " +
                    "borrower_name VARCHAR(300) NOT NULL, " +
                    "borrower_address VARCHAR(500), " +
                    "section VARCHAR(200), " +
                    "contact_no VARCHAR(100), " +
                    "email VARCHAR(200), " +
                    "borrower_type VARCHAR(100), " +
                    "student_level VARCHAR(100), " +
                    "surrender_type VARCHAR(100), " +
                    "created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(), " +
                    "updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()" +
                    ")");

            s.executeUpdate("CREATE INDEX IF NOT EXISTS idx_borrowers_name ON borrowers(borrower_name)");
        }
    }

    public static class BorrowerRecord {
        public String borrowerId;
        public String borrowerName;
        public String borrowerAddress;
        public String section;
        public String contactNo;
        public String email;
        public String borrowerType;
        public String studentLevel;
        public String surrenderType;
        public OffsetDateTime createdAt;
        public OffsetDateTime updatedAt;
    }

    public int saveOrUpdate(BorrowerRecord r) throws SQLException {
        if (r == null || r.borrowerId == null || r.borrowerId.trim().isEmpty()) throw new SQLException("borrower_id is required");
        String sql = "INSERT INTO borrowers(borrower_id, borrower_name, borrower_address, section, contact_no, email, borrower_type, student_level, surrender_type, created_at, updated_at) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, NOW(), NOW()) " +
                "ON CONFLICT (borrower_id) DO UPDATE SET borrower_name = EXCLUDED.borrower_name, borrower_address = EXCLUDED.borrower_address, section = EXCLUDED.section, contact_no = EXCLUDED.contact_no, email = EXCLUDED.email, borrower_type = EXCLUDED.borrower_type, student_level = EXCLUDED.student_level, surrender_type = EXCLUDED.surrender_type, updated_at = NOW()";
        try (Connection c = DriverManager.getConnection(url, user, pass)) {
            ensureSchema(c);
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setString(1, r.borrowerId.trim());
                ps.setString(2, r.borrowerName == null ? null : r.borrowerName.trim());
                ps.setString(3, r.borrowerAddress == null ? null : r.borrowerAddress.trim());
                ps.setString(4, r.section == null ? null : r.section.trim());
                ps.setString(5, r.contactNo == null ? null : r.contactNo.trim());
                ps.setString(6, r.email == null ? null : r.email.trim());
                ps.setString(7, r.borrowerType == null ? null : r.borrowerType.trim());
                ps.setString(8, r.studentLevel == null ? null : r.studentLevel.trim());
                ps.setString(9, r.surrenderType == null ? null : r.surrenderType.trim());
                return ps.executeUpdate();
            }
        }
    }

    public BorrowerRecord findById(String id) throws SQLException {
        if (id == null || id.trim().isEmpty()) return null;
        String sql = "SELECT borrower_id, borrower_name, borrower_address, section, contact_no, email, borrower_type, student_level, surrender_type, created_at, updated_at FROM borrowers WHERE borrower_id = ?";
        try (Connection c = DriverManager.getConnection(url, user, pass);
             PreparedStatement ps = c.prepareStatement(sql)) {
            ensureSchema(c);
            ps.setString(1, id.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                BorrowerRecord r = new BorrowerRecord();
                r.borrowerId = rs.getString("borrower_id");
                r.borrowerName = rs.getString("borrower_name");
                r.borrowerAddress = rs.getString("borrower_address");
                r.section = rs.getString("section");
                r.contactNo = rs.getString("contact_no");
                r.email = rs.getString("email");
                r.borrowerType = rs.getString("borrower_type");
                r.studentLevel = rs.getString("student_level");
                r.surrenderType = rs.getString("surrender_type");
                Timestamp ca = rs.getTimestamp("created_at");
                Timestamp ua = rs.getTimestamp("updated_at");
                r.createdAt = ca == null ? null : ca.toInstant().atOffset(OffsetDateTime.now().getOffset());
                r.updatedAt = ua == null ? null : ua.toInstant().atOffset(OffsetDateTime.now().getOffset());
                return r;
            }
        }
    }
}
