package com.spendwise.gui;

import com.spendwise.budget.*;
import com.spendwise.exception.InvalidAmountException;
import com.spendwise.exception.InvalidBudgetException;
import com.spendwise.survival.*;
import com.spendwise.transaction.TransactionManager;
import com.spendwise.transaction.Transaction;
import java.awt.event.*;
import java.util.function.BiConsumer;
import javax.swing.plaf.basic.BasicScrollBarUI;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.YearMonth;
import java.util.Locale;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/**
 * Dashboard reads the shared application data without changing it.
 * @author 24231510-sketch
 */
public class DashboardPage extends JPanel {
    private final TransactionManager transactions;
    private final BudgetManager budgets;
    private final FinancialSettings settings;
    private final SurvivalPredictor predictor;
    private final PurchaseSimulation simulation;
    private final SavingsGoalProgress savings;
    private final FinancialTips tips;
    private JScrollPane scroll;
    private boolean insightsExpanded;
    private double simulationAmount;
    private BiConsumer<YearMonth, String[]> transactionNavigator;

    // Optional integration hook for Member A's Transactions page.
    public void setTransactionNavigator(BiConsumer<YearMonth, String[]> navigator) {
        transactionNavigator = navigator;
    }

    public DashboardPage(TransactionManager transactions, BudgetManager budgets,
            FinancialSettings settings) {
        super(new BorderLayout());
        this.transactions = transactions;
        this.budgets = budgets;
        this.settings = settings;
        predictor = new SurvivalPredictor(transactions);
        simulation = new PurchaseSimulation(predictor, settings);
        savings = new SavingsGoalProgress(predictor, settings);
        tips = new FinancialTips(transactions, budgets, predictor, settings);
        setBackground(ThemeManager.BACKGROUND);
        refresh();
    }

