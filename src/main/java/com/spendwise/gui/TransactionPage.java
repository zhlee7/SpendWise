/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.spendwise.gui;

import com.spendwise.exception.InvalidTransactionException;
import com.spendwise.transaction.Transaction;
import com.spendwise.transaction.TransactionManager;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableRowSorter;

/**
 *Transaction management page using the shared transaction backend
 * @author ziaho
 */
public class TransactionPage extends JPanel {

    private final TransactionManager transactions;
    private final Runnable onChanged;

    private JTable table;
    private JComboBox<String> filterBox;
    private JTextField searchField;
    private JLabel countLabel;
    private TableRowSorter<TransactionTableModel> sorter;

    // Constructor for standalone usage
    public TransactionPage(TransactionManager transactions) {
        this(transactions, null);
    }

    // Constructor with optional integration callback
    public TransactionPage(TransactionManager transactions, Runnable onChanged) {
        super(new BorderLayout());
        this.transactions = transactions;
        this.onChanged = onChanged;
        refresh();
    }

    // Rebuild the page using the current data and theme
    public void refresh() {

        String filter = filterBox == null ? "All" : (String) filterBox.getSelectedItem();
        String search = searchField == null ? "" : searchField.getText();

        removeAll();

        JPanel background = UIComponents.pageBackground(new BorderLayout(0, 14));
        background.setBorder(new EmptyBorder(16, 20, 20, 20));

        JPanel header = vertical();

        header.add(UIComponents.caption("SPENDWISE / TRANSACTIONS"));
        header.add(UIComponents.label("Track every ringgit.", ThemeManager.TITLE, ThemeManager.TEXT));
        header.add(UIComponents.caption("Manage your income and expenses in one place."));
        header.add(Box.createVerticalStrut(14));
        header.add(summary());

        background.add(header, BorderLayout.NORTH);
        background.add(transactionCard(filter, search), BorderLayout.CENTER);

        add(background, BorderLayout.CENTER);

        revalidate();
        repaint();
    }

    // All calculations come from the existing backend
    private JPanel summary() {

        JPanel row = UIComponents.panel(new GridLayout(1, 3, 12, 0));

        JPanel balance = UIComponents.oceanCard(new BorderLayout(0, 6));

        balance.add(UIComponents.label("RECORDED BALANCE", ThemeManager.SMALL, Color.WHITE), BorderLayout.NORTH);
        balance.add(UIComponents.label(money(transactions.getBalance()), ThemeManager.NUMBER, Color.WHITE), BorderLayout.CENTER);

        row.add(balance);
        row.add(metric("TOTAL INCOME", transactions.getTotalIncome(), ThemeManager.SUCCESS));
        row.add(metric("TOTAL EXPENSES", transactions.getTotalExpenses(), ThemeManager.DANGER_TEXT));

        return row;
    }

    // Create an individual financial summary card
    private JPanel metric(String title, double amount, Color color) {

        JPanel card = UIComponents.card(new BorderLayout(0, 6));

        card.add(UIComponents.caption(title), BorderLayout.NORTH);
        card.add(UIComponents.label(money(amount), ThemeManager.NUMBER, color), BorderLayout.CENTER);

        return card;
    }

    // Create the transaction history card
    private JPanel transactionCard(String filter, String search) {

        JPanel card = UIComponents.card(new BorderLayout(0, 12));

        JPanel header = vertical();

        header.add(UIComponents.heading("Transaction history"));
        header.add(Box.createVerticalStrut(8));

        // Search and filter controls
        JPanel controls = UIComponents.panel(new BorderLayout(8, 0));

        searchField = UIComponents.input(search, 16);
        searchField.setToolTipText("Search transaction records");

        filterBox = combo(new String[]{"All", "INCOME", "EXPENSE"});
        filterBox.setSelectedItem(filter);

        controls.add(UIComponents.caption("Search"), BorderLayout.WEST);
        controls.add(searchField, BorderLayout.CENTER);
        controls.add(filterBox, BorderLayout.EAST);

        header.add(controls);

        card.add(header, BorderLayout.NORTH);

        // Create the transaction table
        TransactionTableModel model = new TransactionTableModel(transactions.getTransactions());

        table = new JTable(model);

        styleTable();

        // Enable table sorting and filtering
        sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);

        JScrollPane scroll = new JScrollPane(table);

        scroll.setBorder(BorderFactory.createLineBorder(ThemeManager.BORDER));
        scroll.getViewport().setBackground(ThemeManager.CARD);

        card.add(scroll, BorderLayout.CENTER);

        // Record count and action buttons
        JPanel footer = vertical();

        countLabel = UIComponents.caption("");

        footer.add(countLabel);
        footer.add(Box.createVerticalStrut(8));

        JPanel actions = UIComponents.panel(new FlowLayout(FlowLayout.LEFT, 8, 0));

        JButton addButton = UIComponents.button("Add transaction");
        JButton editButton = UIComponents.button("Edit selected");
        JButton deleteButton = UIComponents.button("Delete selected", ThemeManager.DANGER_BG, ThemeManager.DANGER_TEXT);

