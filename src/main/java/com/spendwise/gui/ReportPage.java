package com.spendwise.gui;

import com.spendwise.report.ReportGenerator;
import com.spendwise.transaction.TransactionManager;
import java.awt.*;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/**
 * @author eeling
 */
public class ReportPage extends JPanel {

    private final TransactionManager transactions;
    private YearMonth month;

    // Constructor
    public ReportPage(TransactionManager transactions) {

        super(new BorderLayout());
        this.transactions = transactions;
        this.month = YearMonth.now();

        refresh();
    }

    // Rebuild the page using current data and theme
    public void refresh() {

        removeAll();
        JPanel content = vertical();
        content.setBorder(new EmptyBorder(16, 20, 20, 20));

        // Page heading
        content.add(UIComponents.caption(
                "SPENDWISE  /  REPORTS"));

        content.add(WonderlandDecor.illustratedHeading(new StoryTitle("Your finances, in perspective.", ThemeManager.TITLE.getSize2D()), "Reports", 44));

        content.add(UIComponents.caption(
                "Understand your monthly income and spending."));

        gap(content, 14);

        // Main sections
        content.add(periodCard());
        gap(content, 12);
        content.add(summaryCard());
        gap(content, 12);
        content.add(spendingCard());
        gap(content, 12);
        content.add(exportCard());

        // Scrollable content
        JPanel top = UIComponents.panel(
                new BorderLayout());

        top.add(content, BorderLayout.NORTH);

        JScrollPane scroll = new JScrollPane(top);

        WonderlandDecor.styleScroll(scroll);

        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar()
                .setUnitIncrement(18);

        // Shared gradient background
        JPanel background = UIComponents.pageBackground(
                new BorderLayout());
        background.add(scroll, BorderLayout.CENTER);
        add(background, BorderLayout.CENTER);
        
        revalidate();
        repaint();
    }

    // Reporting period selection
    private JPanel periodCard() {

        JPanel card = UIComponents.card(
                new BorderLayout(12, 8));
        
        JPanel period = vertical();
        
        period.add(UIComponents.caption(
                "REPORTING PERIOD"));
        
        period.add(UIComponents.heading(
                month.format(DateTimeFormatter.ofPattern(
                        "MMMM yyyy", Locale.ENGLISH))));
        
        card.add(period, BorderLayout.WEST);
        
        JPanel actions = UIComponents.panel(
                new FlowLayout(FlowLayout.RIGHT, 6, 0));
        
        JButton previous = UIComponents.button(
                "Previous");
        
        JButton current = UIComponents.button(
                "This month");
        
        JButton next = UIComponents.button(
                "Next");
        
        previous.addActionListener(e -> {
            month = month.minusMonths(1);
            refresh();
        });

        current.addActionListener(e -> {
            month = YearMonth.now();
            refresh();
        });

        next.setEnabled(month.isBefore(YearMonth.now()));

        next.addActionListener(e -> {
            if (month.isBefore(YearMonth.now())) {
                month = month.plusMonths(1);
                refresh();
            }
        });

        actions.add(previous);
        actions.add(current);
        actions.add(next);
        card.add(actions, BorderLayout.EAST);

        return card;
    }

    // Financial summary
    private JPanel summaryCard() {

        double income = transactions.getMonthlyIncome(month);
        double expenses = transactions.getMonthlyExpenses(month);
        double netCashFlow = income - expenses;

        JPanel card = UIComponents.oceanCard(
                new BorderLayout(16, 12));

        JPanel body = vertical();

        body.add(white(
                "MONTHLY NET CASH FLOW",
                ThemeManager.SMALL));

        gap(body, 5);

        body.add(white(
                money(netCashFlow),
                ThemeManager.HERO_NUMBER));

        gap(body, 5);

        String status;
        String expression;

        if (income == 0 && expenses == 0) {
            status = "No financial activity recorded";
            expression = "insufficient-data";

        } else if (netCashFlow > 0) {
            status = "Monthly Surplus";
            expression = "success";

        } else if (netCashFlow < 0) {
            status = "Monthly Shortfall";
            expression = "low-balance";

        } else {
            status = "Balanced";
            expression = "on-track";
        }

        body.add(white(status, ThemeManager.BODY));

        gap(body, 16);

        JPanel figures = UIComponents.panel(
                new GridLayout(1, 2, 12, 0));

        figures.add(heroMetric(
                "TOTAL INCOME", money(income)));

        figures.add(heroMetric(
                "TOTAL EXPENSES", money(expenses)));

        body.add(figures);

        card.add(body, BorderLayout.CENTER);

        card.add(
                WonderlandDecor.icon("books", 145),
                BorderLayout.EAST);

        return card;
    }