    // Call when entering the page or after changing shared data.
    public void refresh() {
        removeAll();
        JPanel content = vertical();
        content.setBorder(new EmptyBorder(16, 20, 18, 20));
        content.add(UIComponents.caption("SPENDWISE  /  OVERVIEW  \u00B7  "
                + YearMonth.now().format(java.time.format.DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH))));
        content.add(Box.createVerticalStrut(4));
        content.add(UIComponents.label("Your money, in focus.", ThemeManager.TITLE, ThemeManager.TEXT));
        content.add(UIComponents.caption("Don't just track your money. See how far it can take you."));
        content.add(Box.createVerticalStrut(10));
        try {
            content.add(hero());
            if (LocalDate.now().getDayOfMonth() <= 7) {
                content.add(Box.createVerticalStrut(8));
                JPanel notice = UIComponents.card(new BorderLayout(8, 0), ThemeManager.companionBackground());
                notice.setBorder(new EmptyBorder(6, 12, 6, 12));
                notice.add(UIComponents.label("i", ThemeManager.HEADING, ThemeManager.TEXT), BorderLayout.WEST);
                notice.add(text("Early-month estimate: day " + LocalDate.now().getDayOfMonth()
                        + " of this month. Predictions may change as more expenses are recorded.", 1), BorderLayout.CENTER);
                content.add(notice);
            }
            content.add(Box.createVerticalStrut(10));
            JPanel metrics = UIComponents.panel(new GridLayout(1, 3, 12, 0));
            metrics.add(metric("Daily spending limit", "wallet", money(predictor.getRecommendedDailyLimit(settings.getEmergencyReserve()))));
            metrics.add(metric("Average daily spending", "trend", predictor.hasSpendingData() ? money(predictor.getAverageDailySpending()) : "N/A"));
            metrics.add(metric("Month-end forecast", "calendar", money(predictor.getProjectedEndMonthBalance())));
            content.add(metrics);
            content.add(Box.createVerticalStrut(10));
            content.add(tipsCard());
            content.add(Box.createVerticalStrut(10));
            JPanel row = UIComponents.panel(new GridLayout(1, 2, 14, 0));
            row.add(budgetCard());
            row.add(spendingCard());
            content.add(row);
            content.add(Box.createVerticalStrut(10));
            JPanel second = UIComponents.panel(new GridLayout(1, 2, 14, 0));
            second.add(savingsCard());
            second.add(simulationCard());
            content.add(second);
        } catch (InvalidAmountException | InvalidBudgetException ex) {
            content.add(UIComponents.label(ex.getMessage(), ThemeManager.BODY, ThemeManager.DANGER_TEXT));
        }
        for (Component child : content.getComponents()) {
            if (child instanceof JComponent) ((JComponent) child).setAlignmentX(Component.LEFT_ALIGNMENT);
        }
        JPanel top = new ScrollContent();
        top.add(content, BorderLayout.NORTH);
        scroll = new JScrollPane(top);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        JScrollBar bar = scroll.getVerticalScrollBar();
        bar.setPreferredSize(new Dimension(12, 48));
        bar.setUI(new CrystalScrollBar());
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getViewport().setViewPosition(new Point(0, 0));
        JPanel background = UIComponents.pageBackground(new BorderLayout());
        background.add(scroll, BorderLayout.CENTER);
        add(background, BorderLayout.CENTER);
        revalidate();
        repaint();
        SwingUtilities.invokeLater(new Runnable() {
            @Override public void run() { scrollToTop(); }
        });
    }

    public void scrollToTop() {
        if (scroll != null) scroll.getViewport().setViewPosition(new Point(0, 0));
    }

    private JPanel hero() throws InvalidAmountException {
        double reserve = settings.getEmergencyReserve();
        JPanel card = UIComponents.oceanCard(new GridLayout(1, 2, 22, 0));
        card.setBorder(new EmptyBorder(18, 20, 18, 20));
        JPanel balance = vertical();
        balance.add(white("CURRENT BALANCE", ThemeManager.SMALL));
        balance.add(Box.createVerticalStrut(8));
        balance.add(white(money(predictor.getBalance()), ThemeManager.HERO_NUMBER));
        balance.add(Box.createVerticalStrut(8));
        String status = predictor.getFinancialStatus(reserve);
        JPanel health = UIComponents.panel(new BorderLayout(8, 0));
        health.add(left(UIComponents.status(status)), BorderLayout.CENTER);
        
        balance.add(health);
        balance.add(Box.createVerticalStrut(12));
        JPanel flow = UIComponents.panel(new GridLayout(1, 2, 12, 0));
        JPanel income = vertical();
        income.add(white("ALL-TIME INCOME", ThemeManager.SMALL.deriveFont(10f)));
        income.add(white(money(transactions.getTotalIncome()), ThemeManager.HEADING));
        JPanel expenses = vertical();
        expenses.add(white("ALL-TIME EXPENSES", ThemeManager.SMALL.deriveFont(10f)));
        expenses.add(white(money(transactions.getTotalExpenses()), ThemeManager.HEADING));
        flow.add(income);
        flow.add(expenses);
        balance.add(flow);
        balance.add(Box.createVerticalStrut(6));
        balance.add(white("Emergency reserve  " + money(reserve), ThemeManager.SMALL));
        card.add(balance);
        JPanel runway = vertical();
        double days = predictor.getSurvivalDays(reserve);
        runway.add(white("MONEY RUNWAY", ThemeManager.SMALL));
        runway.add(white(daysText(days), ThemeManager.NUMBER));
        runway.add(white("Time until your protected reserve", ThemeManager.SMALL));
        runway.add(new RunwayChart(predictor.getBalance(), reserve,
                predictor.getProjectedEndMonthBalance(), predictor.getDaysRemaining(), days));
        LocalDate date = predictor.getSurvivalDate(reserve);
        runway.add(white("Estimated reserve date: " + (date == null ? "N/A" : date.format(DateTimeFormatter.ofPattern("dd MMM uuuu"))), ThemeManager.SMALL));
        runway.add(white("Orange line: reserve. No future income assumed.", ThemeManager.SMALL.deriveFont(10f)));
        card.add(runway);
        return card;
    }

    private JPanel metric(String name, String icon, String value) {
        JPanel card = UIComponents.card(new BorderLayout(0, 5));
        card.setBorder(new EmptyBorder(12, 15, 12, 15));
        JPanel header = UIComponents.panel(new BorderLayout(7, 0));
        JLabel symbol = new JLabel(new MetricIcon(icon));
        header.add(symbol, BorderLayout.WEST);
        header.add(UIComponents.caption(name), BorderLayout.CENTER);
        card.add(header, BorderLayout.NORTH);
        card.add(UIComponents.label(value, ThemeManager.NUMBER.deriveFont(26f), ThemeManager.TEXT), BorderLayout.CENTER);
        return card;
    }

    private JPanel budgetCard() throws InvalidBudgetException {
        JPanel card = UIComponents.card(new BorderLayout(0, 10));
        JPanel header = UIComponents.panel(new BorderLayout(8, 0));
        header.add(UIComponents.heading("Budget pulse • This month"), BorderLayout.CENTER);
        
        card.add(header, BorderLayout.NORTH);
        JPanel rows = vertical();
        YearMonth month = YearMonth.now();
        String[] categories = transactions.getExpenseCategories();
        budgetRow(rows, BudgetManager.TOTAL, month);
        for (String category : categories) budgetRow(rows, category, month);
        card.add(rows, BorderLayout.CENTER);
        return card;
    }

    private void budgetRow(JPanel rows, String category, YearMonth month) throws InvalidBudgetException {
        String status = budgets.getBudgetStatus(category, month);
        double percentage = budgets.getUsagePercentage(category, month);
        JPanel line = UIComponents.panel(new BorderLayout(8, 0));
        line.add(UIComponents.label(category, ThemeManager.BODY, ThemeManager.TEXT), BorderLayout.WEST);
        JLabel badge = UIComponents.status(status);
        badge.setBorder(new EmptyBorder(2, 9, 2, 9));
        line.add(badge, BorderLayout.EAST);
        rows.add(line);
        rows.add(Box.createVerticalStrut(2));
        JPanel bar = UIComponents.panel(new BorderLayout(8, 0));
        JProgressBar progress = UIComponents.progress(percentage, ThemeManager.budgetBarColor(status));
        if (status.equals("Overspent") && !Double.isFinite(percentage)) progress.setValue(100);
        progress.setPreferredSize(new Dimension(100, 11));
        progress.setMaximumSize(new Dimension(Integer.MAX_VALUE, 11));
        bar.add(progress, BorderLayout.CENTER);
        bar.add(UIComponents.caption(percent(percentage)), BorderLayout.EAST);
        rows.add(bar);
        Budget budget = budgets.getBudget(category, month);
        double spent = budgets.getSpentAmount(category, month);
        rows.add(UIComponents.caption(money(spent) + " spent" + (budget == null ? " / no budget set" : " / " + money(budget.getTotalBudget()))));
        rows.add(Box.createVerticalStrut(4));
    }

    private JPanel spendingCard() {
        JPanel card = UIComponents.card(new BorderLayout(0, 10));
        card.add(UIComponents.heading("Where your money goes this month"), BorderLayout.NORTH);
        YearMonth month = YearMonth.now();
        String[] categories = transactions.getExpenseCategories().clone();
        String[] grouped = null;
        double[] amounts = new double[categories.length];
        double total = 0;
        for (int i = 0; i < categories.length; i++) {
            amounts[i] = transactions.getTotalExpensesByCategory(categories[i], month);
            total += amounts[i];
        }
        // Keep the ring readable if custom categories are added in the future.
        // This groups only the chart display; the original transactions are unchanged.
        if (categories.length > 7) {
            for (int i = 0; i < 6; i++) {
                int largest = i;
                for (int j = i + 1; j < amounts.length; j++) {
                    if (amounts[j] > amounts[largest]) largest = j;
                }
                double amount = amounts[i];
                amounts[i] = amounts[largest];
                amounts[largest] = amount;
                String name = categories[i];
                categories[i] = categories[largest];
                categories[largest] = name;
            }
            // Keep the six largest categories and group the rest (plain array copies)
            grouped = new String[categories.length - 6];
            for (int i = 6; i < categories.length; i++) grouped[i - 6] = categories[i];
            double remaining = 0;
            for (int i = 6; i < amounts.length; i++) remaining += amounts[i];
            String[] topCategories = new String[7];
            double[] topAmounts = new double[7];
            for (int i = 0; i < 6; i++) {
                topCategories[i] = categories[i];
                topAmounts[i] = amounts[i];
            }
            categories = topCategories;
            amounts = topAmounts;
            categories[6] = "Other categories";
            amounts[6] = remaining;
        }
        JPanel chart = UIComponents.panel(new GridBagLayout());
        GridBagConstraints donutConstraints = new GridBagConstraints();
        donutConstraints.gridx = 0;
        donutConstraints.weightx = 0.43;
        donutConstraints.weighty = 1;
        donutConstraints.fill = GridBagConstraints.BOTH;
        donutConstraints.insets = new Insets(0, 0, 10, 12);
        final String[][] filters = new String[categories.length][];
        for (int i = 0; i < categories.length; i++) {
            filters[i] = new String[]{categories[i]};
        }
        if (grouped != null) filters[6] = grouped;
        final String[] displayedCategories = categories;
        Donut donut = new Donut(categories, amounts, total, index ->
                openCategory(month, displayedCategories[index], filters[index]));
        chart.add(donut, donutConstraints);
        JPanel legend = vertical();
        Color[] colors = ThemeManager.getChartColors();
        for (int i = 0; i < categories.length; i++) {
            final int index = i;
            JButton item = new JButton("<html><b>" + escapeHtml(categories[i]) + "</b><br>"
                    + money(amounts[i]) + " &nbsp; · &nbsp; "
                    + (total > 0 ? percent(amounts[i] / total * 100) : "0%") + "</html>");
            item.setIcon(new CategoryDot(colors[i % colors.length]));
            item.setFont(ThemeManager.SMALL);
            item.setForeground(ThemeManager.TEXT);
            item.setHorizontalAlignment(SwingConstants.LEFT);
            item.setContentAreaFilled(false);
            item.setBorder(new EmptyBorder(5, 4, 5, 4));
            item.setAlignmentX(Component.LEFT_ALIGNMENT);
            item.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            item.setToolTipText("View " + categories[i] + " transactions");
            item.addActionListener(e -> openCategory(month, displayedCategories[index], filters[index]));
            item.addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { donut.setHovered(index); }
                @Override public void mouseExited(MouseEvent e) { donut.setHovered(-1); }
            });
            legend.add(item);
        }
        JPanel legendWrap = UIComponents.panel(new GridBagLayout());
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.weightx = 1;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        legendWrap.add(legend, constraints);
        GridBagConstraints legendConstraints = new GridBagConstraints();
        legendConstraints.gridx = 1;
        legendConstraints.weightx = 0.57;
        legendConstraints.weighty = 1;
        legendConstraints.fill = GridBagConstraints.HORIZONTAL;
        chart.add(legendWrap, legendConstraints);
        card.add(chart, BorderLayout.CENTER);
        card.add(UIComponents.caption(total > 0 ? "Select a category to view this month's transactions."
                : "No expenses recorded this month. Add a transaction to see your breakdown."), BorderLayout.SOUTH);
        return card;
    }

    // Use the main Transactions page when connected; otherwise show read-only details.
    private void openCategory(YearMonth month, String name, String[] categories) {
        if (transactionNavigator != null) {
            transactionNavigator.accept(month, categories.clone());
            return;
        }
        String[] columns = {"Date", "Category", "Amount", "Description"};
        Transaction[] records = transactions.getTransactions();
        Object[][] rows = new Object[records.length][4];
        int count = 0;
        for (Transaction record : records) {
            if (!"EXPENSE".equalsIgnoreCase(record.getType())
                    || !YearMonth.from(record.getDate()).equals(month)) continue;
            for (String category : categories) {
                if (category.equalsIgnoreCase(record.getCategory())) {
                    rows[count++] = new Object[]{record.getDate(), record.getCategory(),
                        money(record.getAmount()), record.getDescription()};
                    break;
                }
            }
        }
        Object[][] tableRows = new Object[count][];
        for (int i = 0; i < count; i++) tableRows[i] = rows[i];
        JTable table = new JTable(tableRows, columns);
        table.setDefaultEditor(Object.class, null);
        table.setFont(ThemeManager.SMALL);
        table.setRowHeight(27);
        table.setBackground(ThemeManager.CARD);
        table.setForeground(ThemeManager.TEXT);
        table.setGridColor(ThemeManager.BORDER);
        table.getTableHeader().setBackground(ThemeManager.CARD);
        table.getTableHeader().setForeground(ThemeManager.TEXT);
        JPanel content = UIComponents.card(new BorderLayout(0, 8));
        content.add(UIComponents.heading(name + " · " + month), BorderLayout.NORTH);
        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setPreferredSize(new Dimension(580, 230));
        content.add(tableScroll, BorderLayout.CENTER);
        content.add(UIComponents.caption(count + " matching expense(s) · Read-only preview"), BorderLayout.SOUTH);
        JOptionPane.showMessageDialog(this, content, "Category transactions", JOptionPane.PLAIN_MESSAGE);
    }

    private static String escapeHtml(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static class CategoryDot implements Icon {
        private final Color color;
        CategoryDot(Color color) { this.color = color; }
        public int getIconWidth() { return 12; }
        public int getIconHeight() { return 12; }
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.fillRoundRect(x+1, y+1, 10, 10, 4, 4);
            g2.dispose();
        }
    }

    private static class CrystalScrollBar extends BasicScrollBarUI {
        @Override protected JButton createDecreaseButton(int orientation) { return hiddenArrow(); }
        @Override protected JButton createIncreaseButton(int orientation) { return hiddenArrow(); }
        private JButton hiddenArrow() {
            JButton button = new JButton();
            Dimension zero = new Dimension(0, 0);
            button.setPreferredSize(zero);
            button.setMinimumSize(zero);
            button.setMaximumSize(zero);
            return button;
        }
        @Override protected void paintTrack(Graphics g, JComponent c, Rectangle r) {
            g.setColor(ThemeManager.BACKGROUND);
            g.fillRect(r.x, r.y, r.width, r.height);
        }
        @Override protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
            if (r.isEmpty() || !c.isEnabled()) return;
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setPaint(new GradientPaint(r.x, r.y, ThemeManager.ACCENT,
                    r.x + Math.max(1, r.width), r.y, ThemeManager.SECONDARY));
            g2.fillRoundRect(r.x+2, r.y+2, Math.max(1,r.width-4), Math.max(1,r.height-4), 8, 8);
            g2.dispose();
        }
    }

    private JPanel savingsCard() throws InvalidAmountException {
        JPanel card = UIComponents.card(new BorderLayout(0, 10));
        JPanel header = UIComponents.panel(new BorderLayout(8, 0));
        header.add(UIComponents.heading("Your savings journey"), BorderLayout.CENTER);
        // Savings status is a forecast, not proof that the goal has been reached.
        
        card.add(header, BorderLayout.NORTH);
        JPanel details = vertical();
        double percentage = savings.getProgressPercentage();
        String savingsStatus = savings.getSavingsStatus();
        details.add(left(UIComponents.status(savingsStatus)));
        if (savings.getSavingsGoal() > 0 && percentage >= 100) {
            details.add(UIComponents.label("Projected goal achieved", ThemeManager.BODY, ThemeManager.SUCCESS));
        }
        details.add(Box.createVerticalStrut(10));
        details.add(UIComponents.label(money(savings.getEstimatedSavings()), ThemeManager.NUMBER, ThemeManager.TEXT));
        details.add(UIComponents.caption("Estimated savings / goal " + money(savings.getSavingsGoal())));
        details.add(Box.createVerticalStrut(8));
        details.add(UIComponents.progress(percentage, ThemeManager.SECONDARY));
        details.add(UIComponents.caption(percent(percentage) + " estimated progress"));
        details.add(Box.createVerticalStrut(10));
        if (savings.getSavingsGoal() > 0) {
            details.add(UIComponents.caption("Savings goal: " + money(savings.getSavingsGoal())));
            double difference = savings.getEstimatedSavings() - savings.getSavingsGoal();
            details.add(UIComponents.label((difference >= 0 ? "Projected surplus: " : "Remaining to goal: ")
                    + money(Math.abs(difference)), ThemeManager.HEADING, ThemeManager.TEXT));
            details.add(Box.createVerticalStrut(6));
        }
        details.add(text(savings.getSavingsTip(), 2));
        card.add(details, BorderLayout.CENTER);
        return card;
    }

    private JPanel simulationCard() {
        JPanel card = UIComponents.card(new BorderLayout(0, 10));
        card.add(UIComponents.heading("What if I spend..."), BorderLayout.NORTH);
        JPanel body = vertical();
        JPanel entry = UIComponents.panel(new BorderLayout(6, 0));
        JTextField amountField = UIComponents.input(String.format(Locale.ROOT, "%.2f", simulationAmount), 8);
        JButton apply = UIComponents.button("Preview");
        entry.add(UIComponents.caption("RM"), BorderLayout.WEST);
        entry.add(amountField, BorderLayout.CENTER);
        entry.add(apply, BorderLayout.EAST);
        body.add(entry);
        JSlider slider = UIComponents.glassSlider(0, 1000, (int) Math.min(1000, simulationAmount));
        slider.setOpaque(false);
        slider.setAlignmentX(Component.LEFT_ALIGNMENT);
        slider.setForeground(ThemeManager.SECONDARY);
        body.add(slider);
        body.add(text("Quick slider: RM0 – RM1,000. Enter an exact amount above.", 1));
        body.add(Box.createVerticalStrut(8));
        JLabel result = UIComponents.heading("");
        JLabel balance = UIComponents.label("", ThemeManager.NUMBER.deriveFont(22f), ThemeManager.TEXT);
        JLabel daily = UIComponents.label("", ThemeManager.BODY, ThemeManager.TEXT);
        JPanel statusBox = UIComponents.panel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        JTextArea advice = text("", 3);
        JLabel error = UIComponents.label(" ", ThemeManager.SMALL, ThemeManager.DANGER_TEXT);
        JPanel comparison = UIComponents.panel(new GridLayout(1, 2, 8, 0));
        JPanel before = vertical();
        before.add(UIComponents.caption("BEFORE PURCHASE"));
        before.add(UIComponents.label(money(predictor.getBalance()), ThemeManager.NUMBER.deriveFont(22f), ThemeManager.TEXT));
        try {
            before.add(UIComponents.caption("Runway: " + daysText(predictor.getSurvivalDays(settings.getEmergencyReserve()))));
            before.add(UIComponents.caption("Daily limit: " + money(predictor.getRecommendedDailyLimit(settings.getEmergencyReserve()))));
        } catch (InvalidAmountException ex) {
            before.add(UIComponents.caption("Forecast unavailable"));
        }
        JPanel after = vertical();
        after.add(UIComponents.caption("AFTER PURCHASE"));
        after.add(balance);
        after.add(result);
        after.add(daily);
        comparison.add(before);
        comparison.add(after);
        body.add(comparison);
        body.add(statusBox);
        body.add(advice);
        body.add(error);
        body.add(UIComponents.caption("Preview only. No transaction will be recorded."));
        body.add(UIComponents.caption(settings.getIncludeInAverage() ? "Purchase included in daily average" : "Purchase excluded from daily average"));
        // Both controls share the same backend calculation.
        Runnable update = () -> {
            try {
                double amount = Double.parseDouble(amountField.getText().trim());
                if (!Double.isFinite(amount) || amount < 0) throw new NumberFormatException();
                double reserve = settings.getEmergencyReserve();
                boolean include = settings.getIncludeInAverage();
                String status = simulation.getFinancialStatusAfterPurchase(amount, reserve, include);
                double days = simulation.getSurvivalDaysAfterPurchase(amount, reserve, include);
                double limit = simulation.getDailyLimitAfterPurchase(amount, reserve);
                double afterBalance = simulation.getBalanceAfterPurchase(amount);
                String suggestion = simulation.getPurchaseSuggestion(amount, reserve, include);
                simulationAmount = amount;
                result.setText("Runway: " + daysText(days));
                balance.setText(money(afterBalance));
                balance.setForeground(afterBalance < 0 ? ThemeManager.DANGER_TEXT : ThemeManager.TEXT);
                daily.setText("New daily limit: " + money(limit));
                statusBox.removeAll();
                statusBox.add(UIComponents.status(status));
                statusBox.revalidate();
                statusBox.repaint();
                advice.setText(suggestion);
                error.setText(" ");
            } catch (NumberFormatException | InvalidAmountException ex) {
                error.setText("Enter a valid non-negative RM amount.");
                result.setText("Runway: —");
                balance.setText("—");
                balance.setForeground(ThemeManager.TEXT);
                daily.setText("New daily limit: —");
                statusBox.removeAll();
                statusBox.revalidate();
                statusBox.repaint();
                advice.setText("");
            }
        };
        final boolean[] syncing = {false};
        slider.addChangeListener(e -> {
            if (syncing[0]) return;
            amountField.setText(String.format(Locale.ROOT, "%.2f", (double) slider.getValue()));
            update.run();
        });
        Runnable applyAmount = () -> {
            update.run();
            syncing[0] = true;
            slider.setValue((int) Math.min(1000, Math.round(simulationAmount)));
            syncing[0] = false;
        };
        apply.addActionListener(e -> applyAmount.run());
        amountField.addActionListener(e -> applyAmount.run());
        update.run();
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    private JPanel tipsCard() throws InvalidAmountException, InvalidBudgetException {
        JPanel card = UIComponents.card(new BorderLayout(0, 8), ThemeManager.companionBackground());
        card.setBorder(new EmptyBorder(10, 14, 10, 14));
        JPanel body = vertical();
        String status = predictor.getFinancialStatus(settings.getEmergencyReserve());
        String[] messages = tips.getTips();
        // A budget alert can coexist with a healthy overall money runway.
        if (status.equals("On Track")) {
            String budgetAlert = budgets.getBudgetStatus(BudgetManager.TOTAL, YearMonth.now());
            for (String category : transactions.getExpenseCategories()) {
                String categoryStatus = budgets.getBudgetStatus(category, YearMonth.now());
                if (categoryStatus.equals("Overspent")) budgetAlert = categoryStatus;
                else if (!budgetAlert.equals("Overspent") && categoryStatus.equals("Budget Used")) budgetAlert = categoryStatus;
                else if (!budgetAlert.equals("Overspent") && !budgetAlert.equals("Budget Used") && categoryStatus.equals("Near Limit")) budgetAlert = categoryStatus;
            }
            if (budgetAlert.equals("Overspent") || budgetAlert.equals("Budget Used") || budgetAlert.equals("Near Limit")) status = budgetAlert;
        }
        JPanel summary = UIComponents.panel(new BorderLayout(10, 0));
        summary.add(MascotManager.getMascot(status, 56), BorderLayout.WEST);
        JPanel words = vertical();
        JPanel name = UIComponents.panel(new FlowLayout(FlowLayout.LEFT, 7, 0));
        name.add(UIComponents.heading("Mr. Wise"));
        name.add(UIComponents.caption("· Financial Companion"));
        name.add(UIComponents.status(status));
        name.setAlignmentX(Component.LEFT_ALIGNMENT);
        words.add(name);
        String first = "Review your spending to build healthier money habits.";
        for (String message : messages) {
            if (message != null && !message.isBlank()) { first = message; break; }
        }
        words.add(text(cleanTip(first), 2));
        summary.add(words, BorderLayout.CENTER);
        body.add(summary);
        JButton toggle = UIComponents.button(insightsExpanded ? "Hide insights" : "View insights");
        JPanel details = vertical();
        for (String message : messages) {
            if (message != null && !message.isBlank()) {
                if (!message.equals(first)) details.add(text("• " + cleanTip(message), 2));
            }
        }
        if (details.getComponentCount() == 0) details.add(UIComponents.caption("No additional alerts at this time."));
        details.setVisible(insightsExpanded);
        toggle.addActionListener(e -> {
            insightsExpanded = !insightsExpanded;
            details.setVisible(insightsExpanded);
            toggle.setText(insightsExpanded ? "Hide insights" : "View insights");
            card.revalidate();
            card.repaint();
        });
        JPanel action = UIComponents.panel(new GridBagLayout());
        action.add(toggle);
        summary.add(action, BorderLayout.EAST);
        body.add(details);
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    // Fix the wording of existing budget tips without changing backend rules.
    private static String cleanTip(String message) {
        return message.replace("a others budget", "a budget for Others");
    }

    private static JPanel vertical() {
        JPanel panel = UIComponents.panel(null);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);
        return panel;
    }
    private static JPanel left(JComponent component) {
        JPanel p = UIComponents.panel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        p.add(component);
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        return p;
    }
    private static JLabel white(String value, Font font) {
        return UIComponents.label(value, font, Color.WHITE);
    }
    private static JTextArea text(String value, int rows) {
        JTextArea area = new JTextArea(value, rows, 22);
        area.setFont(ThemeManager.SMALL);
        area.setForeground(ThemeManager.MUTED);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setOpaque(false);
        area.setEditable(false);
        area.setFocusable(false);
        area.setAlignmentX(Component.LEFT_ALIGNMENT);
        return area;
    }
    private static String money(double amount) {
        return Double.isFinite(amount) ? String.format(Locale.ROOT, "RM%,.2f", amount) : "N/A";
    }
    private static String percent(double value) {
        return Double.isFinite(value) ? String.format(Locale.ROOT, "%.1f%%", value) : "N/A";
    }
    private static String daysText(double days) {
        if (Double.isNaN(days)) return "N/A";
        if (Double.isInfinite(days)) return "No limit estimated";
        return String.format(Locale.ROOT, "%.1f days", days);
    }

    // Small line icons for the three metric cards.
    private static class MetricIcon implements Icon {
        private final String type;
        MetricIcon(String type) { this.type = type; }
        public int getIconWidth() { return 20; }
        public int getIconHeight() { return 20; }
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.translate(x, y);
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(ThemeManager.isDarkMode() ? ThemeManager.ACCENT : ThemeManager.SECONDARY);
            g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            if (type.equals("wallet")) {
                g2.drawRoundRect(2, 4, 16, 12, 4, 4);
                g2.drawRoundRect(12, 8, 6, 5, 2, 2);
            } else if (type.equals("trend")) {
                g2.drawPolyline(new int[]{2,7,11,17}, new int[]{15,9,12,4}, 4);
                g2.drawLine(13,4,17,4); g2.drawLine(17,4,17,8);
            } else {
                g2.drawRoundRect(2,4,16,14,4,4);
                g2.drawLine(2,8,18,8); g2.drawLine(6,2,6,6); g2.drawLine(14,2,14,6);
            }
            g2.dispose();
        }
    }

    // Keep the content fitted to the window while allowing vertical scrolling.
    private static class ScrollContent extends JPanel implements Scrollable {
        ScrollContent() {
            super(new BorderLayout());
            setOpaque(false);
        }
        public Dimension getPreferredScrollableViewportSize() { return new Dimension(900, 700); }
        public int getScrollableUnitIncrement(Rectangle r, int orientation, int direction) { return 18; }
        public int getScrollableBlockIncrement(Rectangle r, int orientation, int direction) { return Math.max(18, r.height - 18); }
        public boolean getScrollableTracksViewportWidth() { return true; }
        public boolean getScrollableTracksViewportHeight() { return false; }
    }

    // Plot the actual backend forecast over the remaining days (including today).
    private static class RunwayChart extends JPanel {
        private final double balance, reserve, forecast, survivalDays;
        private final int remaining;
        private final LocalDate startDate = LocalDate.now();
        private int hoverDay = -1;
        RunwayChart(double balance, double reserve, double forecast, int remaining, double survivalDays) {
            this.balance = balance;
            this.reserve = reserve;
            this.forecast = forecast;
            this.remaining = remaining;
            this.survivalDays = survivalDays;
            setOpaque(false);
            setPreferredSize(new Dimension(300, 106));
            setAlignmentX(Component.LEFT_ALIGNMENT);
            setToolTipText("Move over the forecast to inspect the projected balance");
            MouseAdapter mouse = new MouseAdapter() {
                @Override public void mouseMoved(MouseEvent e) {
                    if (remaining <= 0 || !Double.isFinite(forecast)) return;
                    double fraction = (e.getX() - 7.0) / Math.max(1, getWidth() - 14);
                    hoverDay = Math.max(0, Math.min(remaining, (int)Math.round(fraction * remaining)));
                    repaint();
                }
                @Override public void mouseExited(MouseEvent e) { hoverDay = -1; repaint(); }
            };
            addMouseMotionListener(mouse);
            addMouseListener(mouse);
        }
        @Override public String getToolTipText(MouseEvent e) {
            if (hoverDay < 0 || remaining <= 0 || !Double.isFinite(forecast)) return null;
            double value = balance + (forecast - balance) * hoverDay / remaining;
            String when = hoverDay == 0 ? "Current balance" : "End " + startDate.plusDays(hoverDay - 1);
            return when + ": " + money(value);

        }
        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setFont(ThemeManager.SMALL.deriveFont(10f));
            int left = 7, right = getWidth() - 7, top = 22, bottom = getHeight() - 24;
            if (!Double.isFinite(forecast) || right <= left || bottom <= top) {
                g2.setColor(ThemeManager.ACCENT);
                g2.drawString("Record expenses to estimate your runway.", 4, 32);
                g2.dispose();
                return;
            }
            double min = Math.min(0, Math.min(balance, forecast));
            double max = Math.max(1, Math.max(reserve, Math.max(balance, forecast)));
            double span = max - min;
            int startY = bottom - (int)((balance-min)/span*(bottom-top));
            int endY = bottom - (int)((forecast-min)/span*(bottom-top));
            int reserveY = bottom - (int)((reserve-min)/span*(bottom-top));
            g2.setPaint(new GradientPaint(0, top, new Color(193,232,255,110),
                    0, bottom, new Color(193,232,255,8)));
            g2.fillPolygon(new int[]{left,right,right,left}, new int[]{startY,endY,bottom,bottom},4);
            g2.setColor(ThemeManager.WARNING);
            g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1, new float[]{4,4}, 0));
            g2.drawLine(left,reserveY,right,reserveY);
            g2.setColor(ThemeManager.ACCENT);
            g2.setStroke(new BasicStroke(2.5f));
            g2.drawLine(left,startY,right,endY);
            g2.fillOval(left-4,startY-4,8,8);
            g2.fillOval(right-4,endY-4,8,8);
            g2.setColor(Color.WHITE);
            g2.fillOval(left-2,startY-2,4,4);
            g2.fillOval(right-2,endY-2,4,4);
            if (Double.isFinite(survivalDays) && survivalDays > 0 && survivalDays <= remaining) {
                int x = left + (int)((right-left)*survivalDays/remaining);
                g2.setColor(ThemeManager.WARNING);
                g2.fillOval(x-4,reserveY-4,8,8);
            }
            g2.setColor(Color.WHITE);
            g2.drawString(money(balance), left, 13);
            String end = money(forecast);
            g2.drawString(end, right-g2.getFontMetrics().stringWidth(end), 13);
            if (hoverDay >= 0 && remaining > 0) {
                double fraction = hoverDay / (double)remaining;
                int hx = left + (int)Math.round((right-left)*fraction);
                int hy = startY + (int)Math.round((endY-startY)*fraction);
                g2.setColor(new Color(220,245,255,150));
                g2.setStroke(new BasicStroke(1f));
                g2.drawLine(hx, top, hx, bottom);
                g2.setColor(Color.WHITE);
                g2.fillOval(hx-4,hy-4,8,8);
            }
            String today = startDate.format(DateTimeFormatter.ofPattern("dd MMM"));
            String endMonth = "End " + YearMonth.now().atEndOfMonth().format(DateTimeFormatter.ofPattern("dd MMM"));
            g2.drawString(today, left, getHeight()-8);
            g2.drawString(endMonth, right-g2.getFontMetrics().stringWidth(endMonth), getHeight()-8);
            g2.dispose();
        }
    }

    private static class Donut extends JPanel {
        private final String[] categories;
        private final double[] amounts;
        private final double total;
        private int hovered = -1;
        Donut(String[] categories, double[] amounts, double total, java.util.function.IntConsumer onSelect) {
            this.categories = categories;
            this.amounts = amounts;
            this.total = total;
            setOpaque(false);
            setPreferredSize(new Dimension(145, 145));
            setMinimumSize(new Dimension(110, 110));
            setToolTipText("Spending by category");
            MouseAdapter mouse = new MouseAdapter() {
                @Override public void mouseMoved(MouseEvent e) {
                    setHovered(categoryAt(e));
                    setCursor(Cursor.getPredefinedCursor(hovered >= 0 ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
                }
                @Override public void mouseExited(MouseEvent e) { setHovered(-1); }
                @Override public void mouseClicked(MouseEvent e) {
                    int index = categoryAt(e);
                    if (index >= 0 && SwingUtilities.isLeftMouseButton(e)) onSelect.accept(index);
                }
            };
            addMouseMotionListener(mouse);
            addMouseListener(mouse);
        }
        void setHovered(int index) {
            if (total <= 0) index = -1;
            if (hovered != index) { hovered = index; repaint(); }
        }
        @Override
        public String getToolTipText(MouseEvent event) {
            int i = categoryAt(event);
            return i < 0 ? null : categories[i] + ": " + money(amounts[i])
                    + " (" + percent(amounts[i] / total * 100) + ")";
        }
        private int categoryAt(MouseEvent event) {
            int size = Math.max(1, Math.min(208, Math.min(getWidth(), getHeight()) - 36));
            double dx = event.getX() - getWidth() / 2.0;
            double dy = event.getY() - getHeight() / 2.0;
            if (Math.abs(Math.hypot(dx, dy) - size / 2.0) > 16 || total <= 0) return -1;
            double angle = (Math.toDegrees(Math.atan2(dx, -dy)) + 360) % 360;
            double end = 0;
            for (int i = 0; i < amounts.length; i++) {
                double sweep = amounts[i] / total * 360;
                double gap = Math.min(2.4, sweep * 0.12);
                if (angle >= end + gap / 2 && angle < end + sweep - gap / 2)
                    return i;
                end += sweep;
            }
            return -1;
        }
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int size = Math.max(1, Math.min(208, Math.min(getWidth(), getHeight()) - 36));
            int x = (getWidth()-size)/2, y = (getHeight()-size)/2;
            g2.setStroke(new BasicStroke(26, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
            if (total <= 0) {
                g2.setColor(ThemeManager.BORDER);
                g2.drawOval(x, y, size, size);
            }
            double angle = 90;
            Color[] colors = ThemeManager.getChartColors();
            for (int i = 0; i < amounts.length && total > 0; i++) {
                double sweep = amounts[i] / total * 360;
                if (sweep > 0) {
                    double gap = Math.min(2.4, sweep * 0.12);
                    g2.setColor(colors[i % colors.length]);
                    g2.setComposite(AlphaComposite.SrcOver.derive(hovered >= 0 && hovered != i ? 0.42f : 1f));
                    g2.setStroke(new BasicStroke(hovered == i ? 32 : 26, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
                    g2.draw(new java.awt.geom.Arc2D.Double(x, y, size, size,
                            angle - gap / 2, -(sweep - gap), java.awt.geom.Arc2D.OPEN));
                }
                angle -= sweep;
            }
            g2.setComposite(AlphaComposite.SrcOver);
            g2.setColor(ThemeManager.TEXT);
            g2.setFont(ThemeManager.NUMBER.deriveFont(22f));
            String value = money(hovered >= 0 ? amounts[hovered] : total);
            while (g2.getFontMetrics().stringWidth(value) > Math.max(10, size - 38)
                    && g2.getFont().getSize() > 9) {
                g2.setFont(g2.getFont().deriveFont(g2.getFont().getSize2D() - 1));
            }
            g2.drawString(value, (getWidth()-g2.getFontMetrics().stringWidth(value))/2, getHeight()/2+2);
            g2.setFont(ThemeManager.SMALL);
            g2.setColor(ThemeManager.MUTED);
            String subtitle = hovered >= 0 ? percent(amounts[hovered] / total * 100) : "Total spent";
            if (hovered >= 0) subtitle = categories[hovered] + " · " + subtitle;
            while (g2.getFontMetrics().stringWidth(subtitle) > Math.max(10, size-36) && g2.getFont().getSize() > 9) g2.setFont(g2.getFont().deriveFont(g2.getFont().getSize2D()-1));
            g2.drawString(subtitle, (getWidth()-g2.getFontMetrics().stringWidth(subtitle))/2, getHeight()/2+19);
            g2.dispose();
        }
    }
}
