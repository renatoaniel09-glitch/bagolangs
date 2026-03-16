package com.library;

import javax.swing.*;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

public class BorrowTransactionPanel extends JPanel {
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ISO_LOCAL_DATE;

    private final BorrowDao borrowDao = new BorrowDao();
    private final BorrowerDao borrowerDao = new BorrowerDao();
    private BorrowerDao.BorrowerRecord currentBorrowerRecord = null;

    private final JTextField borrowerIdField = new JTextField(16);
    private final JTextField borrowerNameField = new JTextField(24);
    private final JTextField sectionField = new JTextField(12);
        private final JTextField borrowerAddressField = new JTextField(24);
        private final JTextField borrowerContactNoField = new JTextField(16);
        private final JTextField borrowerEmailField = new JTextField(24);
        private final JLabel borrowerNameHint = new JLabel("Numbers are not allowed in name");
        private final JLabel borrowerNameLabel = new JLabel("Borrower Name:");
        private final JLabel addressLabel = new JLabel("Address:");
        private final JLabel sectionLabel = new JLabel("Section:");
        private final JLabel contactLabel = new JLabel("Contact No. :");
        private final JLabel emailLabel = new JLabel("Email:");
        // Toggle to hide borrower-related fields entirely (keep false to show fixed info)
        private final boolean HIDE_BORROWER_FIELDS = false;
        // read-only labels that display registered borrower info when ID is found
        private final JLabel borrowerNameValue = new JLabel("");
        private final JLabel borrowerAddressValue = new JLabel("");
        private final JLabel sectionValue = new JLabel("");
        private final JLabel contactValue = new JLabel("");
        private final JLabel emailValue = new JLabel("");
        private final JPanel registeredInfoPanel = new JPanel(new GridBagLayout());
    private final JLabel lblSurrender = new JLabel("Surrender Type:");
    private final JComboBox<String> cbSurrender = new JComboBox<>(new String[]{"Student ID", "Library Card", "Other"});
    private final JTextField surrenderOtherField = new JTextField(12);
    // read-only labels to display when borrower record is found
    private final JLabel surrenderTypeValue = new JLabel("");
    private final JComboBox<String> borrowerTypeCombo = new JComboBox<>(new String[]{
            "Student",
            "Faculty",
            "Staff",
            "Visitor"
    });
        private final JLabel lblStudentLevel = new JLabel("Student Level:");
        private final JComboBox<String> cbStudentLevel = new JComboBox<>(new String[]{"Senior High","College"});
    private final JLabel studentLevelValue = new JLabel("");

    private final JLabel borrowDateValue = new JLabel(DATE_FMT.format(LocalDate.now()));
    // Fixed loan duration display (read-only) set to 5 days
    private final JLabel loanDaysValue = new JLabel("5");
    private final JLabel dueDateValue = new JLabel(DATE_FMT.format(LocalDate.now()));

    // removed direct accession/title/author text inputs: use Pick From Catalog instead

    // hidden columns to keep optional linkage to accession tables
    private static final int COL_ACCESSION_NO = 0;
    private static final int COL_TITLE = 1;
    private static final int COL_AUTHOR = 2;
    private static final int COL_DUE_DATE = 3;
    private static final int COL_SOURCE_TABLE = 4;
    private static final int COL_ACCESSION_ID = 5;

    private final DefaultTableModel itemsModel;
    private final JTable itemsTable;

    private Runnable onBack;
    private Runnable onPickFromCatalog;
    private java.util.function.Consumer<Long> onSaved;

    public BorrowTransactionPanel() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        add(buildBorrowerPanel(), BorderLayout.NORTH);

