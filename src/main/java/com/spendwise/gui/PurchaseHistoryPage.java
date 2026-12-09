package com.spendwise.gui;

import com.spendwise.history.PurchaseRecord;
import com.spendwise.history.PurchaseHistoryManager;
import com.spendwise.storage.FileManager;
import java.awt.*;
import java.io.IOException;
import java.util.Locale;
import java.util.regex.Pattern;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/**
 * @author eeling
 */
public class PurchaseHistoryPage extends JPanel {

    private final PurchaseHistoryManager history;
    private final boolean persistChanges;
    private JTable table;
    private JTextField searchField;
    private JLabel recordCount;
    private DefaultTableModel model;
    private TableRowSorter<DefaultTableModel> sorter;

    // Constructor for the actual application
    public PurchaseHistoryPage(PurchaseHistoryManager history) {
        this(history, true);
    }

    // Constructor for application and testing
    public PurchaseHistoryPage(PurchaseHistoryManager history, boolean persistChanges) {
        super(new BorderLayout());

        this.history = history;
        this.persistChanges = persistChanges;

        refresh();
    }

    // Rebuild page using current data and theme
    public void refresh() {
        
        String searchText = searchField == null
                ? "" : searchField.getText();

        removeAll();

        JPanel content = UIComponents.pageBackground(
                new BorderLayout(0, 12));

        content.setBorder(
                new EmptyBorder(16, 20, 20, 20));

        JPanel header = vertical();

        header.add(UIComponents.caption(
                "SPENDWISE  /  PURCHASE HISTORY"));

        header.add(UIComponents.label(
                "Every decision matters.",
                ThemeManager.TITLE,
                ThemeManager.TEXT));

        header.add(UIComponents.caption(
                "Revisit your previous purchase analyses."));

        gap(header, 14);

        header.add(summaryCard());

        content.add(header, BorderLayout.NORTH);

        content.add(historyCard(searchText),
                BorderLayout.CENTER);

        add(content, BorderLayout.CENTER);

        revalidate();
        repaint();
    }

    // Ocean gradient summary card
    private JPanel summaryCard() {

        JPanel card = UIComponents.oceanCard(
                new BorderLayout(16, 8));

        JPanel body = vertical();

        body.add(white(
                "YOUR PURCHASE JOURNEY",
                ThemeManager.SMALL));

        gap(body, 6);

        body.add(white(
                String.valueOf(history.getCount()),
                ThemeManager.HERO_NUMBER));

        body.add(white(
                "Saved purchase analyses",
                ThemeManager.BODY));

        gap(body, 8);

        body.add(white(
                "Review your decisions before spending.",
                ThemeManager.SMALL));

        card.add(body, BorderLayout.CENTER);

        card.add(
                MascotManager.getMascot("tracking", 100),
                BorderLayout.EAST);

        return card;
    }

    // Main purchase history card
    private JPanel historyCard(String searchText) {

        JPanel card = UIComponents.card(
                new BorderLayout(0, 12));

        JPanel header = vertical();

        header.add(UIComponents.heading(
                "Purchase analysis history"));

        gap(header, 8);

        JPanel searchRow = UIComponents.panel(
                new BorderLayout(8, 0));

        searchField = UIComponents.input(searchText, 20);

        searchField.setToolTipText(
                "Search by item name");

        JButton refreshButton =
                UIComponents.button("Refresh");

        refreshButton.addActionListener(e -> {
            searchField.setText("");
            refresh();
        });

        searchRow.add(
                UIComponents.caption("Search item"),
                BorderLayout.WEST);

        searchRow.add(searchField,
                BorderLayout.CENTER);

        searchRow.add(refreshButton,
                BorderLayout.EAST);

        header.add(searchRow);

        card.add(header, BorderLayout.NORTH);

        // Create purchase history table
        createTable();

        JScrollPane scroll = new JScrollPane(table);
        scroll.setColumnHeaderView(table.getTableHeader());

        WonderlandDecor.styleScroll(scroll);

        scroll.setBorder(
                BorderFactory.createLineBorder(
                        ThemeManager.BORDER));

        scroll.getViewport().setBackground(
                ThemeManager.CARD);

        card.add(scroll, BorderLayout.CENTER);

        // Bottom section
        JPanel footer = vertical();

        recordCount = UIComponents.caption("");

        footer.add(recordCount);

        gap(footer, 10);

        JPanel actions = UIComponents.panel(
                new FlowLayout(FlowLayout.RIGHT, 8, 0));

        JButton viewButton =
                UIComponents.button("View details");

        JButton deleteButton =
                UIComponents.button(
                        "Delete record",
                        ThemeManager.DANGER,
                        Color.WHITE);

        viewButton.addActionListener(e -> viewDetails());

        deleteButton.addActionListener(e -> deleteRecord());

        actions.add(deleteButton);
        actions.add(viewButton);

        footer.add(actions);

        card.add(footer, BorderLayout.SOUTH);

        // Automatically filter while typing
        searchField.getDocument().addDocumentListener(
                new DocumentListener() {

            @Override
            public void insertUpdate(DocumentEvent e) {
                filterHistory();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                filterHistory();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                filterHistory();
            }
        });

        filterHistory();

        return card;
    }

