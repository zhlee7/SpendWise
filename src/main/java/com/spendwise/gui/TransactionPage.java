package com.spendwise.gui;

import com.spendwise.exception.InvalidDateException;
import com.spendwise.exception.InvalidTransactionException;
import com.spendwise.transaction.Transaction;
import com.spendwise.transaction.TransactionManager;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.YearMonth;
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

/**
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
    private int hoveredRow = -1;
    private YearMonth dashboardMonth;
    private String[] dashboardCategories = new String[0];

    public TransactionPage(TransactionManager transactions) {
        this(transactions, null);
    }

    public TransactionPage(TransactionManager transactions, Runnable onChanged) {
        super(new BorderLayout());
        this.transactions = transactions;
        this.onChanged = onChanged;
        refresh();
    }

    // Rebuild with current data and palette, preserving filters and sorting.
    public void refresh() {
        String filter = filterBox == null ? "All" : (String) filterBox.getSelectedItem();
        String search = searchField == null ? "" : searchField.getText();
        rebuildPage(filter, search);
    }

    // Open the expenses represented by the selected Dashboard chart category.
    public void showDashboardExpenses(YearMonth month, String[] categories) {
        if (month == null || categories == null || categories.length == 0) {
            throw new IllegalArgumentException("A month and at least one category are required.");
        }
        dashboardMonth = month;
        dashboardCategories = categories.clone();
        rebuildPage("EXPENSE", "");
    }

    // Return to the normal transaction history without changing any records.
    private void clearDashboardFilter() {
        dashboardMonth = null;
        dashboardCategories = new String[0];
        rebuildPage("All", "");
    }

    private void rebuildPage(String filter, String search) {
        java.util.List<? extends RowSorter.SortKey> sortKeys = sorter == null ? null : sorter.getSortKeys();
        hoveredRow = -1;
        removeAll();

        JPanel background = UIComponents.pageBackground(new BorderLayout(0, 14));
        background.setBorder(new EmptyBorder(16, 20, 20, 20));
        JPanel header = vertical();
        header.add(UIComponents.caption("SPENDWISE  /  TRANSACTIONS"));
        header.add(WonderlandDecor.illustratedHeading(new StoryTitle("Track every ringgit.", ThemeManager.TITLE.getSize2D()), "Transactions", 46));
        header.add(UIComponents.caption("Manage your income and expenses in one place."));
        header.add(Box.createVerticalStrut(14));
        header.add(summary());
        background.add(header, BorderLayout.NORTH);
        background.add(transactionCard(dashboardMonth == null ? filter : "EXPENSE", search), BorderLayout.CENTER);
        if (sortKeys != null) {
            sorter.setSortKeys(sortKeys);
        }
        add(background, BorderLayout.CENTER);
        revalidate();
        repaint();
    }

    private JPanel summary() {
        JPanel row = UIComponents.panel(new GridLayout(1, 3, 12, 0));
        JPanel balance = UIComponents.oceanCard(new BorderLayout(0, 4));
        balance.setBorder(new EmptyBorder(14,15,14,15));
        balance.add(summaryHeading("RECORDED BALANCE","Budgets",ThemeManager.heroText()), BorderLayout.NORTH);
        balance.add(UIComponents.fitNumber(money(transactions.getBalance()), ThemeManager.NUMBER, ThemeManager.heroText()), BorderLayout.CENTER);
        row.add(balance);
        row.add(metric("TOTAL INCOME", transactions.getTotalIncome(), ThemeManager.SUCCESS));
        row.add(metric("TOTAL EXPENSES", transactions.getTotalExpenses(), ThemeManager.DANGER_TEXT));
        return row;
    }

    private JPanel metric(String title, double amount, Color color) {
        JPanel card = UIComponents.card(new BorderLayout(0, 4),
                ThemeManager.isDarkMode() ? Color.decode(title.equals("TOTAL INCOME") ? "#E0E9FA" : "#F4E5F3") : ThemeManager.CARD);
        card.setBorder(new EmptyBorder(14,15,14,15));
        card.add(summaryHeading(title,title.equals("TOTAL INCOME")?"Savings":"Transactions",ThemeManager.MUTED), BorderLayout.NORTH);
        card.add(UIComponents.fitNumber(money(amount), ThemeManager.NUMBER, color), BorderLayout.CENTER);
        return card;
    }

    private JPanel summaryHeading(String title,String art,Color color) {
        JPanel p=UIComponents.panel(new BorderLayout(5,0));
        p.add(UIComponents.label(title,ThemeManager.SMALL,color),BorderLayout.CENTER);
        p.add(WonderlandDecor.icon(art,34),BorderLayout.EAST);
        return p;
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
        filterBox.setEnabled(dashboardMonth == null);
        filterBox.setPreferredSize(new Dimension(120, 38));
        controls.add(UIComponents.caption("Search"), BorderLayout.WEST);
        controls.add(searchField, BorderLayout.CENTER);
        controls.add(filterBox, BorderLayout.EAST);
        header.add(controls);
        if (dashboardMonth != null) {
            header.add(Box.createVerticalStrut(8));
            header.add(dashboardFilterBar());
        }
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
                    if (getHeight() >= 160) {
                        Icon art=UIComponents.resourceIcon("/images/mascot/tracking.png",88);
                        if(art!=null) art.paintIcon(this,g2,(getWidth()-art.getIconWidth())/2,Math.max(4,y-100));
                        y += 12;
                    }
                    g2.drawString(message, x, y);
                    g2.dispose();
                }
            }
        };
        sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);
        table.setFillsViewportHeight(true);
        styleTable();
        JScrollPane scroll = new JScrollPane(table);
        scroll.setColumnHeaderView(table.getTableHeader());
        WonderlandDecor.styleScroll(scroll);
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

    // Make the active Dashboard filter visible and easy to remove.
    private JPanel dashboardFilterBar() {
        JPanel bar = UIComponents.panel(new BorderLayout(8, 0));
        String details = "Expenses | " + dashboardMonth + " | " + String.join(", ", dashboardCategories);
        JLabel label = UIComponents.caption("Dashboard filter: " + details);
        label.setToolTipText(details);
        JButton clear = UIComponents.button("Clear filters", ThemeManager.companionBackground(), ThemeManager.TEXT);
        clear.addActionListener(e -> clearDashboardFilter());
        bar.add(label, BorderLayout.CENTER);
        bar.add(clear, BorderLayout.EAST);
        return bar;
    }

    // Compact table styling with subtle horizontal row dividers.
    private void styleTable() {
        table.setFont(ThemeManager.BODY);
        table.setForeground(ThemeManager.TEXT);
        table.setBackground(ThemeManager.CARD);
        table.setGridColor(ThemeManager.isDarkMode() ? Color.decode("#E1DCEC") : Color.decode("#E6DDCC"));
        table.setSelectionBackground(ThemeManager.isDarkMode() ? Color.decode("#E0E9FA") : Color.decode("#DCE8EF"));
        table.setSelectionForeground(ThemeManager.TEXT);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setRowHeight(32);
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
            setBackground(ThemeManager.isDarkMode() ? Color.decode("#D1D9F0") : Color.decode("#E8DDC5"));
            setForeground(ThemeManager.MUTED);
            setFont(ThemeManager.SMALL.deriveFont(Font.BOLD));
            setBorder(new EmptyBorder(0, 10, 0, 10));
            setHorizontalAlignment(column == 0 || column == 2 ? SwingConstants.CENTER : column == 4 ? SwingConstants.RIGHT : SwingConstants.LEFT);
            setIcon(null);
            setHorizontalTextPosition(SwingConstants.LEFT);
            setIconTextGap(6);
            if (!sorter.getSortKeys().isEmpty()) {
                RowSorter.SortKey key = sorter.getSortKeys().get(0);
                if (key.getColumn() == source.convertColumnIndexToModel(column)) {
                    if (key.getSortOrder() != SortOrder.UNSORTED) {
                        setIcon(new SortTriangle(key.getSortOrder() == SortOrder.ASCENDING));
                    }
                }
            }
            return this;
        }
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D line = (Graphics2D) g.create();
            line.setColor(ThemeManager.BORDER);
            line.setComposite(AlphaComposite.SrcOver.derive(0.55f));
            line.drawLine(0, getHeight() - 1, getWidth(), getHeight() - 1);
            line.dispose();
        }
    }

    // Small filled triangle placed beside the sorted column heading.
    private static class SortTriangle implements Icon {
        private final boolean ascending;

        SortTriangle(boolean ascending) {
            this.ascending = ascending;
        }

        @Override public int getIconWidth() { return 9; }
        @Override public int getIconHeight() { return 7; }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(ThemeManager.MUTED);
            int[] xs = {x, x + 4, x + 8};
            int[] ys = ascending ? new int[]{y + 5, y + 1, y + 5} : new int[]{y + 1, y + 5, y + 1};
            g2.fillPolygon(xs, ys, 3);
            g2.dispose();
        }
    }

    // Display-only formatting. The underlying ID, type and amount remain unchanged.
    private class TransactionRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable source, Object value, boolean selected, boolean focus, int row, int column) {
            super.getTableCellRendererComponent(source, value, selected, focus, row, column);
            int modelRow = source.convertRowIndexToModel(row);
            int modelColumn = source.convertColumnIndexToModel(column);
            boolean income = "INCOME".equals(source.getModel().getValueAt(modelRow, 2));
            Color rowColor = row % 2 == 0 ? ThemeManager.CARD : Color.decode(ThemeManager.isDarkMode() ? "#F0EBF8" : "#F3EDDF");
            if (selected) {
                rowColor = source.getSelectionBackground();
            } else if (row == hoveredRow) {
                rowColor = ThemeManager.isDarkMode() ? Color.decode("#D1D9F0") : Color.decode("#E4EDF2");
            }
            setBackground(rowColor);
            setForeground(ThemeManager.TEXT);
            setFont(ThemeManager.BODY);
            setHorizontalAlignment(SwingConstants.LEFT);
            setBorder(new EmptyBorder(0, 10, 0, 10));
            setToolTipText(value == null ? null : value.toString());
            setOpaque(true);

            switch (modelColumn) {
                case 0:
                    setText("#" + value);
                    setForeground(ThemeManager.MUTED);
                    setHorizontalAlignment(SwingConstants.CENTER);
                    break;
                case 2:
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
            super.paintComponent(g);
            Graphics2D line = (Graphics2D) g.create();
            line.setColor(ThemeManager.BORDER);
            line.setComposite(AlphaComposite.SrcOver.derive(0.55f));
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
                if (dashboardMonth != null) {
                    LocalDate date = (LocalDate) entry.getValue(1);
                    if (!"EXPENSE".equals(entry.getStringValue(2)) || !dashboardMonth.equals(YearMonth.from(date))) {
                        return false;
                    }
                    boolean matchesCategory = false;
                    for (String category : dashboardCategories) {
                        if (category.equalsIgnoreCase(entry.getStringValue(3))) {
                            matchesCategory = true;
                            break;
                        }
                    }
                    if (!matchesCategory) {
                        return false;
                    }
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
        JComboBox<String> type = combo(new String[]{"INCOME", "EXPENSE"}, "Select type");
        JComboBox<String> category = combo(new String[0], "Select category");
        JTextField date = UIComponents.input(editing ? selected.getDate().toString() : LocalDate.now().toString(), 18);
        JTextField amount = UIComponents.input(editing ? Double.toString(selected.getAmount()) : "", 18);
        JTextField description = UIComponents.input(editing ? selected.getDescription() : "", 18);
        type.addActionListener(e -> updateCategories(type, category));
        type.setSelectedItem(editing ? selected.getType() : null);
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
                if (selectedType == null) {
                    throw new InvalidTransactionException("Please select a transaction type.");
                }
                if (selectedCategory == null) {
                    throw new InvalidTransactionException("Please select a transaction category.");
                }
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
            } catch (InvalidDateException ex) {
                // Caught before InvalidTransactionException because it is a subclass of it
                showError(ex.getMessage());
                date.requestFocusInWindow();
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
        category.removeAllItems();
        String selectedType = (String) type.getSelectedItem();
        if (selectedType == null) {
            return;
        }
        String[] categories = "INCOME".equals(selectedType) ? transactions.getIncomeCategories() : transactions.getExpenseCategories();
        for (String item : categories) {
            category.addItem(item);
        }
        // Do not automatically select the first category.
        category.setSelectedIndex(-1);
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
        return combo(values, null);
    }

    private JComboBox<String> combo(String[] values, String placeholder) {
        JComboBox<String> box = new JComboBox<>(values);
        // Use exactly the same background as UIComponents.input().
        Color inputBackground = ThemeManager.CARD;
        box.setFont(ThemeManager.BODY);
        box.setUI(new BasicComboBoxUI() {
            @Override
            protected JButton createArrowButton() {
                BasicArrowButton arrow = new BasicArrowButton(SwingConstants.SOUTH, inputBackground, inputBackground, ThemeManager.MUTED, inputBackground);
                arrow.setBorder(new EmptyBorder(0, 4, 0, 4));
                return arrow;
            }

            @Override
            public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean hasFocus) {
                g.setColor(inputBackground);
                g.fillRect(bounds.x, bounds.y, bounds.width, bounds.height);
            }

            @Override
            public void paintCurrentValue(Graphics g, Rectangle bounds, boolean hasFocus) {
                // Prevent Swing from replacing the input colour with its focus colour.
                Component cell = comboBox.getRenderer().getListCellRendererComponent(listBox, comboBox.getSelectedItem(), -1, false, false);
                cell.setFont(comboBox.getFont());
                currentValuePane.paintComponent(g, cell, comboBox, bounds.x, bounds.y, bounds.width, bounds.height, true);
            }
        });
        box.setBackground(inputBackground);
        box.setForeground(ThemeManager.TEXT);
        box.setOpaque(true);
        box.setBorder(BorderFactory.createLineBorder(ThemeManager.BORDER, 1, true));
        box.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected, boolean focus) {
                super.getListCellRendererComponent(list, value, index, selected, focus);
                boolean empty = value == null && placeholder != null;
                boolean highlighted = index >= 0 && selected;
                setText(empty ? placeholder : value == null ? "" : value.toString());
                setBackground(highlighted ? ThemeManager.PRIMARY : inputBackground);
                setForeground(highlighted ? Color.WHITE : empty ? ThemeManager.MUTED : ThemeManager.TEXT);
                setBorder(new EmptyBorder(1, 2, 1, 2));
                return this;
            }
        });
        if (placeholder != null) {
            box.setSelectedIndex(-1);
            // Keep enough space to display the placeholder even with an empty model.
            box.setPrototypeDisplayValue(placeholder);
        }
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
        private final String[] columns = {"ID", "Date", "Type", "Category", "Amount", "Description"};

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
