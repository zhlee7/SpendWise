/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.spendwise.gui;

import com.spendwise.budget.Budget;
import com.spendwise.budget.BudgetManager;
import com.spendwise.budget.SmartBudgetAllocator;
import com.spendwise.exception.InvalidBudgetException;
import com.spendwise.transaction.TransactionManager;
import java.awt.*;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/**
 * Monthly budget management using the shared budget and transaction data.
 * @author 24231510-sketch
 */
public class BudgetPage extends JPanel {
    private final BudgetManager budgets;
    private final SmartBudgetAllocator allocator;
    private final Runnable onChanged;
    private YearMonth month;
    private JScrollPane scroll;

    public BudgetPage(TransactionManager transactions, BudgetManager budgets) {
        this(transactions, budgets, null);
    }

    // The main application can supply a refresh or persistence callback.
    public BudgetPage(TransactionManager transactions, BudgetManager budgets, Runnable onChanged) {
        super(new BorderLayout());
        this.budgets = budgets;
        this.allocator = new SmartBudgetAllocator(transactions, budgets);
        this.onChanged = onChanged;
        refresh();
    }

    public void refresh() {
        int position = scroll == null ? 0 : scroll.getVerticalScrollBar().getValue();
        month = YearMonth.now();
        removeAll();
        JPanel content = vertical();
        content.setBorder(new EmptyBorder(16, 20, 20, 20));
        content.add(UIComponents.caption("SPENDWISE  /  " + month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH))));
        content.add(UIComponents.label("Make every ringgit count.", ThemeManager.TITLE, ThemeManager.TEXT));
        content.add(UIComponents.caption("Set your limits, track your spending and plan ahead."));
        gap(content, 14);
        try {
            content.add(summary());
            gap(content, 12);
            content.add(allocationCard());
            gap(content, 12);
            content.add(UIComponents.heading("Category budgets"));
            gap(content, 6);
            String[] categories = allocator.getCategories();
            for (int i = 0; i < categories.length; i += 2) {
                JPanel row = UIComponents.panel(new GridLayout(1, 2, 12, 0));
                row.add(categoryCard(categories[i]));
                if (i + 1 < categories.length) row.add(categoryCard(categories[i + 1]));
                else row.add(UIComponents.panel(new BorderLayout()));
                content.add(row);
                gap(content, 10);
            }
            JPanel note = UIComponents.card(new BorderLayout(), ThemeManager.companionBackground());
            note.add(message("Rollover carries unused budget allowance into the next month when enabled. It does not add money to your balance."));
            content.add(note);
        } catch (InvalidBudgetException ex) {
            content.add(message(ex.getMessage()));
        }
        JPanel top = UIComponents.panel(new BorderLayout());
        top.add(content, BorderLayout.NORTH);
        scroll = new JScrollPane(top);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        JPanel background = UIComponents.pageBackground(new BorderLayout());
        background.add(scroll, BorderLayout.CENTER);
        add(background, BorderLayout.CENTER);
        revalidate();
        repaint();
        SwingUtilities.invokeLater(() -> scroll.getVerticalScrollBar().setValue(position));
    }

    private JPanel summary() throws InvalidBudgetException {
        JPanel card = UIComponents.oceanCard(new BorderLayout(16, 12));
        Budget total = budgets.getBudget(BudgetManager.TOTAL, month);
        JPanel header = UIComponents.panel(new BorderLayout());
        header.add(white("TOTAL MONTHLY BUDGET", ThemeManager.SMALL), BorderLayout.WEST);
        JButton edit = UIComponents.button(total == null ? "Set budget" : "Edit total budget");
        edit.addActionListener(e -> editBudget(BudgetManager.TOTAL));
        header.add(edit, BorderLayout.EAST);
        card.add(header, BorderLayout.NORTH);
        JPanel body = vertical();
        body.add(white(total == null ? "Not set" : money(total.getTotalBudget()), ThemeManager.HERO_NUMBER));
        body.add(white(total == null ? "Choose a monthly spending limit." : "Base " + money(total.getAmount()) + "  +  Carried " + money(total.getCarriedAmount()), ThemeManager.SMALL));
        gap(body, 12);
        JPanel figures = UIComponents.panel(new GridLayout(1, 3, 8, 0));
        figures.add(heroMetric("SPENT", money(budgets.getSpentAmount(BudgetManager.TOTAL, month))));
        figures.add(heroMetric("REMAINING", total == null ? "—" : money(budgets.getRemainingBudget(BudgetManager.TOTAL, month))));
        figures.add(heroMetric("ALLOCATED", money(budgets.getTotalAllocatedBudget(month))));
        body.add(figures);
        gap(body, 10);
        String status = budgets.getBudgetStatus(BudgetManager.TOTAL, month);
        body.add(UIComponents.progress(budgets.getUsagePercentage(BudgetManager.TOTAL, month), ThemeManager.budgetBarColor(status)));
        gap(body, 5);
        double percent = budgets.getUsagePercentage(BudgetManager.TOTAL, month);
        body.add(white(status + "  ·  " + percentText(percent) + (total != null && total.isRollover() ? "  ·  Rollover on" : ""), ThemeManager.SMALL));
        if (total != null && budgets.getOverspentAmount(BudgetManager.TOTAL, month) > 0) {
            body.add(white("Overspent by " + money(budgets.getOverspentAmount(BudgetManager.TOTAL, month)), ThemeManager.BODY));
        }
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    private JPanel heroMetric(String name, String amount) {
        JPanel p = vertical();
        p.add(white(name, ThemeManager.SMALL));
        p.add(white(amount, ThemeManager.HEADING));
        return p;
    }

    private JPanel allocationCard() throws InvalidBudgetException {
        JPanel card = UIComponents.card(new BorderLayout(14, 10));
        JPanel body = vertical();
        body.add(UIComponents.heading("Smart budget allocation"));
        gap(body, 5);
        body.add(message("Use last month's spending to suggest category limits. Review and edit before applying."));
        gap(body, 7);
        body.add(message(budgets.getAllocationWarning(month)));
        body.add(message(budgets.getBudgetBalanceWarning(month)));
        boolean history = allocator.hasHistoricalSpending(month);
        if (!history) body.add(message("No expenses last month. You can still set your budgets manually."));
        card.add(body, BorderLayout.CENTER);
        JPanel actions = vertical();
        JButton recommend = UIComponents.button("Plan my budget");
        recommend.setEnabled(history);
        recommend.addActionListener(e -> planBudget());
        actions.add(recommend);
        card.add(actions, BorderLayout.EAST);
        return card;
    }

    private JPanel categoryCard(String category) throws InvalidBudgetException {
        Budget budget = budgets.getBudget(category, month);
        String status = budgets.getBudgetStatus(category, month);
        double spent = budgets.getSpentAmount(category, month);
        JPanel card = UIComponents.card(new BorderLayout(10, 8));
        JPanel header = UIComponents.panel(new BorderLayout());
        header.add(UIComponents.heading(category), BorderLayout.WEST);
        header.add(UIComponents.status(status), BorderLayout.EAST);
        card.add(header, BorderLayout.NORTH);
        JPanel body = vertical();
        body.add(UIComponents.label(money(spent), ThemeManager.NUMBER, ThemeManager.TEXT));
        body.add(UIComponents.caption(budget == null ? "Spent · no budget set" : "Spent of " + money(budget.getTotalBudget())));
        gap(body, 7);
        double percent = budgets.getUsagePercentage(category, month);
        body.add(UIComponents.progress(percent, ThemeManager.budgetBarColor(status)));
        body.add(UIComponents.caption(percentText(percent)));
        gap(body, 6);
        if (budget != null) {
            body.add(UIComponents.caption("Base " + money(budget.getAmount()) + "  ·  Carried " + money(budget.getCarriedAmount())));
            double excess = budgets.getOverspentAmount(category, month);
            body.add(UIComponents.label(excess > 0 ? "Overspent " + money(excess) : "Remaining " + money(budgets.getRemainingBudget(category, month)), ThemeManager.BODY,
                    excess > 0 ? ThemeManager.DANGER_TEXT : ThemeManager.TEXT));
            body.add(UIComponents.caption("Rollover " + (budget.isRollover() ? "on" : "off")));
        } else {
            body.add(UIComponents.caption("Set a limit to start tracking this category."));
        }
        card.add(body, BorderLayout.CENTER);
        JPanel actions = UIComponents.panel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        JButton edit = UIComponents.button(budget == null ? "Set budget" : "Edit budget");
        edit.addActionListener(e -> editBudget(category));
        actions.add(edit);
        if (budget != null) {
            JButton remove = UIComponents.button("Remove");
            remove.addActionListener(e -> removeBudget(category));
            actions.add(remove);
        }
        card.add(actions, BorderLayout.SOUTH);
        return card;
    }

    // Edit only the base amount. Carried funds stay in the backend record.
    private void editBudget(String category) {
        try {
            Budget existing = budgets.getBudget(category, month);
            JTextField amount = UIComponents.input(existing == null ? "" : decimal(existing.getAmount()), 12);
            JCheckBox rollover = new JCheckBox("Carry unused allowance into next month", existing != null && existing.isRollover());
            JPanel form = vertical();
            form.add(new JLabel("Base monthly budget (RM)"));
            form.add(amount);
            form.add(rollover);
            if (existing != null) form.add(new JLabel("Existing carried allowance: " + money(existing.getCarriedAmount())));
            while (JOptionPane.showConfirmDialog(this, form, category + " budget", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
                try {
                    budgets.setBudget(category, month, readAmount(amount));
                    budgets.getBudget(category, month).setRollover(rollover.isSelected());
                    changed();
                    return;
                } catch (InvalidBudgetException ex) { error(ex.getMessage()); }
            }
        } catch (InvalidBudgetException ex) { error(ex.getMessage()); }
    }

    private void removeBudget(String category) {
        int answer = JOptionPane.showConfirmDialog(this,
                "Remove the " + category + " budget for " + month + "?\nTransactions will not be deleted.",
                "Remove budget", JOptionPane.YES_NO_OPTION);
        if (answer != JOptionPane.YES_OPTION) return;
        try {
            budgets.removeBudget(category, month);
            changed();
        } catch (InvalidBudgetException ex) { error(ex.getMessage()); }
    }

    // Recommendations are previews until the user explicitly applies them.
    private void planBudget() {
        try {
            Budget total = budgets.getBudget(BudgetManager.TOTAL, month);
            JTextField target = UIComponents.input(total == null ? "" : decimal(total.getAmount()), 12);
            JPanel start = vertical();
            start.add(new JLabel("Total base budget (RM)"));
            start.add(target);
            if (JOptionPane.showConfirmDialog(this, start, "Plan my budget", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
            double totalBudget = readAmount(target);
            double[] recommended = allocator.getRecommendedAmounts(month, totalBudget);
            double[] previous = allocator.getPreviousSpending(month);
            String[] categories = allocator.getCategories();
            JTextField[] fields = new JTextField[categories.length];
            JPanel form = new JPanel(new GridLayout(0, 3, 8, 7));
            form.add(new JLabel("Category"));
            form.add(new JLabel("Last month"));
            form.add(new JLabel("New base (RM)"));
            for (int i = 0; i < categories.length; i++) {
                form.add(new JLabel(categories[i]));
                form.add(new JLabel(money(previous[i])));
                fields[i] = UIComponents.input(decimal(recommended[i]), 9);
                form.add(fields[i]);
            }
            JTextArea tip = new JTextArea(allocator.getOptimizationTip(month), 4, 36);
            tip.setLineWrap(true);
            tip.setWrapStyleWord(true);
            tip.setEditable(false);
            JPanel preview = new JPanel(new BorderLayout(0, 10));
            preview.add(form, BorderLayout.CENTER);
            preview.add(tip, BorderLayout.SOUTH);
            while (JOptionPane.showConfirmDialog(this, preview, "Review allocation · " + money(totalBudget), JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
                try {
                    double[] amounts = new double[fields.length];
                    for (int i = 0; i < fields.length; i++) amounts[i] = readAmount(fields[i]);
                    String warning = allocator.getAllocationWarning(month, totalBudget, amounts);
                    int answer = JOptionPane.showConfirmDialog(this, warning + "\nApply these base budgets? Existing limits will be updated.",
                            "Confirm allocation", JOptionPane.YES_NO_OPTION);
                    if (answer == JOptionPane.YES_OPTION) {
                        allocator.applyAllocation(month, totalBudget, amounts, true);
                        changed();
                        return;
                    }
                } catch (InvalidBudgetException ex) { error(ex.getMessage()); }
            }
        } catch (InvalidBudgetException ex) { error(ex.getMessage()); }
    }

    private double readAmount(JTextField field) throws InvalidBudgetException {
        String value = field.getText().trim();
        if (!value.matches("[0-9]+(\\.[0-9]{1,2})?")) {
            throw new InvalidBudgetException("Enter a non-negative amount with up to two decimal places.");
        }
        try {
            double amount = Double.parseDouble(value);
            if (!Double.isFinite(amount) || amount > 1000000000000.0) throw new InvalidBudgetException("Enter an amount up to RM1 trillion.");
            return amount;
        } catch (NumberFormatException ex) { throw new InvalidBudgetException("Enter a valid amount."); }
    }

    private void changed() {
        refresh();
        if (onChanged != null) onChanged.run();
    }

    private void error(String text) {
        JOptionPane.showMessageDialog(this, text, "Budget", JOptionPane.ERROR_MESSAGE);
    }

    private JPanel vertical() {
        JPanel panel = UIComponents.panel(new BorderLayout());
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        return panel;
    }

    private void gap(JPanel panel, int height) { panel.add(Box.createVerticalStrut(height)); }
    private JLabel white(String text, Font font) { return UIComponents.label(text, font, Color.WHITE); }
    private JTextArea message(String text) {
        JTextArea area = new JTextArea(text);
        area.setFont(ThemeManager.SMALL);
        area.setForeground(ThemeManager.MUTED);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setEditable(false);
        area.setOpaque(false);
        area.setAlignmentX(Component.LEFT_ALIGNMENT);
        return area;
    }
    private String money(double value) { return Double.isFinite(value) ? String.format(Locale.ROOT, "RM%,.2f", value) : "—"; }
    private String decimal(double value) { return String.format(Locale.ROOT, "%.2f", value); }
    private String percentText(double value) { return Double.isFinite(value) ? String.format(Locale.ROOT, "%.1f%% used", value) : "Usage not available"; }
}