    // Create a read-only table
    private void createTable() {

        String[] columns = {
            "Date",
            "Item name",
            "Price (RM)",
            "Recommendation"
        };

        PurchaseRecord[] records = history.getRecords();

        Object[][] rows = new Object[records.length][4];

        for (int i = 0; i < records.length; i++) {

            PurchaseRecord record = records[i];

            rows[i][0] = record.getDate();
            rows[i][1] = record.getItemName();
            rows[i][2] = record.getPrice();
            rows[i][3] = record.recommendation();
        }

        model = new DefaultTableModel(rows, columns) {

            @Override
            public boolean isCellEditable(
                    int row, int column) {

                return false;
            }

            @Override
            public Class<?> getColumnClass(int column) {

                return column == 2
                        ? Double.class : String.class;
            }
        };

        table = new JTable(model);

        table.setFont(ThemeManager.BODY);
        table.setRowHeight(36);

        table.setBackground(ThemeManager.CARD);
        table.setForeground(ThemeManager.TEXT);
        table.setGridColor(ThemeManager.BORDER);

        table.setSelectionBackground(
                ThemeManager.companionBackground());

        table.setSelectionForeground(
                ThemeManager.TEXT);

        table.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION);

        table.setShowVerticalLines(false);
        table.setFillsViewportHeight(true);

        // Style table header
        table.getTableHeader().setFont(
                ThemeManager.BODY);

        table.getTableHeader().setBackground(
                ThemeManager.CARD);

        table.getTableHeader().setForeground(
                ThemeManager.TEXT);

        table.getTableHeader().setReorderingAllowed(false);

        // Format prices to two decimal places
        table.getColumnModel().getColumn(2)
                .setCellRenderer(
                        new javax.swing.table.DefaultTableCellRenderer() {

            @Override
            protected void setValue(Object value) {

                if (value instanceof Number) {

                    setText(String.format(
                            Locale.ROOT,
                            "%,.2f",
                            ((Number) value).doubleValue()));

                } else {

                    super.setValue(value);
                }

                setHorizontalAlignment(
                        SwingConstants.LEFT);
            }
        });

        // Enable searching and sorting
        sorter = new TableRowSorter<>(model);

