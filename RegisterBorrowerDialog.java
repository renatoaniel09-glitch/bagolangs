package com.library;

import javax.swing.*;
import java.awt.*;

public class RegisterBorrowerDialog extends JDialog {

    public static class Result {
        public String idNumber;
        public String name;
        public String address;
        public String contact;
        public String email;
        public String borrowerType;
        public String studentLevel;
        public String surrenderType;
    }

    private final JTextField idField = new JTextField(16);
    private final JTextField nameField = new JTextField(24);
    private final JTextField addressField = new JTextField(24);
    private final JTextField contactField = new JTextField(16);
    private final JTextField emailField = new JTextField(24);
    private final JComboBox<String> borrowerTypeCb = new JComboBox<>(new String[]{"Student", "Faculty", "Staff", "Visitor"});
    private final JComboBox<String> studentLevelCb = new JComboBox<>(new String[]{"Senior High", "College"});
    private final JComboBox<String> surrenderTypeCb = new JComboBox<>(new String[]{"Student ID", "Library Card", "Other"});

    private Result result = null;

    public RegisterBorrowerDialog(Window owner) {
        super(owner, "Register Borrower", ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(520, 320);
        setLocationRelativeTo(owner);

        JPanel p = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.anchor = GridBagConstraints.LINE_START;

        int r = 0;

        gbc.gridy = r; gbc.gridx = 0; p.add(new JLabel("ID Number:"), gbc);
        gbc.gridx = 1; gbc.fill = GridBagConstraints.HORIZONTAL; gbc.weightx = 1.0; p.add(idField, gbc);

        r++;
        gbc.gridy = r; gbc.gridx = 0; gbc.fill = GridBagConstraints.NONE; gbc.weightx = 0; p.add(new JLabel("Borrower Type:"), gbc);
        gbc.gridx = 1; gbc.fill = GridBagConstraints.HORIZONTAL; p.add(borrowerTypeCb, gbc);

        r++;
        gbc.gridy = r; gbc.gridx = 0; gbc.fill = GridBagConstraints.NONE; p.add(new JLabel("Student Level:"), gbc);
        gbc.gridx = 1; gbc.fill = GridBagConstraints.HORIZONTAL; p.add(studentLevelCb, gbc);

        r++;
        gbc.gridy = r; gbc.gridx = 0; gbc.fill = GridBagConstraints.NONE; p.add(new JLabel("Surrender Type:"), gbc);
        gbc.gridx = 1; gbc.fill = GridBagConstraints.HORIZONTAL; p.add(surrenderTypeCb, gbc);

        r++;
        gbc.gridy = r; gbc.gridx = 0; gbc.fill = GridBagConstraints.NONE;
        JLabel nameLabel = new JLabel("Borrower Name:");
        p.add(nameLabel, gbc);
        gbc.gridx = 1; gbc.fill = GridBagConstraints.HORIZONTAL; p.add(nameField, gbc);

        r++;
        gbc.gridy = r; gbc.gridx = 0; gbc.fill = GridBagConstraints.NONE; JLabel addressLabel = new JLabel("Address:"); p.add(addressLabel, gbc);
        gbc.gridx = 1; gbc.fill = GridBagConstraints.HORIZONTAL; p.add(addressField, gbc);

        r++;
        gbc.gridy = r; gbc.gridx = 0; gbc.fill = GridBagConstraints.NONE; JLabel contactLabel = new JLabel("Contact No. :"); p.add(contactLabel, gbc);
        gbc.gridx = 1; gbc.fill = GridBagConstraints.HORIZONTAL; p.add(contactField, gbc);

        r++;
        gbc.gridy = r; gbc.gridx = 0; gbc.fill = GridBagConstraints.NONE; JLabel emailLabel = new JLabel("Email:"); p.add(emailLabel, gbc);
        gbc.gridx = 1; gbc.fill = GridBagConstraints.HORIZONTAL; p.add(emailField, gbc);

        // Show borrower name, contact, and email below Surrender Type; keep Address hidden
        nameLabel.setVisible(true);
        nameField.setVisible(true);
        addressLabel.setVisible(false);
        addressField.setVisible(false);
        contactLabel.setVisible(true);
        contactField.setVisible(true);
        emailLabel.setVisible(true);
        emailField.setVisible(true);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton saveBtn = new JButton("Register");
        JButton cancelBtn = new JButton("Cancel");
        buttons.add(saveBtn);
        buttons.add(cancelBtn);

        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(new JScrollPane(p), BorderLayout.CENTER);
        getContentPane().add(buttons, BorderLayout.SOUTH);

        saveBtn.addActionListener(e -> {
            String id = idField.getText().trim();
            if (id.isEmpty()) {
                JOptionPane.showMessageDialog(this, "ID Number is required.", "Validation", JOptionPane.WARNING_MESSAGE);
                idField.requestFocusInWindow();
                return;
            }

            String name = nameField.getText().trim();
            if (nameField.isVisible()) {
                if (name.isEmpty()) {
                    JOptionPane.showMessageDialog(this, "Borrower Name is required.", "Validation", JOptionPane.WARNING_MESSAGE);
                    nameField.requestFocusInWindow();
                    return;
                }
            } else {
                name = "";
            }

            BorrowerDao dao = new BorrowerDao();
            try {
                BorrowerDao.BorrowerRecord existing = dao.findById(id);
                if (existing != null) {
                    int ans = JOptionPane.showConfirmDialog(this, "A borrower with this ID already exists. Overwrite existing record?", "Confirm Overwrite", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                    if (ans != JOptionPane.YES_OPTION) {
                        idField.requestFocusInWindow();
                        return;
                    }
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Failed to check existing borrower: " + ex.getMessage(), "DB Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            // persist to borrowers table
            BorrowerDao.BorrowerRecord rec = new BorrowerDao.BorrowerRecord();
            rec.borrowerId = id;
            rec.borrowerName = name;
            rec.borrowerAddress = addressField.getText().trim();
            rec.section = "";
            rec.contactNo = contactField.getText().trim();
            rec.email = emailField.getText().trim();
            rec.borrowerType = (String) borrowerTypeCb.getSelectedItem();
            rec.studentLevel = (String) studentLevelCb.getSelectedItem();
            rec.surrenderType = (String) surrenderTypeCb.getSelectedItem();
            try {
                dao.saveOrUpdate(rec);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Failed to save borrower: " + ex.getMessage(), "DB Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            result = new Result();
            result.idNumber = rec.borrowerId;
            result.name = rec.borrowerName;
            result.address = rec.borrowerAddress;
            result.contact = rec.contactNo;
            result.email = rec.email;
            result.borrowerType = rec.borrowerType;
            result.studentLevel = rec.studentLevel;
            result.surrenderType = rec.surrenderType;
            dispose();
        });

        cancelBtn.addActionListener(e -> {
            result = null;
            dispose();
        });
    }

    public static Result showDialog(Window owner) {
        RegisterBorrowerDialog dlg = new RegisterBorrowerDialog(owner);
        dlg.setVisible(true);
        return dlg.result;
    }
}