    // Spending breakdown
    private JPanel spendingCard() {

        JPanel card = UIComponents.card(
                new BorderLayout(0, 10));

        card.add(
                UIComponents.heading("Where your money went"),
                BorderLayout.NORTH);

        JPanel rows = vertical();

        double totalExpenses = transactions.getMonthlyExpenses(month);
        String[] categories = transactions.getExpenseCategories();
        Color[] colors = ThemeManager.getChartColors();

        if (totalExpenses == 0) {
            rows.add(UIComponents.caption(
                    "No expenses recorded for this month."));
            gap(rows, 12);
        }

        for (int i = 0; i < categories.length; i++) {
            String category = categories[i];
            double spent =
                    transactions.getTotalExpensesByCategory(
                            category, month);

            double percentage = totalExpenses > 0
                    ? spent / totalExpenses * 100
                    : 0;

            JPanel row = UIComponents.panel(
                    new BorderLayout(8, 0));

            row.add(
                    UIComponents.label(
                            category,
                            ThemeManager.BODY,
                            ThemeManager.TEXT),
                    BorderLayout.WEST);

            row.add(
                    UIComponents.caption(
                            money(spent) + "  ·  "
                            + percent(percentage)),
                    BorderLayout.EAST);

            rows.add(row);

            gap(rows, 5);

            rows.add(UIComponents.progress(
                    percentage,
                    colors[i % colors.length]));

            gap(rows, 12);
        }

        card.add(rows, BorderLayout.CENTER);

        card.add(
                UIComponents.caption(
                        "Total monthly expenses: "
                        + money(totalExpenses)),
                BorderLayout.SOUTH);

        return card;
    }

    // Report preview and export section
    private JPanel exportCard() {
        JPanel card = UIComponents.card(
                new BorderLayout(12, 8));
        JPanel description = vertical();

        description.add(
                UIComponents.heading(
                        "Monthly financial report"));

        gap(description, 5);

        description.add(UIComponents.caption(
                "Preview or export your report as a text file."));

        card.add(description, BorderLayout.CENTER);

        JPanel actions = UIComponents.panel(
                new FlowLayout(FlowLayout.RIGHT, 6, 0));

        JButton preview = UIComponents.button(
                "Preview report");

        preview.addActionListener(e -> previewReport());

        JButton export = UIComponents.button(
                "Export report");

        export.addActionListener(e -> exportReport());

        actions.add(preview);
        actions.add(export);
        card.add(actions, BorderLayout.SOUTH);

        return card;
    }

    // Display the generated report
    private void previewReport() {

        String[] report =
                ReportGenerator.generateMonthlyReport(
                        transactions, month);

        JTextArea area = new JTextArea(
                String.join("\n", report));

        area.setFont(ThemeManager.BODY);
        area.setBackground(ThemeManager.CARD);
        area.setForeground(ThemeManager.TEXT);
        area.setCaretColor(ThemeManager.TEXT);

        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setCaretPosition(0);

        area.setBorder(
                new EmptyBorder(12, 12, 12, 12));

        JScrollPane preview = new JScrollPane(area);

        WonderlandDecor.styleScroll(preview);

        preview.setPreferredSize(
                new Dimension(450, 350));

        JOptionPane.showMessageDialog(
                this,
                preview,
                "Monthly Report - " + month,
                JOptionPane.PLAIN_MESSAGE);
    }

    // Export report using existing backend
    private void exportReport() {

        Path destination = Path.of(
                "data", "reports",
                "report-" + month + ".txt");

        // Ask before replacing an existing report
        if (Files.exists(destination)) {

            int answer = JOptionPane.showConfirmDialog(
                    this,
                    "A report already exists for " + month
                    + ".\nDo you want to replace it?",
                    "Replace report",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.WARNING_MESSAGE);

            if (answer != JOptionPane.YES_OPTION) {
                return;
            }
        }

        try {

            String filename =
                    ReportGenerator.exportMonthlyReport(
                            transactions, month);

            JOptionPane.showMessageDialog(
                    this,
                    "Report exported successfully!\n\n"
                    + Path.of(filename).toAbsolutePath(),
                    "Export Successful",
                    JOptionPane.INFORMATION_MESSAGE);

        } catch (IOException ex) {

            JOptionPane.showMessageDialog(
                    this,
                    "Unable to export the report.\n"
                    + ex.getMessage(),
                    "File Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    // Reusable metric inside the ocean card
    private JPanel heroMetric(String name, String value) {

        JPanel panel = vertical();

        panel.add(white(name, ThemeManager.SMALL));

        panel.add(white(value, ThemeManager.HEADING));

        return panel;
    }

    // Vertical layout helper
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

    // Format financial amounts
    private String money(double amount) {

        return Double.isFinite(amount)
                ? String.format(
                        Locale.ROOT, "RM%,.2f", amount)
                : "N/A";
    }

    // Format percentages
    private String percent(double value) {

        return Double.isFinite(value)
                ? String.format(
                        Locale.ROOT, "%.1f%%", value)
                : "N/A";
    }
}