        // Add transaction
        addButton.addActionListener(e -> transactionDialog(null));

        // Edit selected transaction
        editButton.addActionListener(e -> {

            Transaction selected = selectedTransaction();

            if (selected != null) {
                transactionDialog(selected);
            }
        });

        // Delete selected transaction
        deleteButton.addActionListener(e -> deleteSelected());

        actions.add(addButton);
        actions.add(editButton);
        actions.add(deleteButton);

        footer.add(actions);

        card.add(footer, BorderLayout.SOUTH);

        // Apply filter when the selected type changes
        filterBox.addActionListener(e -> applyFilter());

        // Apply search whenever the search field changes
        searchField.getDocument().addDocumentListener(new DocumentListener() {

            @Override
            public void insertUpdate(DocumentEvent e) {
                applyFilter();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                applyFilter();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                applyFilter();
            }
        });

        applyFilter();

        return card;
    }

    // Apply the shared theme to the transaction table
    private void styleTable() {

        table.setFont(ThemeManager.BODY);
        table.setForeground(ThemeManager.TEXT);
        table.setBackground(ThemeManager.CARD);
        table.setGridColor(ThemeManager.BORDER);

        table.setSelectionBackground(ThemeManager.PRIMARY);
        table.setSelectionForeground(Color.WHITE);

        table.setRowHeight(34);
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        // Table header
        table.getTableHeader().setFont(ThemeManager.BODY.deriveFont(Font.BOLD));
        table.getTableHeader().setBackground(ThemeManager.PRIMARY);
        table.getTableHeader().setForeground(Color.WHITE);
        table.getTableHeader().setReorderingAllowed(false);

        // Preferred column widths
        table.getColumnModel().getColumn(0).setPreferredWidth(42);
        table.getColumnModel().getColumn(1).setPreferredWidth(95);
        table.getColumnModel().getColumn(5).setPreferredWidth(190);

        // Format amounts as Malaysian Ringgit
        table.getColumnModel().getColumn(4).setCellRenderer(new DefaultTableCellRenderer() {

            @Override
            protected void setValue(Object value) {

                setHorizontalAlignment(SwingConstants.RIGHT);

                setText(value instanceof Number ? money(((Number) value).doubleValue()) : "");
            }
        });
    }

    // Filter transaction records by type and search text
    private void applyFilter() {

        String type = (String) filterBox.getSelectedItem();
        String query = searchField.getText().trim().toLowerCase(Locale.ROOT);

        sorter.setRowFilter(new RowFilter<TransactionTableModel, Integer>() {

            @Override
            public boolean include(Entry<? extends TransactionTableModel, ? extends Integer> entry) {

                // Check the transaction type
                if (!"All".equals(type) && !type.equals(entry.getStringValue(2))) {
                    return false;
                }

                // Search across transaction information
                for (int i = 0; i < entry.getValueCount(); i++) {

                    if (entry.getStringValue(i).toLowerCase(Locale.ROOT).contains(query)) {
                        return true;
                    }
                }

                return false;
            }
        });

        countLabel.setText("Showing " + table.getRowCount() + " of " + transactions.getTransactionCount() + " transactions");
    }

    // Retrieve a transaction using its actual ID
    private Transaction selectedTransaction() {

        int row = table.getSelectedRow();

        if (row == -1) {

            JOptionPane.showMessageDialog(this, "Please select a transaction first.", "No selection", JOptionPane.WARNING_MESSAGE);

            return null;
        }

        // Convert the visible row after sorting or filtering
        int modelRow = table.convertRowIndexToModel(row);

        int id = (Integer) table.getModel().getValueAt(modelRow, 0);

        return transactions.findTransactionById(id);
    }

    // A shared form handles adding and editing
    private void transactionDialog(Transaction selected) {

        boolean editing = selected != null;

        String title = editing ? "Edit transaction" : "Add transaction";

        JComboBox<String> type = combo(new String[]{"INCOME", "EXPENSE"});
        JComboBox<String> category = combo(new String[0]);

        JTextField date = UIComponents.input(editing ? selected.getDate().toString() : LocalDate.now().toString(), 18);

        JTextField amount = UIComponents.input(editing ? Double.toString(selected.getAmount()) : "", 18);

        JTextField description = UIComponents.input(editing ? selected.getDescription() : "", 18);

        // Update available categories when transaction type changes
        type.addActionListener(e -> updateCategories(type, category));

        type.setSelectedItem(editing ? selected.getType() : "EXPENSE");

        updateCategories(type, category);

        // Display existing category when editing
        if (editing) {
            category.setSelectedItem(selected.getCategory());
        }

        // Construct the transaction form
        JPanel form = UIComponents.card(new GridLayout(0, 2, 10, 10));

        addField(form, "Type", type);
        addField(form, "Date (yyyy-MM-dd)", date);
        addField(form, "Category", category);
        addField(form, "Amount (RM)", amount);
        addField(form, "Description", description);

        // Keep form values available when validation fails
        while (true) {

            int answer = JOptionPane.showConfirmDialog(this, form, title, JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

            if (answer != JOptionPane.OK_OPTION) {
                return;
            }

            try {

                // Retrieve form values
                String selectedType = (String) type.getSelectedItem();
                String selectedCategory = (String) category.getSelectedItem();

                LocalDate transactionDate = LocalDate.parse(date.getText().trim());

                double transactionAmount = Double.parseDouble(amount.getText().trim());

                String transactionDescription = description.getText().trim();

                // Reuse backend CRUD methods
                if (editing) {

                    transactions.editTransaction(selected.getId(), selectedType, transactionDate, selectedCategory, transactionAmount, transactionDescription);

                } else {

                    transactions.addTransaction(selectedType, transactionDate, selectedCategory, transactionAmount, transactionDescription);
                }

            } catch (DateTimeParseException ex) {

                showError("Enter a valid date in yyyy-MM-dd format.");

                continue;

            } catch (NumberFormatException ex) {

                showError("Enter a valid numeric amount, for example 12.50.");

                continue;

            } catch (InvalidTransactionException ex) {

                showError(ex.getMessage());

                continue;
            }

            afterChange();

            return;
        }
    }

    // Retrieve categories from the shared backend
    private void updateCategories(JComboBox<String> type, JComboBox<String> category) {

        String[] categories = "INCOME".equals(type.getSelectedItem()) ? transactions.getIncomeCategories() : transactions.getExpenseCategories();

        category.removeAllItems();

        for (String item : categories) {
            category.addItem(item);
        }
    }

    // Delete a selected transaction after confirmation
    private void deleteSelected() {

        Transaction selected = selectedTransaction();

        if (selected == null) {
            return;
        }

        int answer = JOptionPane.showConfirmDialog(this, "Delete transaction #" + selected.getId() + " (" + selected.getCategory() + ", " + money(selected.getAmount()) + ")?", "Confirm deletion", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);

        if (answer != JOptionPane.YES_OPTION) {
            return;
        }

        try {

            transactions.deleteTransaction(selected.getId());

        } catch (InvalidTransactionException ex) {

            showError(ex.getMessage());

            return;
        }

        afterChange();
    }

    // Refresh the page after a successful operation
    private void afterChange() {

        refresh();

        if (onChanged != null) {
            onChanged.run();
        }
    }

    // Display validation errors
    private void showError(String message) {

        JOptionPane.showMessageDialog(this, message, "Invalid transaction", JOptionPane.ERROR_MESSAGE);
    }

    // Add a labelled input field
    private void addField(JPanel panel, String label, JComponent field) {

        panel.add(UIComponents.label(label, ThemeManager.BODY, ThemeManager.TEXT));
        panel.add(field);
    }

    // Create a themed combo box
    private JComboBox<String> combo(String[] values) {

        JComboBox<String> box = new JComboBox<>(values);

        box.setFont(ThemeManager.BODY);
        box.setBackground(ThemeManager.CARD);
        box.setForeground(ThemeManager.TEXT);

        box.setRenderer(new DefaultListCellRenderer() {

            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected, boolean focus) {

                Component c = super.getListCellRendererComponent(list, value, index, selected, focus);

                c.setBackground(selected ? ThemeManager.PRIMARY : ThemeManager.CARD);
                c.setForeground(selected ? Color.WHITE : ThemeManager.TEXT);

                return c;
            }
        });

        return box;
    }

    // Create a vertical panel
    private JPanel vertical() {

        JPanel panel = UIComponents.panel(null);

        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));

        return panel;
    }

    // Currency formatting
    private String money(double amount) {

        return String.format(Locale.ROOT, "RM%,.2f", amount);
    }

    // Read-only table model backed by a Transaction array
    private static class TransactionTableModel extends AbstractTableModel {

        private final Transaction[] records;

        private final String[] columns = {"ID", "Date", "Type", "Category", "Amount (RM)", "Description"};

        // Constructor
        TransactionTableModel(Transaction[] records) {

            this.records = records;
        }

        @Override
        public int getRowCount() {

            return records.length;
        }

        @Override
        public int getColumnCount() {

            return columns.length;
        }

        @Override
        public String getColumnName(int column) {

            return columns[column];
        }

        // Preserve the actual data types for sorting
        @Override
        public Class<?> getColumnClass(int column) {

            switch (column) {

                case 0:
                    return Integer.class;

                case 1:
                    return LocalDate.class;

                case 4:
                    return Double.class;

                default:
                    return String.class;
            }
        }

        // Retrieve information for each table cell
        @Override
        public Object getValueAt(int row, int column) {

            Transaction t = records[row];

            switch (column) {

                case 0:
                    return t.getId();

                case 1:
                    return t.getDate();

                case 2:
                    return t.getType();

                case 3:
                    return t.getCategory();

                case 4:
                    return t.getAmount();

                case 5:
                    return t.getDescription();

                default:
                    return null;
            }
        }
    }
}