        table.setRowSorter(sorter);
    }

    // Search purchase records by item name
    private void filterHistory() {

        String query = searchField.getText().trim();

        if (query.isEmpty()) {

            sorter.setRowFilter(null);

        } else {

            sorter.setRowFilter(
                    RowFilter.regexFilter(
                            "(?iu)" + Pattern.quote(query), 1));
        }

        recordCount.setText(
                "Showing " + table.getRowCount()
                + " of " + history.getCount()
                + " purchase analyses");
    }

    // Retrieve the original record index
    private int selectedIndex() {

        int row = table.getSelectedRow();

        if (row == -1) {

            JOptionPane.showMessageDialog(
                    this,
                    "Please select a purchase record first.",
                    "No Selection",
                    JOptionPane.WARNING_MESSAGE);

            return -1;
        }

        return table.convertRowIndexToModel(row);
    }

    // Display complete purchase analysis
    private void viewDetails() {

        int index = selectedIndex();

        if (index == -1) {
            return;
        }

        PurchaseRecord record = history.getRecord(index);

        JPanel details = vertical();

        details.add(UIComponents.label(
                record.getItemName(),
                ThemeManager.TITLE,
                ThemeManager.TEXT));

        details.add(UIComponents.caption(
                "Analysis date: " + record.getDate()));
        
        details.add(UIComponents.caption(
                "Category: " + record.getCategory()));

        gap(details, 8);

        details.add(UIComponents.label(
                money(record.getPrice()),
                ThemeManager.NUMBER,
                ThemeManager.TEXT));

        gap(details, 12);

        details.add(detailCard(
                "Cash payment",
                record.cashResult()));

        gap(details, 10);

        details.add(detailCard(
                "Savings plan",
                record.savingResult()));

        gap(details, 10);

        details.add(detailCard(
                "Instalment plan",
                record.installmentResult()));

        gap(details, 10);

        details.add(detailCard(
                "Recommendation",
                record.recommendation()));
        
        gap(details, 10);

        String advice = record.getAiAdvice();

        if (advice.isBlank()) {
            advice = "No AI or offline advice was saved for this record.";
        }

        details.add(detailCard(
                "Financial Advisor", 
                advice));

        gap(details, 8);

        String advisor = record.getAdvisorUsed();

        if (advisor.isBlank()) {
            advisor = "Not recorded";
        }

        details.add(UIComponents.caption(
                "Advisor used: " + advisor));

        JPanel background = UIComponents.pageBackground(
                new BorderLayout());

        background.setBorder(
                new EmptyBorder(12, 12, 12, 12));

        background.add(details, BorderLayout.NORTH);

        JScrollPane scroll = new JScrollPane(background);

        WonderlandDecor.styleScroll(scroll);

        scroll.setPreferredSize(new Dimension(540, 520));

        scroll.setBorder(null);

        scroll.getVerticalScrollBar()
                .setUnitIncrement(18);

        JOptionPane.showMessageDialog(
                this,
                scroll,
                "Purchase Analysis Details",
                JOptionPane.PLAIN_MESSAGE);
    }

    // Individual glass card for purchase details
    private JPanel detailCard(String title, String value) {

        JPanel card = UIComponents.card(
                new BorderLayout(0, 8));

        card.add(
                UIComponents.heading(title),
                BorderLayout.NORTH);

        JTextArea text = new JTextArea(value, 3, 32);

        text.setFont(ThemeManager.BODY);
        text.setForeground(ThemeManager.TEXT);

        text.setEditable(false);
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        text.setOpaque(false);

        text.setCaretPosition(0);

        JScrollPane scroll = new JScrollPane(text);

        WonderlandDecor.styleScroll(scroll);

        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);

        card.add(scroll, BorderLayout.CENTER);

        return card;
    }

    // Delete the selected purchase record
    private void deleteRecord() {

        int index = selectedIndex();

        if (index == -1) {
            return;
        }

        PurchaseRecord record = history.getRecord(index);

        int answer = JOptionPane.showConfirmDialog(
                this,
                "Delete the purchase analysis for "
                + record.getItemName() + "?\n"
                + "This will not delete any transactions.",
                "Confirm Deletion",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);

        if (answer != JOptionPane.YES_OPTION) {
            return;
        }

        try {

            if (persistChanges) {

                // Prepare the updated history before saving
                PurchaseHistoryManager updated =
                        new PurchaseHistoryManager();

                PurchaseRecord[] records =
                        history.getRecords();

                for (int i = 0; i < records.length; i++) {

                    if (i != index) {

                        updated.addRecord(records[i]);
                    }
                }

                // Save first
                FileManager.savePurchaseHistory(updated);
            }

            // Only remove the original record
            // after saving succeeds
            history.deteleRecord(index);

            refresh();

            JOptionPane.showMessageDialog(
                    this,
                    "Purchase record deleted successfully.",
                    "Record Deleted",
                    JOptionPane.INFORMATION_MESSAGE);

        } catch (IOException ex) {

            JOptionPane.showMessageDialog(
                    this,
                    "Unable to save purchase history.\n"
                    + ex.getMessage(),
                    "Storage Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    // Vertical panel helper
    private JPanel vertical() {

        JPanel panel = UIComponents.panel(null);

        panel.setLayout(
                new BoxLayout(panel, BoxLayout.Y_AXIS));

        panel.setAlignmentX(Component.LEFT_ALIGNMENT);

        return panel;
    }

    // Spacing helper
    private void gap(JPanel panel, int height) {

        panel.add(Box.createVerticalStrut(height));
    }

    // White text for ocean gradient cards
    private JLabel white(String text, Font font) {

        return UIComponents.label(
                text, font, ThemeManager.heroText());
    }

    // Currency formatting
    private String money(double amount) {

        return String.format(
                Locale.ROOT, "RM%,.2f", amount);
    }
}