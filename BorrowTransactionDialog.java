package com.library;

import javax.swing.*;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.sql.SQLException;

public class BorrowTransactionDialog extends JDialog {
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ISO_LOCAL_DATE;

    private final JTextField borrowerIdField = new JTextField(16);
        private final JTextField borrowerNameField = new JTextField(24);
        private final JLabel borrowerNameLabel = new JLabel("Borrower Name:");
        private final JComboBox<String> borrowerTypeCombo = new JComboBox<>(new String[]{
            "Student",
            "Faculty",
            "Staff",
            "Visitor"
        });
        private final JComboBox<String> studentLevelCombo = new JComboBox<>(new String[]{"Senior High", "College"});
        private final JComboBox<String> surrenderTypeCombo = new JComboBox<>(new String[]{"Student ID", "Library Card", "Other"});
        private final JTextField contactField = new JTextField(16);
        private final JTextField emailField = new JTextField(24);
        private final JLabel studentLevelValue = new JLabel("");
        private final JLabel surrenderTypeValue = new JLabel("");

    private final JLabel borrowDateValue = new JLabel(DATE_FMT.format(LocalDate.now()));
    // Fixed loan duration display (read-only) set to 5 days
    private final JLabel loanDaysValue = new JLabel("5");
    private final JLabel dueDateValue = new JLabel(DATE_FMT.format(LocalDate.now()));

    private final JTextField accessionNoField = new JTextField(12);
    private final JTextField titleField = new JTextField(24);
    private final JTextField authorField = new JTextField(18);

    // contact/email stored in fields and accessible via getters

    private final DefaultTableModel itemsModel;
    private final JTable itemsTable;

    private boolean confirmed;

    public static boolean showDialog(Component parent) {
        Window owner = SwingUtilities.getWindowAncestor(parent);
        BorrowTransactionDialog dlg = new BorrowTransactionDialog(owner);
        dlg.setLocationRelativeTo(parent);
        dlg.setVisible(true);
        return dlg.confirmed;
    }

    private BorrowTransactionDialog(Window owner) {
        super(owner, "Borrow Book", ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JPanel content = new JPanel(new BorderLayout(10, 10));
        content.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        setContentPane(content);

        content.add(buildBorrowerPanel(), BorderLayout.NORTH);
        content.add(buildItemsPanel(), BorderLayout.CENTER);
        content.add(buildButtonsPanel(), BorderLayout.SOUTH);

        itemsModel = new DefaultTableModel(new String[]{"Accession No", "Title", "Author", "Due Date"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        itemsTable = new JTable(itemsModel);
        itemsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        // Replace placeholder in the center with the real table.
        JPanel center = (JPanel) content.getComponent(1);
        center.remove(1);
        center.add(new JScrollPane(itemsTable), BorderLayout.CENTER);

        // Due date shown as read-only label (updated from loan days)
        dueDateValue.setFont(dueDateValue.getFont().deriveFont(Font.BOLD, dueDateValue.getFont().getSize2D()));
        updateDueDateFromLoanDays();

        // loan duration is fixed to 5 days (read-only); no change listener needed
        // wire borrower ID lookup on Enter and when the field loses focus
        borrowerIdField.addActionListener(e -> lookupBorrowerById());
        borrowerIdField.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                lookupBorrowerById();
            }
        });
        getRootPane().setDefaultButton(findButton(content, "Confirm Borrow"));

        pack();
        setMinimumSize(new Dimension(860, 520));
    }

    private JPanel buildBorrowerPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBorder(BorderFactory.createTitledBorder("Borrower"));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.anchor = GridBagConstraints.LINE_START;

        gbc.gridx = 0;
        gbc.gridy = 0;
        p.add(new JLabel("Borrower ID:"), gbc);

        gbc.gridx = 1;
        // put ID field and lookup button together so the button is always visible
        JButton lookupBtn = new JButton("Lookup");
        lookupBtn.addActionListener(e -> lookupBorrowerById());
        JPanel idPanel = new JPanel(new BorderLayout(4,0));
        idPanel.add(borrowerIdField, BorderLayout.CENTER);
        idPanel.add(lookupBtn, BorderLayout.EAST);
        p.add(idPanel, gbc);

        gbc.gridx = 2;
        p.add(new JLabel("Borrower Type:"), gbc);

        gbc.gridx = 3;
        p.add(borrowerTypeCombo, gbc);

        gbc.gridx = 0;
        gbc.gridy = 1;
        p.add(borrowerNameLabel, gbc);

        gbc.gridx = 1;
        gbc.gridwidth = 3;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        p.add(borrowerNameField, gbc);
        // show borrower name controls
        borrowerNameLabel.setVisible(true);
        borrowerNameField.setVisible(true);

        gbc.gridwidth = 1;
        gbc.fill = GridBagConstraints.NONE;

