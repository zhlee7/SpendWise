package com.spendwise.gui;

import com.spendwise.exception.InvalidTransactionException;
import com.spendwise.transaction.Transaction;
import com.spendwise.transaction.TransactionManager;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.plaf.basic.BasicArrowButton;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableRowSorter;

public class TransactionPage extends JPanel {

    private final TransactionManager transactions;
    private final Runnable onChanged;
    private JTable table;
    private JComboBox<String> filterBox;
    private JTextField searchField;
    private JLabel countLabel;
    private TableRowSorter<TransactionTableModel> sorter;
    private int hoveredRow = -1;

    public TransactionPage(TransactionManager transactions) {
        this(transactions, null);
    }

    public TransactionPage(TransactionManager transactions, Runnable onChanged) {
        super(new BorderLayout());
        this.transactions = transactions;
        this.onChanged = onChanged;
        refresh();
    }

    // Rebuild with current data and palette, preserving search and type filter.
    public void refresh() {
        String filter = filterBox == null ? "All" : (String) filterBox.getSelectedItem();
        String search = searchField == null ? "" : searchField.getText();
        hoveredRow = -1;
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

    private JPanel metric(String title, double amount, Color color) {
        JPanel card = UIComponents.card(new BorderLayout(0, 6));
        card.add(UIComponents.caption(title), BorderLayout.NORTH);
        card.add(UIComponents.label(money(amount), ThemeManager.NUMBER, color), BorderLayout.CENTER);
        return card;
    }

    private JPanel transactionCard(String filter, String search) {
        JPanel card = UIComponents.card(new BorderLayout(0, 12));
        JPanel header = vertical();
        JPanel titleRow = UIComponents.panel(new BorderLayout(12, 0));
        JPanel titles = vertical();
        titles.add(UIComponents.heading("Transaction history"));
        titles.add(UIComponents.caption("Manage and monitor your financial activity."));
        titleRow.add(titles, BorderLayout.CENTER);
        JButton addButton = UIComponents.button("+ Add transaction");
        addButton.addActionListener(e -> transactionDialog(null));
        titleRow.add(addButton, BorderLayout.EAST);
        header.add(titleRow);
        header.add(Box.createVerticalStrut(12));

        JPanel controls = UIComponents.panel(new BorderLayout(8, 0));
        searchField = UIComponents.input(search, 16);
        searchField.setToolTipText("Search by ID, date, type, category, amount or description");
        searchField.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(ThemeManager.BORDER, 1, true), new EmptyBorder(9, 12, 9, 12)));
        filterBox = combo(new String[]{"All", "INCOME", "EXPENSE"});
        filterBox.setSelectedItem(filter);
        filterBox.setPreferredSize(new Dimension(120, 38));
        controls.add(UIComponents.caption("Search"), BorderLayout.WEST);
        controls.add(searchField, BorderLayout.CENTER);
        controls.add(filterBox, BorderLayout.EAST);
        header.add(controls);
        card.add(header, BorderLayout.NORTH);