        itemsModel = new DefaultTableModel(
                new String[]{"Accession No", "Title", "Author", "Due Date", "Source Table", "Accession ID"},
                0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        itemsTable = new JTable(itemsModel);
        itemsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        add(buildItemsPanel(), BorderLayout.CENTER);
        add(buildButtonsPanel(), BorderLayout.SOUTH);

        hideColumn(COL_SOURCE_TABLE);
        hideColumn(COL_ACCESSION_ID);

        updateDueDateFromLoanDays();
        // loan duration is fixed to 5 days (read-only); no change listener needed

        // default borrower type to Student and set student level label
        borrowerTypeCombo.setSelectedItem("Student");
        lblStudentLevel.setVisible(true);
        cbStudentLevel.setSelectedIndex(0);
        studentLevelValue.setText(cbStudentLevel.getItemAt(0));

        // default surrender type (label)
        cbSurrender.setSelectedIndex(0);
        surrenderTypeValue.setText(cbSurrender.getItemAt(0));

        // lookup existing borrower by ID when ID field loses focus or Enter is pressed
        borrowerIdField.addActionListener(e -> lookupBorrowerById());
        borrowerIdField.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusLost(java.awt.event.FocusEvent e) {
                lookupBorrowerById();
            }
        });

        // show/hide other surrender input is driven by the stored surrenderType value
        // ensure surrenderOtherField visibility reflects initial value
        surrenderOtherField.setVisible("Other".equals(cbSurrender.getSelectedItem()));

        // Prevent digits from being typed into the borrower name field.
        try {
            ((AbstractDocument) borrowerNameField.getDocument()).setDocumentFilter(new NameFilter());
        } catch (Exception ignore) {
            // best-effort: if document filter cannot be set, we'll validate on save
        }

        // Show hint when the borrower name field is focused
        borrowerNameField.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusGained(java.awt.event.FocusEvent e) {
                borrowerNameHint.setVisible(true);
            }

            @Override
            public void focusLost(java.awt.event.FocusEvent e) {
                borrowerNameHint.setVisible(false);
            }
        });

        borrowerTypeCombo.addActionListener(e -> {
            String sel = (String) borrowerTypeCombo.getSelectedItem();
            boolean isStudent = sel != null && sel.toLowerCase().startsWith("student");
            lblStudentLevel.setVisible(isStudent);
            // show the student level label when borrower type is Student
            studentLevelValue.setVisible(isStudent);
        });
    }

    public void setOnBack(Runnable onBack) {
        this.onBack = onBack;
    }

    public void setOnPickFromCatalog(Runnable onPickFromCatalog) {
        this.onPickFromCatalog = onPickFromCatalog;
    }

    public void setOnSaved(java.util.function.Consumer<Long> onSaved) {
        this.onSaved = onSaved;
    }

    public void addFromCatalog(Accession a, String table) {
        if (a == null) return;
            String due = safe(dueDateValue.getText());
        if (due.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Due Date is required.", "Missing Due Date", JOptionPane.WARNING_MESSAGE);
                dueDateValue.requestFocusInWindow();
            return;
        }

        itemsModel.addRow(new Object[]{
                safe(a.accessionNo),
                safe(a.title),
                safe(a.author),
                due,
                safe(table),
                a.accessionId
        });
    }

    public void resetForm() {
        borrowerIdField.setText("");
        borrowerNameField.setText("");
        borrowerAddressField.setText("");
        borrowerContactNoField.setText("");
        borrowerEmailField.setText("");
        borrowerTypeCombo.setSelectedItem("Student");
        cbStudentLevel.setSelectedIndex(0);
        lblStudentLevel.setVisible(true);
        cbStudentLevel.setVisible(true);
        // reset to default 5
        // (loanDaysValue is read-only label showing 5)
        updateDueDateFromLoanDays();

        // inputs removed; nothing to clear here
        itemsModel.setRowCount(0);

        SwingUtilities.invokeLater(() -> borrowerIdField.requestFocusInWindow());
        // ensure editable mode when resetting
        // always show fixed (read-only) borrower info; inputs are hidden
        showRegisteredBorrowerInfo(false);
        currentBorrowerRecord = null;
    }

    /**
     * Populate borrower input fields from a RegisterBorrowerDialog.Result
     */
    public void populateBorrowerFromRegistration(RegisterBorrowerDialog.Result res) {
        if (res == null) return;
        borrowerIdField.setText(res.idNumber != null ? res.idNumber : "");
        borrowerNameField.setText(res.name != null ? res.name : "");
        borrowerAddressField.setText(res.address != null ? res.address : "");
        borrowerContactNoField.setText(res.contact != null ? res.contact : "");
        borrowerEmailField.setText(res.email != null ? res.email : "");
        // Set borrower type and student level. The stored borrowerType may contain a combined value
        // like "Student - Senior High"; handle both cases.
        if (res.borrowerType != null) {
            String bt = res.borrowerType;
            if (bt.contains(" - ")) {
                String[] parts = bt.split(" - ", 2);
                borrowerTypeCombo.setSelectedItem(parts[0]);
                if (parts.length > 1) cbStudentLevel.setSelectedItem(parts[1]);
                // update read-only label
                studentLevelValue.setText(parts.length > 1 ? parts[1] : "");
            } else {
                borrowerTypeCombo.setSelectedItem(bt);
                if (res.studentLevel != null) cbStudentLevel.setSelectedItem(res.studentLevel);
                if (res.studentLevel != null) studentLevelValue.setText(res.studentLevel);
            }
        } else {
            borrowerTypeCombo.setSelectedItem("Student");
            if (res.studentLevel != null) cbStudentLevel.setSelectedItem(res.studentLevel);
            if (res.studentLevel != null) studentLevelValue.setText(res.studentLevel);
        }

        // Surrender type (from registration) — update surrender combo if provided
        if (res.surrenderType != null) {
            try { cbSurrender.setSelectedItem(res.surrenderType); } catch (Exception ignore) {}
            // update read-only label and other-field visibility
            surrenderTypeValue.setText(res.surrenderType);
            surrenderOtherField.setVisible("Other".equals(res.surrenderType));
        }
        // show read-only values (registered)
        borrowerNameValue.setText(borrowerNameField.getText());
        borrowerAddressValue.setText(borrowerAddressField.getText());
        sectionValue.setText(sectionField.getText());
        contactValue.setText(borrowerContactNoField.getText());
        emailValue.setText(borrowerEmailField.getText());
        // set read-only label values for student level and surrender type
        studentLevelValue.setText(cbStudentLevel.getSelectedItem() == null ? "" : String.valueOf(cbStudentLevel.getSelectedItem()));
        surrenderTypeValue.setText(cbSurrender.getSelectedItem() == null ? "" : String.valueOf(cbSurrender.getSelectedItem()));
        // set current borrower record from registration result
        BorrowerDao.BorrowerRecord rec = new BorrowerDao.BorrowerRecord();
        rec.borrowerId = res.idNumber;
        rec.borrowerName = res.name;
        rec.borrowerAddress = res.address;
        rec.contactNo = res.contact;
        rec.email = res.email;
        rec.borrowerType = res.borrowerType;
        rec.studentLevel = res.studentLevel;
        rec.surrenderType = res.surrenderType;
        currentBorrowerRecord = rec;
        // show the compact registered info panel and hide editable inputs
        showRegisteredBorrowerInfo(true);
    }

    private JPanel buildBorrowerPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBorder(BorderFactory.createTitledBorder("Borrower"));

        GridBagConstraints gbc = new GridBagConstraints();
        // slightly reduce horizontal padding so labels and values appear closer
        gbc.insets = new Insets(6, 4, 6, 4);
        gbc.anchor = GridBagConstraints.LINE_START;

        // Row 0: Borrower ID and Type
        gbc.gridy = 0;
        gbc.gridx = 0;
        gbc.weightx = 0;
        gbc.fill = GridBagConstraints.NONE;
        p.add(new JLabel("ID Number:"), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        p.add(borrowerIdField, gbc);

        gbc.gridx = 2;
        gbc.weightx = 0;
        gbc.fill = GridBagConstraints.NONE;
        p.add(new JLabel("Borrower Type:"), gbc);

        gbc.gridx = 3;
        gbc.weightx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        p.add(borrowerTypeCombo, gbc);

        // Row 1: student level (may be hidden) and surrender type
        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.weightx = 0;
        gbc.fill = GridBagConstraints.NONE;
        p.add(lblStudentLevel, gbc);

        gbc.gridx = 1;
        // give left field a bit less weight so right-side controls have space
        gbc.weightx = 0.6;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        // show student level as bold, non-editable label (no dropdown)
        studentLevelValue.setFont(studentLevelValue.getFont().deriveFont(Font.BOLD, studentLevelValue.getFont().getSize2D()));
        studentLevelValue.setVisible(true);
        p.add(studentLevelValue, gbc);

        gbc.gridx = 2;
        gbc.weightx = 0;
        gbc.fill = GridBagConstraints.NONE;
        p.add(lblSurrender, gbc);

        gbc.gridx = 3;
        // allow the surrender control to take remaining width on the right
        gbc.weightx = 0.4;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        // show surrender type as bold, non-editable label (no dropdown)
        surrenderTypeValue.setFont(surrenderTypeValue.getFont().deriveFont(Font.BOLD, surrenderTypeValue.getFont().getSize2D()));
        surrenderTypeValue.setVisible(true);
        p.add(surrenderTypeValue, gbc);

        // optional 'other' input (hidden by default) - placed below the surrender dropdown
        gbc.gridx = 3;
        gbc.gridy = 2;
        gbc.weightx = 0.5;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        surrenderOtherField.setVisible(false);
        p.add(surrenderOtherField, gbc);

        // Row 3: Borrower Name (span)
        gbc.gridx = 0;
        gbc.gridy = 3;
        gbc.weightx = 0;
        gbc.fill = GridBagConstraints.NONE;
        p.add(borrowerNameLabel, gbc);

        gbc.gridx = 1;
        gbc.gridwidth = 3;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        p.add(borrowerNameField, gbc);
        // add read-only labels (hidden by default) in the same cells as the editable fields
        gbc.gridx = 1;
        gbc.gridwidth = 3;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        borrowerNameValue.setFont(borrowerNameValue.getFont().deriveFont(Font.BOLD, borrowerNameValue.getFont().getSize2D()));
        borrowerNameValue.setVisible(false);
        p.add(borrowerNameValue, gbc);
        gbc.gridwidth = 1;
        gbc.gridwidth = 1;

        // Hint row under borrower name
        gbc.gridx = 1;
        gbc.gridy = 4;
        gbc.gridwidth = 3;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        borrowerNameHint.setForeground(Color.DARK_GRAY);
        borrowerNameHint.setFont(borrowerNameHint.getFont().deriveFont(Font.ITALIC, 11f));
        borrowerNameHint.setVisible(false);
        p.add(borrowerNameHint, gbc);
        gbc.gridwidth = 1;

        // Row 4: Address (moved up to reduce spacing)
        gbc.gridx = 0;
        gbc.gridy = 4;
        gbc.weightx = 0;
        gbc.fill = GridBagConstraints.NONE;
        p.add(addressLabel, gbc);

        gbc.gridx = 1;
        gbc.gridwidth = 3;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        p.add(borrowerAddressField, gbc);
        borrowerAddressValue.setVisible(false);
        p.add(borrowerAddressValue, gbc);
        gbc.gridwidth = 1;

        // Row 5: Section, Contact
        gbc.gridx = 0;
        gbc.gridy = 5;
        gbc.weightx = 0;
        gbc.fill = GridBagConstraints.NONE;
        p.add(sectionLabel, gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.4;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        p.add(sectionField, gbc);
        // contact placed on the right
        gbc.gridx = 2;
        gbc.weightx = 0;
        gbc.fill = GridBagConstraints.NONE;
        p.add(contactLabel, gbc);

        gbc.gridx = 3;
        gbc.weightx = 0.6;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        p.add(borrowerContactNoField, gbc);
        // align contact value to left so it appears closer to the label
        contactValue.setHorizontalAlignment(SwingConstants.LEFT);
        contactValue.setVisible(false);
        p.add(contactValue, gbc);

        // Row 6: Email (moved up)
        gbc.gridx = 0;
        gbc.gridy = 6;
        gbc.weightx = 0;
        gbc.fill = GridBagConstraints.NONE;
        p.add(emailLabel, gbc);

        gbc.gridx = 1;
        gbc.gridwidth = 3;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        p.add(borrowerEmailField, gbc);
        emailValue.setVisible(false);
        p.add(emailValue, gbc);
        gbc.gridwidth = 1;

        // Row 8: Borrow Date, Loan Days
        gbc.gridwidth = 1;
        gbc.fill = GridBagConstraints.NONE;

        gbc.gridx = 0;
        gbc.gridy = 8;
        gbc.weightx = 0;
        p.add(new JLabel("Borrow Date:"), gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.4;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        p.add(borrowDateValue, gbc);

        gbc.gridx = 2;
        gbc.weightx = 0;
        gbc.fill = GridBagConstraints.NONE;
        p.add(new JLabel("Borrow Duration (Days):"), gbc);

        gbc.gridx = 3;
        gbc.weightx = 0.6;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        p.add(loanDaysValue, gbc);

        // Row 9: Due Date
        gbc.gridx = 0;
        gbc.gridy = 9;
        gbc.weightx = 0;
        gbc.fill = GridBagConstraints.NONE;
        p.add(new JLabel("Due Date (YYYY-MM-DD):"), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        dueDateValue.setFont(dueDateValue.getFont().deriveFont(Font.BOLD, dueDateValue.getFont().getSize2D()));
        p.add(dueDateValue, gbc);

        // Hide Address and Section labels permanently; values start hidden and will appear on lookup
        addressLabel.setVisible(false);
        sectionLabel.setVisible(false);
        borrowerAddressField.setVisible(false);
        sectionField.setVisible(false);

        borrowerNameValue.setVisible(false);
        borrowerAddressValue.setVisible(false);
        sectionValue.setVisible(false);
        contactValue.setVisible(false);
        emailValue.setVisible(false);

        return p;
    }

    private JPanel buildItemsPanel() {
        JPanel p = new JPanel(new BorderLayout(8, 8));
        p.setBorder(BorderFactory.createTitledBorder("Items"));

        JPanel addRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        JButton pickBtn = new JButton("Pick From Catalog");
        JButton removeBtn = new JButton("Remove Selected");
        addRow.add(pickBtn);
        addRow.add(removeBtn);

        // Pick opens the catalog selection (no free-text accession entry)
        pickBtn.addActionListener(e -> pickFromCatalog());
        removeBtn.addActionListener(e -> removeSelectedItem());

        p.add(addRow, BorderLayout.NORTH);
        p.add(new JScrollPane(itemsTable), BorderLayout.CENTER);

        return p;
    }

    private JPanel buildButtonsPanel() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));

        JButton saveBtn = new JButton("Save Borrow Transaction");
        JButton clearBtn = new JButton("Clear");
        JButton registerBtn = new JButton("Register Borrower");
        JButton backBtn = new JButton("Back");

        saveBtn.addActionListener(e -> onConfirm());
        clearBtn.addActionListener(e -> resetForm());
        registerBtn.addActionListener(e -> {
            Window owner = SwingUtilities.getWindowAncestor(BorrowTransactionPanel.this);
            RegisterBorrowerDialog.Result res = RegisterBorrowerDialog.showDialog(owner);
            if (res != null) {
                // populate fields with registered borrower data
                borrowerIdField.setText(res.idNumber != null ? res.idNumber : "");
                borrowerNameField.setText(res.name != null ? res.name : "");
                borrowerAddressField.setText(res.address != null ? res.address : "");
                borrowerContactNoField.setText(res.contact != null ? res.contact : "");
                borrowerEmailField.setText(res.email != null ? res.email : "");
                borrowerTypeCombo.setSelectedItem(res.borrowerType != null ? res.borrowerType : "Student");
                cbStudentLevel.setSelectedItem(res.studentLevel != null ? res.studentLevel : cbStudentLevel.getItemAt(0));
            }
        });
        backBtn.addActionListener(e -> {
            if (onBack != null) onBack.run();
        });

        p.add(saveBtn);
        p.add(clearBtn);
        p.add(registerBtn);
        p.add(backBtn);

        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & java.awt.event.HierarchyEvent.SHOWING_CHANGED) != 0 && isShowing()) {
                JRootPane rootPane = SwingUtilities.getRootPane(this);
                if (rootPane != null) rootPane.setDefaultButton(saveBtn);
            }
        });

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
        // Free-text accession/title/author inputs were removed.
        // Delegate adding items to the catalog picker instead.
        pickFromCatalog();
    }

    private void removeSelectedItem() {
        int row = itemsTable.getSelectedRow();
        if (row < 0) return;
        itemsModel.removeRow(row);
    }

    private void onConfirm() {
        String borrowerName;
        if (currentBorrowerRecord != null) borrowerName = safe(currentBorrowerRecord.borrowerName); else borrowerName = safe(borrowerNameField.getText());
        // DEBUG: log attempt
        System.out.println("[DEBUG] onConfirm() called");
        System.out.println("[DEBUG] borrowerIdField='" + safe(borrowerIdField.getText()) + "'");
        System.out.println("[DEBUG] borrowerName='" + borrowerName + "'");
        System.out.println("[DEBUG] borrowerType='" + String.valueOf(borrowerTypeCombo.getSelectedItem()) + "'");
        System.out.println("[DEBUG] studentLevelVisible='" + cbStudentLevel.isVisible() + "' studentLevel='" + cbStudentLevel.getSelectedItem() + "'");
        if ((borrowerNameField.isVisible() || borrowerNameValue.isVisible()) && borrowerName.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Borrower Name is required.", "Missing Borrower", JOptionPane.WARNING_MESSAGE);
            borrowerNameField.requestFocusInWindow();
            return;
        }

        // Validate borrower name does not contain digits (only when visible)
        if ((borrowerNameField.isVisible() || borrowerNameValue.isVisible()) && borrowerName.matches(".*\\d.*")) {
            JOptionPane.showMessageDialog(this, "Borrower Name must not contain numbers.", "Invalid Name", JOptionPane.WARNING_MESSAGE);
            borrowerNameField.requestFocusInWindow();
            return;
        }

        // If surrender type is Other, require the other value
        if ("Other".equals(cbSurrender.getSelectedItem())) {
            if (safe(surrenderOtherField.getText()).isEmpty()) {
                JOptionPane.showMessageDialog(this, "Please enter the surrendered ID for 'Other' surrender type.", "Missing Surrender ID", JOptionPane.WARNING_MESSAGE);
                surrenderOtherField.requestFocusInWindow();
                return;
            }
        }

        LocalDate borrowDate = LocalDate.now();
        LocalDate dueDate;
        try {
            dueDate = LocalDate.parse(safe(dueDateValue.getText()), DATE_FMT);
        } catch (DateTimeParseException ex) {
            JOptionPane.showMessageDialog(this, "Due Date must be in YYYY-MM-DD format.", "Invalid Due Date", JOptionPane.WARNING_MESSAGE);
            // focus cannot be set on a label; focus the panel instead
            this.requestFocusInWindow();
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
            // Only open the picker when the user explicitly clicks OK.
            if (opt == 0) pickFromCatalog();
            return;
        }

        System.out.println("[DEBUG] items count=" + itemsModel.getRowCount());

        int ok = JOptionPane.showConfirmDialog(
                this,
                "Confirm this borrow transaction?\n\nBorrower: " + borrowerName +
                        "\nItems: " + itemsModel.getRowCount() +
                        "\nDue Date: " + safe(dueDateField.getText()),
                "Confirm Save",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE
        );
        if (ok != JOptionPane.YES_OPTION) return;

        List<BorrowDao.BorrowItemInput> items = new ArrayList<>();
        for (int r = 0; r < itemsModel.getRowCount(); r++) {
            BorrowDao.BorrowItemInput it = new BorrowDao.BorrowItemInput();
            it.accessionNo = safe(String.valueOf(itemsModel.getValueAt(r, COL_ACCESSION_NO)));
            it.title = safe(String.valueOf(itemsModel.getValueAt(r, COL_TITLE)));
            it.author = safe(String.valueOf(itemsModel.getValueAt(r, COL_AUTHOR)));

            Object st = itemsModel.getValueAt(r, COL_SOURCE_TABLE);
            it.sourceTable = st == null ? null : String.valueOf(st);

            Object idObj = itemsModel.getValueAt(r, COL_ACCESSION_ID);
            if (idObj instanceof Integer) {
                it.accessionId = (Integer) idObj;
            } else {
                it.accessionId = null;
            }

            try {
                it.dueDate = LocalDate.parse(safe(String.valueOf(itemsModel.getValueAt(r, COL_DUE_DATE))), DATE_FMT);
            } catch (DateTimeParseException ex) {
                JOptionPane.showMessageDialog(this, "Row " + (r + 1) + " has an invalid Due Date.", "Invalid Item", JOptionPane.WARNING_MESSAGE);
                return;
            }

            items.add(it);
        }

        try {
            String borrowerIdValue = safe(borrowerIdField.getText());
            if (borrowerIdValue.isEmpty()) {
                borrowerIdValue = "BRW" + System.currentTimeMillis();
                borrowerIdField.setText(borrowerIdValue);
            }

                // use currentBorrowerRecord values if available (fields may be hidden)
                String addr = currentBorrowerRecord != null ? safe(currentBorrowerRecord.borrowerAddress) : safe(borrowerAddressField.getText());
                String contact = currentBorrowerRecord != null ? safe(currentBorrowerRecord.contactNo) : safe(borrowerContactNoField.getText());
                String email = currentBorrowerRecord != null ? safe(currentBorrowerRecord.email) : safe(borrowerEmailField.getText());
                String borrowerTypeWithLevel = (String.valueOf(borrowerTypeCombo.getSelectedItem()) + (cbStudentLevel.isVisible() && "Student".equals(borrowerTypeCombo.getSelectedItem()) ? " - " + cbStudentLevel.getSelectedItem() : ""));
                if (currentBorrowerRecord != null && currentBorrowerRecord.borrowerType != null) {
                borrowerTypeWithLevel = currentBorrowerRecord.borrowerType + (currentBorrowerRecord.studentLevel != null && !currentBorrowerRecord.studentLevel.isBlank() ? " - " + currentBorrowerRecord.studentLevel : "");
                }

                long borrowId = borrowDao.createBorrowTransaction(
                    borrowerIdValue,
                    borrowerName,
                    addr,
                    contact,
                    email,
                    borrowerTypeWithLevel,
                    borrowDate,
                    dueDate,
                    // use fixed 5-day duration
                    Integer.parseInt(loanDaysValue.getText()),
                    items
                );
            JOptionPane.showMessageDialog(this, "Borrow transaction saved. Transaction ID: " + borrowId, "Saved", JOptionPane.INFORMATION_MESSAGE);
            resetForm();
            if (onSaved != null) onSaved.accept(borrowId);
        } catch (SQLException ex) {
            // DEBUG: print stack trace to console for easier diagnosis
            System.err.println("[ERROR] Failed to save borrow transaction: " + ex.getMessage());
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, "DB error: " + ex.getMessage(), "Save Failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void lookupBorrowerById() {
        String id = safe(borrowerIdField.getText());
        if (id.isEmpty()) return;
        SwingUtilities.invokeLater(() -> {
            try {
                    BorrowerDao.BorrowerRecord bi = borrowerDao.findById(id);
                    if (bi == null) {
                    // nothing found; prompt to register
                    int opt = JOptionPane.showConfirmDialog(this, "No borrower record found for ID '" + id + "'.\nDo you want to register this borrower now?", "Borrower Not Found", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
                    if (opt == JOptionPane.YES_OPTION) {
                        Window owner = SwingUtilities.getWindowAncestor(this);
                        RegisterBorrowerDialog.Result res = RegisterBorrowerDialog.showDialog(owner);
                        if (res != null) populateBorrowerFromRegistration(res);
                    }
                    // ensure fields are editable when no record is found
                    showRegisteredBorrowerInfo(false);
                    } else {
                        // If the selected borrower type does not match the record's type, do not show info.
                        String selType = String.valueOf(borrowerTypeCombo.getSelectedItem());
                        String recType = bi.borrowerType == null ? "" : bi.borrowerType.split(" - ", 2)[0];
                        if (!recType.isBlank() && !selType.equalsIgnoreCase(recType)) {
                            // keep fields hidden and inform the user about mismatch
                            SwingUtilities.invokeLater(() -> {
                                showRegisteredBorrowerInfo(false);
                                currentBorrowerRecord = null;
                                JOptionPane.showMessageDialog(this,
                                        "ID found but borrower type is '" + recType + "' — does not match selected type '" + selType + "'.",
                                        "Type Mismatch",
                                        JOptionPane.INFORMATION_MESSAGE);
                            });
                        } else {
                                    // populate fixed (read-only) labels from found record
                                    borrowerNameValue.setText(bi.borrowerName != null ? bi.borrowerName : "");
                                    borrowerAddressValue.setText(bi.borrowerAddress != null ? bi.borrowerAddress : "");
                                    contactValue.setText(bi.contactNo != null ? bi.contactNo : "");
                                    emailValue.setText(bi.email != null ? bi.email : "");
                                    // set student level / surrender read-only labels
                                    studentLevelValue.setText(bi.studentLevel != null ? bi.studentLevel : "");
                                    surrenderTypeValue.setText(bi.surrenderType != null ? bi.surrenderType : "");
                            // remember current record
                            currentBorrowerRecord = bi;
                                        // set surrender type if present
                                        if (bi.surrenderType != null) {
                                            try { cbSurrender.setSelectedItem(bi.surrenderType); } catch (Exception ignore) {}
                                            surrenderTypeValue.setText(bi.surrenderType != null ? bi.surrenderType : "");
                                            surrenderOtherField.setVisible("Other".equals(bi.surrenderType));
                                        }
                            showRegisteredBorrowerInfo(true);
                        }
                    }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Failed to lookup borrower: " + ex.getMessage(), "Lookup Error", JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    private void showRegisteredBorrowerInfo(boolean registered) {
        // Always hide Address/Section inputs and labels
        addressLabel.setVisible(false);
        borrowerAddressField.setVisible(false);
        borrowerAddressValue.setVisible(false);
        sectionLabel.setVisible(false);
        sectionField.setVisible(false);
        sectionValue.setVisible(false);

        // Always hide editable inputs; show only fixed labels (may be blank)
        borrowerNameField.setVisible(false);
        borrowerNameValue.setVisible(true);
        borrowerNameHint.setVisible(false);

        borrowerContactNoField.setVisible(false);
        contactValue.setVisible(true);

        borrowerEmailField.setVisible(false);
        emailValue.setVisible(true);

        // Toggle student level and surrender controls vs read-only labels
        if (registered) {
            // keep borrower type dropdown visible and enabled so user can still change it
            borrowerTypeCombo.setVisible(true);
            borrowerTypeCombo.setEnabled(true);

            lblStudentLevel.setVisible(true);
            cbStudentLevel.setVisible(false);
            studentLevelValue.setVisible(true);

            lblSurrender.setVisible(true);
            cbSurrender.setVisible(false);
            surrenderTypeValue.setVisible(true);

            // 'Other' surrender field is not editable for registered borrowers
            surrenderOtherField.setVisible(false);
        } else {
            // show editable controls
            borrowerTypeCombo.setVisible(true);
            lblStudentLevel.setVisible(true);
            cbStudentLevel.setVisible(true);
            studentLevelValue.setVisible(false);

            lblSurrender.setVisible(true);
            cbSurrender.setVisible(true);
            surrenderTypeValue.setVisible(false);

            // show/hide other field based on combo selection
            surrenderOtherField.setVisible("Other".equals(cbSurrender.getSelectedItem()));
        }

        // If registered, move focus to borrow date; otherwise keep ID focused
        if (registered) SwingUtilities.invokeLater(() -> borrowDateValue.requestFocusInWindow()); else SwingUtilities.invokeLater(() -> borrowerIdField.requestFocusInWindow());
        revalidate();
        repaint();
    }

    // DocumentFilter that prevents digits from being inserted into the field.
    private static class NameFilter extends DocumentFilter {
        @Override
        public void insertString(FilterBypass fb, int offset, String string, AttributeSet attr) throws BadLocationException {
            if (string == null) return;
            String cleaned = string.replaceAll("\\d", "");
            super.insertString(fb, offset, cleaned, attr);
        }

        @Override
        public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs) throws BadLocationException {
            if (text == null) return;
            String cleaned = text.replaceAll("\\d", "");
            super.replace(fb, offset, length, cleaned, attrs);
        }
    }

    private void pickFromCatalog() {
        if (onPickFromCatalog != null) {
            onPickFromCatalog.run();
            return;
        }

        // Fallback: if not wired to a panel picker, use the dialog.
        Window owner = SwingUtilities.getWindowAncestor(this);
        SelectAccessionDialog dlg = new SelectAccessionDialog(owner);
        dlg.setOnSelected((a, table) -> addFromCatalog(a, table));
        dlg.setVisible(true);
    }

    private void hideColumn(int modelIndex) {
        int viewIndex = itemsTable.convertColumnIndexToView(modelIndex);
        if (viewIndex < 0) return;
        itemsTable.getColumnModel().getColumn(viewIndex).setMinWidth(0);
        itemsTable.getColumnModel().getColumn(viewIndex).setMaxWidth(0);
        itemsTable.getColumnModel().getColumn(viewIndex).setPreferredWidth(0);
    }

    private static String safe(String s) {
        return s == null ? "" : s.trim();
    }
}