        // Student Level and Surrender Type (hidden initially)
        gbc.gridx = 0;
        gbc.gridy = 2;
        p.add(new JLabel("Student Level:"), gbc);
        gbc.gridx = 1;
        // show student level as bold, non-editable label
        studentLevelValue.setText((String) studentLevelCombo.getItemAt(0));
        studentLevelValue.setFont(studentLevelValue.getFont().deriveFont(Font.BOLD, studentLevelValue.getFont().getSize2D()));
        p.add(studentLevelValue, gbc);

        gbc.gridx = 2;
        p.add(new JLabel("Surrender Type:"), gbc);
        gbc.gridx = 3;
        // show surrender type as bold, non-editable label
        surrenderTypeValue.setText((String) surrenderTypeCombo.getItemAt(0));
        surrenderTypeValue.setFont(surrenderTypeValue.getFont().deriveFont(Font.BOLD, surrenderTypeValue.getFont().getSize2D()));
        p.add(surrenderTypeValue, gbc);

        // Contact and Email (hidden initially)
        gbc.gridx = 0;
        gbc.gridy = 3;
        p.add(new JLabel("Contact No. :"), gbc);
        gbc.gridx = 1;
        p.add(contactField, gbc);
        contactField.setVisible(true);

        gbc.gridx = 2;
        p.add(new JLabel("Email:"), gbc);
        gbc.gridx = 3;
        p.add(emailField, gbc);
        emailField.setVisible(true);

        gbc.gridx = 0;
        gbc.gridy = 4;
        p.add(new JLabel("Borrow Date:"), gbc);

        gbc.gridx = 1;
        p.add(borrowDateValue, gbc);

        gbc.gridx = 2;
        p.add(new JLabel("Borrow Duration (Days):"), gbc);

        gbc.gridx = 3;
        p.add(loanDaysValue, gbc);

        gbc.gridx = 0;
        gbc.gridy = 5;
        p.add(new JLabel("Due Date (YYYY-MM-DD):"), gbc);

        gbc.gridx = 1;
        dueDateValue.setFont(dueDateValue.getFont().deriveFont(Font.BOLD, dueDateValue.getFont().getSize2D()));
        p.add(dueDateValue, gbc);