        TransactionTableModel model = new TransactionTableModel(transactions.getTransactions());
        table = new JTable(model) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (getRowCount() == 0) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                    g2.setFont(ThemeManager.BODY);
                    g2.setColor(ThemeManager.MUTED);
                    String message = "No matching transactions";
                    int x = Math.max(8, (getWidth() - g2.getFontMetrics().stringWidth(message)) / 2);
                    int y = Math.max(18, getHeight() / 2);
                    g2.drawString(message, x, y);
                    g2.dispose();
                }
            }
        };
        sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);
        styleTable();
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(ThemeManager.BORDER, 1, true));
        scroll.getViewport().setBackground(ThemeManager.CARD);
        scroll.setBackground(ThemeManager.CARD);
        card.add(scroll, BorderLayout.CENTER);

        JPanel footer = UIComponents.panel(new BorderLayout(8, 0));
        countLabel = UIComponents.caption("");
        footer.add(countLabel, BorderLayout.CENTER);
        JPanel actions = UIComponents.panel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton editButton = UIComponents.button("Edit selected");
        JButton deleteButton = UIComponents.button("Delete selected", ThemeManager.DANGER_BG, ThemeManager.DANGER_TEXT);
        editButton.addActionListener(e -> {
            Transaction selected = selectedTransaction();
            if (selected != null) {
                transactionDialog(selected);
            }
        });
        deleteButton.addActionListener(e -> deleteSelected());
        actions.add(editButton);
        actions.add(deleteButton);
        footer.add(actions, BorderLayout.EAST);
        card.add(footer, BorderLayout.SOUTH);

        filterBox.addActionListener(e -> applyFilter());
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { applyFilter(); }
            @Override public void removeUpdate(DocumentEvent e) { applyFilter(); }
            @Override public void changedUpdate(DocumentEvent e) { applyFilter(); }
        });
        applyFilter();
        return card;
    }

    // Modern table styling: wider spacing, no vertical grid, and themed colours.
    private void styleTable() {
        table.setFont(ThemeManager.BODY);
        table.setForeground(ThemeManager.TEXT);
        table.setBackground(ThemeManager.CARD);
        table.setGridColor(ThemeManager.BORDER);
        table.setSelectionBackground(ThemeManager.isDarkMode() ? Color.decode("#254D80") : Color.decode("#C1DDF3"));
        table.setSelectionForeground(ThemeManager.TEXT);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setRowHeight(48);
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setPreferredSize(new Dimension(0, 38));
        table.getTableHeader().setDefaultRenderer(new HeaderRenderer());
        table.getTableHeader().setToolTipText("Click a column heading to sort");
        sorter.addRowSorterListener(e -> table.getTableHeader().repaint());

        int[] widths = {62, 112, 120, 120, 132, 220};
        int[] minimums = {45, 96, 105, 75, 105, 100};
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
            table.getColumnModel().getColumn(i).setMinWidth(minimums[i]);
            table.getColumnModel().getColumn(i).setCellRenderer(new TransactionRenderer());
        }
        table.getColumnModel().getColumn(0).setMaxWidth(76);

        MouseAdapter hover = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int row = table.rowAtPoint(e.getPoint());
                if (hoveredRow != row) {
                    hoveredRow = row;
                    table.repaint();
                }
            }
            @Override
            public void mouseExited(MouseEvent e) {
                hoveredRow = -1;
                table.repaint();
            }
        };
        table.addMouseMotionListener(hover);
        table.addMouseListener(hover);
    }

    private class HeaderRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable source, Object value, boolean selected, boolean focus, int row, int column) {
            super.getTableCellRendererComponent(source, value, false, false, row, column);
            setOpaque(true);
            setBackground(ThemeManager.isDarkMode() ? Color.decode("#10243D") : Color.decode("#D5EAF9"));
            setForeground(ThemeManager.MUTED);
            setFont(ThemeManager.SMALL.deriveFont(Font.BOLD));
            setBorder(new EmptyBorder(0, 10, 0, 10));
            setHorizontalAlignment(column == 0 || column == 2 ? SwingConstants.CENTER : column == 4 ? SwingConstants.RIGHT : SwingConstants.LEFT);
            if (!sorter.getSortKeys().isEmpty()) {
                RowSorter.SortKey key = sorter.getSortKeys().get(0);
                if (key.getColumn() == source.convertColumnIndexToModel(column)) {
                    setText(value + (key.getSortOrder() == SortOrder.ASCENDING ? " \u2191" : key.getSortOrder() == SortOrder.DESCENDING ? " \u2193" : ""));
                }
            }
            return this;
        }
    }

    // Display-only formatting. The underlying ID, type and amount remain unchanged.
    private class TransactionRenderer extends DefaultTableCellRenderer {
        private boolean badge;
        private Color badgeBackground;

        @Override
        public Component getTableCellRendererComponent(JTable source, Object value, boolean selected, boolean focus, int row, int column) {
            super.getTableCellRendererComponent(source, value, selected, focus, row, column);
            int modelRow = source.convertRowIndexToModel(row);
            int modelColumn = source.convertColumnIndexToModel(column);
            boolean income = "INCOME".equals(source.getModel().getValueAt(modelRow, 2));
            Color rowColor = row % 2 == 0 ? ThemeManager.CARD : ThemeManager.isDarkMode() ? Color.decode("#19344F") : Color.decode("#E5F2FC");
            if (selected) {
                rowColor = source.getSelectionBackground();
            } else if (row == hoveredRow) {
                rowColor = ThemeManager.isDarkMode() ? Color.decode("#203E60") : Color.decode("#D9EBFA");
            }
            setBackground(rowColor);
            setForeground(ThemeManager.TEXT);
            setFont(ThemeManager.BODY);
            setHorizontalAlignment(SwingConstants.LEFT);
            setBorder(new EmptyBorder(0, 10, 0, 10));
            setToolTipText(value == null ? null : value.toString());
            badge = false;
            setOpaque(true);

            switch (modelColumn) {
                case 0:
                    setText("#" + value);
                    setForeground(ThemeManager.MUTED);
                    setHorizontalAlignment(SwingConstants.CENTER);
                    break;
                case 2:
                    badge = true;
                    setOpaque(false);
                    badgeBackground = income ? ThemeManager.SUCCESS_BG : ThemeManager.DANGER_BG;
                    setForeground(income ? ThemeManager.SUCCESS : ThemeManager.DANGER_TEXT);
                    setFont(ThemeManager.SMALL.deriveFont(Font.BOLD));
                    setHorizontalAlignment(SwingConstants.CENTER);
                    setText(income ? "Income" : "Expense");
                    break;
                case 4:
                    setText((income ? "+" : "\u2212") + money(((Number) value).doubleValue()));
                    setForeground(income ? ThemeManager.SUCCESS : ThemeManager.DANGER_TEXT);
                    setFont(ThemeManager.BODY.deriveFont(Font.BOLD));
                    setHorizontalAlignment(SwingConstants.RIGHT);
                    setToolTipText(getText());
                    break;
                default:
                    break;
            }
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (badge) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getBackground());
                g2.fillRect(0, 0, getWidth(), getHeight());
                int width = Math.max(0, Math.min(getWidth() - 8, getFontMetrics(getFont()).stringWidth(getText()) + 26));
                int height = 26;
                g2.setColor(badgeBackground);
                g2.fillRoundRect((getWidth() - width) / 2, (getHeight() - height) / 2, width, height, height, height);
                g2.dispose();
            }
            super.paintComponent(g);
            Graphics2D line = (Graphics2D) g.create();
            line.setColor(ThemeManager.BORDER);
            line.setComposite(AlphaComposite.SrcOver.derive(0.35f));
            line.drawLine(0, getHeight() - 1, getWidth(), getHeight() - 1);
            line.dispose();
        }
    }

    private void applyFilter() {
        String type = (String) filterBox.getSelectedItem();
        String query = searchField.getText().trim().toLowerCase(Locale.ROOT);
        hoveredRow = -1;
        sorter.setRowFilter(new RowFilter<TransactionTableModel, Integer>() {
            @Override
            public boolean include(Entry<? extends TransactionTableModel, ? extends Integer> entry) {
                if (!"All".equals(type) && !type.equals(entry.getStringValue(2))) {
                    return false;
                }
                for (int i = 0; i < entry.getValueCount(); i++) {
                    if (entry.getStringValue(i).toLowerCase(Locale.ROOT).contains(query)) {
                        return true;
                    }
                }
                return false;
            }
        });
        countLabel.setText("Showing " + table.getRowCount() + " of " + transactions.getTransactionCount() + " transactions");
        table.repaint();
    }

    private Transaction selectedTransaction() {
        int row = table.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Please select a transaction first.", "No selection", JOptionPane.WARNING_MESSAGE);
            return null;
        }
        int modelRow = table.convertRowIndexToModel(row);
        int id = (Integer) table.getModel().getValueAt(modelRow, 0);
        return transactions.findTransactionById(id);
    }

    private void transactionDialog(Transaction selected) {
        boolean editing = selected != null;
        String title = editing ? "Edit transaction" : "Add transaction";
        JComboBox<String> type = combo(new String[]{"INCOME", "EXPENSE"});
        JComboBox<String> category = combo(new String[0]);
        JTextField date = UIComponents.input(editing ? selected.getDate().toString() : LocalDate.now().toString(), 18);
        JTextField amount = UIComponents.input(editing ? Double.toString(selected.getAmount()) : "", 18);
        JTextField description = UIComponents.input(editing ? selected.getDescription() : "", 18);
        type.addActionListener(e -> updateCategories(type, category));
        type.setSelectedItem(editing ? selected.getType() : "EXPENSE");
        updateCategories(type, category);
        if (editing) {
            category.setSelectedItem(selected.getCategory());
        }
        JPanel form = UIComponents.card(new GridLayout(0, 2, 10, 10));
        addField(form, "Type", type);
        addField(form, "Date (yyyy-MM-dd)", date);
        addField(form, "Category", category);
        addField(form, "Amount (RM)", amount);
        addField(form, "Description", description);

        while (true) {
            int answer = JOptionPane.showConfirmDialog(this, form, title, JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (answer != JOptionPane.OK_OPTION) {
                return;
            }
            try {
                String selectedType = (String) type.getSelectedItem();
                String selectedCategory = (String) category.getSelectedItem();
                LocalDate transactionDate = LocalDate.parse(date.getText().trim());
                double transactionAmount = Double.parseDouble(amount.getText().trim());
                String transactionDescription = description.getText().trim();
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

    private void updateCategories(JComboBox<String> type, JComboBox<String> category) {
        String[] categories = "INCOME".equals(type.getSelectedItem()) ? transactions.getIncomeCategories() : transactions.getExpenseCategories();
        category.removeAllItems();
        for (String item : categories) {
            category.addItem(item);
        }
    }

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

    private void afterChange() {
        refresh();
        if (onChanged != null) {
            onChanged.run();
        }
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Invalid transaction", JOptionPane.ERROR_MESSAGE);
    }

    private void addField(JPanel panel, String label, JComponent field) {
        panel.add(UIComponents.label(label, ThemeManager.BODY, ThemeManager.TEXT));
        panel.add(field);
    }

    private JComboBox<String> combo(String[] values) {
        JComboBox<String> box = new JComboBox<>(values);
        box.setFont(ThemeManager.BODY);
        box.setBackground(ThemeManager.CARD);
        box.setForeground(ThemeManager.TEXT);
        box.setUI(new BasicComboBoxUI() {
            @Override
            protected JButton createArrowButton() {
                BasicArrowButton arrow = new BasicArrowButton(SwingConstants.SOUTH, ThemeManager.CARD, ThemeManager.CARD, ThemeManager.MUTED, ThemeManager.CARD);
                arrow.setBorder(new EmptyBorder(0, 4, 0, 4));
                return arrow;
            }
        });
        box.setBorder(BorderFactory.createLineBorder(ThemeManager.BORDER, 1, true));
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

    private JPanel vertical() {
        JPanel panel = UIComponents.panel(null);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        return panel;
    }

    private String money(double amount) {
        return String.format(Locale.ROOT, "RM%,.2f", amount);
    }

    private static class TransactionTableModel extends AbstractTableModel {
        private final Transaction[] records;
        private final String[] columns = {"ID", "Date", "Type", "Category", "Amount (RM)", "Description"};

        TransactionTableModel(Transaction[] records) {
            this.records = records;
        }

        @Override public int getRowCount() { return records.length; }
        @Override public int getColumnCount() { return columns.length; }
        @Override public String getColumnName(int column) { return columns[column]; }

        @Override
        public Class<?> getColumnClass(int column) {
            switch (column) {
                case 0: return Integer.class;
                case 1: return LocalDate.class;
                case 4: return Double.class;
                default: return String.class;
            }
        }

        @Override
        public Object getValueAt(int row, int column) {
            Transaction t = records[row];
            switch (column) {
                case 0: return t.getId();
                case 1: return t.getDate();
                case 2: return t.getType();
                case 3: return t.getCategory();
                case 4: return t.getAmount();
                case 5: return t.getDescription();
                default: return null;
            }
        }
    }
}