        return p;
    }

    private JPanel buildItemsPanel() {
        JPanel p = new JPanel(new BorderLayout(8, 8));
        p.setBorder(BorderFactory.createTitledBorder("Items"));

        JPanel addRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        addRow.add(new JLabel("Accession No:"));
        addRow.add(accessionNoField);
        addRow.add(new JLabel("Title:"));
        addRow.add(titleField);
        addRow.add(new JLabel("Author:"));
        addRow.add(authorField);

        JButton addBtn = new JButton("Add Item");
        JButton removeBtn = new JButton("Remove Selected");
        addRow.add(addBtn);
        addRow.add(removeBtn);

        addBtn.addActionListener(e -> addItem());
        removeBtn.addActionListener(e -> removeSelectedItem());

        // Placeholder table (real JTable injected after model init)
        JPanel tableHolder = new JPanel(new BorderLayout());
        tableHolder.add(new JLabel("No items yet."), BorderLayout.CENTER);

        p.add(addRow, BorderLayout.NORTH);
        p.add(tableHolder, BorderLayout.CENTER);

        return p;
    }

    private JPanel buildButtonsPanel() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));

        JButton confirmBtn = new JButton("Confirm Borrow");
        JButton cancelBtn = new JButton("Cancel");

        confirmBtn.addActionListener(e -> onConfirm());
        cancelBtn.addActionListener(e -> {
            confirmed = false;
            dispose();
        });

        p.add(confirmBtn);
        p.add(cancelBtn);
        return p;
    }

    private void updateDueDateFromLoanDays() {
        int days;
        try {
            days = Integer.parseInt(loanDaysValue.getText());
        } catch (Exception ex) {
            days = 5;
        }
        LocalDate due = LocalDate.now().plusDays(days);
        dueDateValue.setText(DATE_FMT.format(due));
    }

    private void addItem() {
        String accession = safe(accessionNoField.getText());
        String title = safe(titleField.getText());
        String author = safe(authorField.getText());
        String due = safe(dueDateValue.getText());

                if (accession.isEmpty() && title.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter at least Accession No or Title.", "Missing Item Info", JOptionPane.WARNING_MESSAGE);
            accessionNoField.requestFocusInWindow();
            return;
        }
        if (due.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Due Date is required.", "Missing Due Date", JOptionPane.WARNING_MESSAGE);
                    // due date is read-only label; focus the dialog
                    BorrowTransactionDialog.this.requestFocusInWindow();
            return;
        }

        itemsModel.addRow(new Object[]{accession, title, author, due});

        accessionNoField.setText("");
        titleField.setText("");
        authorField.setText("");
        accessionNoField.requestFocusInWindow();
    }

    private void removeSelectedItem() {
        int row = itemsTable.getSelectedRow();
        if (row < 0) return;
        itemsModel.removeRow(row);
    }

    private void onConfirm() {
        String borrowerName = safe(borrowerNameField.getText());
        if ((borrowerNameField.isVisible() || borrowerNameLabel.isVisible()) && borrowerName.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Borrower Name is required.", "Missing Borrower", JOptionPane.WARNING_MESSAGE);
            borrowerNameField.requestFocusInWindow();
            return;
        }
        if (itemsModel.getRowCount() == 0) {
            int opt = JOptionPane.showOptionDialog(
                    this,
                    "Please add at least one item.",
                    "No Items",
                    JOptionPane.DEFAULT_OPTION,
                    JOptionPane.WARNING_MESSAGE,
                    null,
                    new Object[]{"OK"},
                    "OK"
            );
            if (opt == 0) accessionNoField.requestFocusInWindow();
            return;
        }

        // Preview-only confirmation (no DB yet)
        int ok = JOptionPane.showConfirmDialog(
            this,
            "Confirm this borrow transaction?\n\nBorrower: " + borrowerName + "\nItems: " + itemsModel.getRowCount() + "\nDue Date: " + safe(dueDateValue.getText()),
            "Confirm Borrow",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.QUESTION_MESSAGE
        );
        if (ok != JOptionPane.YES_OPTION) return;

        confirmed = true;
        dispose();
    }

    private static String safe(String s) {
        return s == null ? "" : s.trim();
    }

    private void lookupBorrowerById() {
        String id = safe(borrowerIdField.getText());
        if (id.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter an ID to lookup.", "Lookup", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        // perform lookup (no blocking debug dialog)

        // perform DB lookup off the EDT
        new Thread(() -> {
            BorrowerDao dao = new BorrowerDao();
            try {
                BorrowerDao.BorrowerRecord r = dao.findById(id);
                if (r != null) {
                    SwingUtilities.invokeLater(() -> {
                        borrowerNameLabel.setVisible(true);
                        borrowerNameField.setVisible(true);
                        studentLevelValue.setVisible(true);
                        surrenderTypeValue.setVisible(true);
                        contactField.setVisible(true);
                        emailField.setVisible(true);
                        setBorrowerInfo(r.borrowerName, r.contactNo, r.email, r.studentLevel, r.borrowerType, r.surrenderType);
                        // refresh UI
                        BorrowTransactionDialog.this.revalidate();
                        BorrowTransactionDialog.this.repaint();
                        System.out.println("Borrower lookup: found id=" + id + " name=" + r.borrowerName + " contact=" + r.contactNo + " email=" + r.email + " level=" + r.studentLevel + " type=" + r.borrowerType + " surrender=" + r.surrenderType);
                    });
                } else {
                    SwingUtilities.invokeLater(() -> {
                        borrowerNameLabel.setVisible(false);
                        borrowerNameField.setVisible(false);
                        studentLevelValue.setVisible(false);
                        surrenderTypeValue.setVisible(false);
                        contactField.setVisible(false);
                        emailField.setVisible(false);
                        setBorrowerInfo("", "", "", "", null, "");
                        JOptionPane.showMessageDialog(BorrowTransactionDialog.this, "No borrower found for ID: " + id, "Not Found", JOptionPane.INFORMATION_MESSAGE);
                    });
                }
            } catch (SQLException ex) {
                SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(BorrowTransactionDialog.this, "Error looking up borrower: " + ex.getMessage(), "DB Error", JOptionPane.ERROR_MESSAGE));
            }
        }).start();
    }

    /**
     * Populate borrower details into this dialog.
     * This sets the visible borrower name and stores contact/email for later use.
     */
    public void setBorrowerInfo(String name, String contact, String email, String studentLevel, String borrowerType, String surrenderType) {
        borrowerNameField.setText(name == null ? "" : name);
        contactField.setText(contact == null ? "" : contact);
        emailField.setText(email == null ? "" : email);
        if (studentLevel != null) studentLevelValue.setText(studentLevel);
        if (borrowerType != null) borrowerTypeCombo.setSelectedItem(borrowerType);
        if (surrenderType != null) surrenderTypeValue.setText(surrenderType);
    }

    public String getBorrowerContact() { return safe(contactField.getText()); }
    public String getBorrowerEmail() { return safe(emailField.getText()); }

    private static JButton findButton(Container root, String text) {
        for (Component c : root.getComponents()) {
            if (c instanceof JButton) {
                JButton b = (JButton) c;
                if (text.equals(b.getText())) return b;
            }
            if (c instanceof Container) {
                Container child = (Container) c;
                JButton found = findButton(child, text);
                if (found != null) return found;
            }
        }
        return null;
    }
}
