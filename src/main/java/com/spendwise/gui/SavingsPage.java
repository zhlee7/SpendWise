/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.spendwise.gui;

import com.spendwise.budget.FinancialSettings;
import com.spendwise.budget.SavingsGoalProgress;
import com.spendwise.exception.InvalidAmountException;
import com.spendwise.survival.SurvivalPredictor;
import com.spendwise.transaction.TransactionManager;
import java.awt.*;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/**
 * Monthly savings forecast and goal management.
 * @author 24231510-sketch
 */
public class SavingsPage extends JPanel {
    private final FinancialSettings settings;
    private final SurvivalPredictor predictor;
    private final SavingsGoalProgress savings;
    private final Runnable onChanged;
    private JTextField goalInput;
    private JScrollPane scroll;

    public SavingsPage(TransactionManager transactions, FinancialSettings settings) {
        this(transactions, settings, null);
    }

    public SavingsPage(TransactionManager transactions, FinancialSettings settings, Runnable onChanged) {
        super(new BorderLayout());
        this.settings = settings;
        this.predictor = new SurvivalPredictor(transactions);
        this.savings = new SavingsGoalProgress(predictor, settings);
        this.onChanged = onChanged;
        refresh();
    }

    // Rebuild with current financial data and the active theme.
    public void refresh() {
        int position = scroll == null ? 0 : scroll.getVerticalScrollBar().getValue();
        removeAll();
        JPanel content = vertical();
        content.setBorder(new EmptyBorder(16, 20, 20, 20));
        content.add(UIComponents.caption("SPENDWISE  /  " + YearMonth.now().format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH))));
        content.add(UIComponents.label("Give your money a purpose.", ThemeManager.TITLE, ThemeManager.TEXT));
        content.add(UIComponents.caption("Plan your monthly savings without touching your emergency reserve."));
        gap(content, 12);
        try {
            content.add(summary());
            if (LocalDate.now().getDayOfMonth() <= 7) {
                gap(content, 10);
                JPanel note = UIComponents.card(new BorderLayout(), ThemeManager.companionBackground());
                note.setBorder(new EmptyBorder(9, 14, 9, 14));
                note.add(message("Early-month estimate: the forecast may change as more expenses are recorded.", 2));
                content.add(note);
            }
            gap(content, 12);
            JPanel row = UIComponents.panel(new GridLayout(1, 2, 12, 0));
            row.add(goalCard());
            row.add(planCard());
            content.add(row);
            gap(content, 12);
            content.add(companion());
        } catch (InvalidAmountException ex) {
            content.add(UIComponents.label(ex.getMessage(), ThemeManager.BODY, ThemeManager.DANGER_TEXT));
        }
        JPanel top = new ScrollContent();
        top.add(content, BorderLayout.NORTH);
        scroll = new JScrollPane(top);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        JPanel background = UIComponents.pageBackground(new BorderLayout());
        background.add(scroll, BorderLayout.CENTER);
        add(background, BorderLayout.CENTER);
        revalidate();
        repaint();
        SwingUtilities.invokeLater(() -> scroll.getVerticalScrollBar().setValue(position));
    }

    private JPanel summary() throws InvalidAmountException {
        JPanel card = UIComponents.oceanCard(new BorderLayout(20, 12));
        JPanel main = vertical();
        String status = savings.getSavingsStatus();
        double estimate = savings.getEstimatedSavings();
        double progress = savings.getProgressPercentage();
        main.add(white("ESTIMATED MONTH-END SAVINGS", ThemeManager.SMALL));
        gap(main, 5);
        main.add(white(money(estimate), ThemeManager.HERO_NUMBER));
        main.add(white("Forecast only · not money already saved", ThemeManager.SMALL));
        gap(main, 8);
        main.add(UIComponents.status(status));
        if (Double.isFinite(progress) && progress >= 100) {
            main.add(white("Projected goal achieved", ThemeManager.BODY));
        }
        card.add(main, BorderLayout.WEST);
        JPanel details = vertical();
        details.add(white("YOUR MONTHLY GOAL", ThemeManager.SMALL));
        details.add(white(savings.hasSavingsGoal() ? money(savings.getSavingsGoal()) : "Not set", ThemeManager.NUMBER));
        gap(details, 8);
        details.add(UIComponents.progress(progress, ThemeManager.budgetBarColor(status)));
        gap(details, 5);
        details.add(white(Double.isFinite(progress) ? String.format(Locale.ROOT, "%.1f%% of goal projected", progress) : "Set a goal and record expenses to estimate progress.", ThemeManager.SMALL));
        if (savings.hasSavingsGoal() && Double.isFinite(estimate)) {
            double difference = estimate - savings.getSavingsGoal();
            details.add(white((difference >= 0 ? "Projected surplus: " : "Projected shortfall: ") + money(Math.abs(difference)), ThemeManager.BODY));
        }
        card.add(details, BorderLayout.CENTER);
        JPanel figures = UIComponents.panel(new GridLayout(1, 3, 12, 0));
        figures.add(heroMetric("CURRENT BALANCE", money(predictor.getBalance())));
        figures.add(heroMetric("MONTH-END FORECAST", money(predictor.getProjectedEndMonthBalance())));
        figures.add(heroMetric("PROTECTED RESERVE", money(settings.getEmergencyReserve())));
        card.add(figures, BorderLayout.SOUTH);
        return card;
    }

    private JPanel heroMetric(String name, String value) {
        JPanel p = vertical();
        p.add(white(name, ThemeManager.SMALL));
        p.add(white(value, ThemeManager.HEADING));
        return p;
    }

    private JPanel goalCard() {
        JPanel card = UIComponents.card(new BorderLayout(0, 10));
        JPanel body = vertical();
        body.add(UIComponents.heading("Your savings goal"));
        gap(body, 7);
        body.add(message("Choose the amount you want to have available at month-end after protecting your reserve."));
        gap(body, 14);
        body.add(UIComponents.caption("Monthly goal (RM)"));
        goalInput = UIComponents.input(String.format(Locale.ROOT, "%.2f", settings.getSavingsGoal()), 12);
        goalInput.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        goalInput.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(goalInput);
        gap(body, 9);
        JPanel actions = UIComponents.panel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        JButton save = UIComponents.button("Save goal");
        save.addActionListener(e -> saveGoal());
        goalInput.addActionListener(e -> saveGoal());
        actions.add(save);
        JButton clear = UIComponents.button("Clear goal");
        clear.setEnabled(savings.hasSavingsGoal());
        clear.addActionListener(e -> {
            if (JOptionPane.showConfirmDialog(this, "Clear the monthly savings goal? No transactions will be changed.", "Clear goal", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                updateGoal(0);
            }
        });
        actions.add(clear);
        body.add(actions);
        gap(body, 12);
        body.add(message("A goal is a planning target. Saving or clearing it does not deposit, transfer or spend money."));
        card.add(body, BorderLayout.NORTH);
        return card;
    }

    private JPanel planCard() throws InvalidAmountException {
        JPanel card = UIComponents.card(new BorderLayout());
        JPanel body = vertical();
        body.add(UIComponents.heading("Your savings plan"));
        gap(body, 8);
        if (!savings.hasSavingsGoal()) {
            body.add(message("Set a goal to unlock your recommended daily spending limit for savings."));
        } else {
            double protectedAmount = settings.getEmergencyReserve() + savings.getSavingsGoal();
            double limit = predictor.getRecommendedDailyLimit(protectedAmount);
            body.add(UIComponents.caption("DAILY SPENDING LIMIT TO MEET GOAL"));
            body.add(UIComponents.label(money(limit), ThemeManager.NUMBER, ThemeManager.TEXT));
            body.add(message("Assumes no new income and " + predictor.getDaysRemaining() + " remaining spending days, including today."));
            gap(body, 10);
            double extra = savings.getAdditionalFundsNeeded();
            if (extra > 0) {
                body.add(UIComponents.label("Extra funds needed", ThemeManager.BODY, ThemeManager.DANGER_TEXT));
                body.add(UIComponents.label(money(extra), ThemeManager.HEADING, ThemeManager.DANGER_TEXT));
                body.add(message("Even spending nothing more will not fully fund this goal and reserve."));
            } else if (!predictor.hasSpendingData()) {
                body.add(message("Record expenses to estimate whether your current spending is on track."));
            } else {
                double reduction = savings.getRequiredDailyReduction();
                body.add(UIComponents.caption("Recommended daily spending reduction"));
                body.add(UIComponents.label(money(Math.ceil(reduction * 100) / 100), ThemeManager.HEADING, ThemeManager.TEXT));
            }
        }
        card.add(body, BorderLayout.NORTH);
        return card;
    }

    private JPanel companion() throws InvalidAmountException {
        String status = savings.getSavingsStatus();
        String expression = status.equals("On Track") ? "goal-achieved" : status;
        JPanel card = UIComponents.card(new BorderLayout(12, 4), ThemeManager.companionBackground());
        card.add(MascotManager.getMascot(expression, 56), BorderLayout.WEST);
        JPanel text = vertical();
        text.add(UIComponents.heading("Mr. Wise · Savings companion"));
        text.add(message(savings.getSavingsTip(), Math.max(2, (int) Math.ceil(savings.getSavingsTip().length() / 68.0))));
        card.add(text, BorderLayout.CENTER);
        return card;
    }

    private void saveGoal() {
        try {
            String input = goalInput.getText().trim();
            if (!input.matches("[0-9]+(\\.[0-9]{1,2})?")) throw new InvalidAmountException("Enter a non-negative amount with up to two decimal places.");
            double goal = Double.parseDouble(input);
            if (!Double.isFinite(goal) || goal > 1000000000000.0) throw new InvalidAmountException("Enter an amount up to RM1 trillion.");
            updateGoal(goal);
        } catch (InvalidAmountException | NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Savings goal", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void updateGoal(double goal) {
        try {
            settings.setSavingsGoal(goal);
            refresh();
            if (onChanged != null) onChanged.run();
        } catch (InvalidAmountException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Savings goal", JOptionPane.ERROR_MESSAGE);
        }
    }

    private JPanel vertical() {
        JPanel p = UIComponents.panel(null);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        return p;
    }
    private void gap(JPanel p, int h) { p.add(Box.createVerticalStrut(h)); }
    private JLabel white(String text, Font font) { return UIComponents.label(text, font, Color.WHITE); }
    private String money(double value) { return Double.isFinite(value) ? String.format(Locale.ROOT, "RM%,.2f", value) : "N/A"; }
    private JTextArea message(String value) {
        return message(value, Math.max(1, (int) Math.ceil(value.length() / 36.0)));
    }
    private JTextArea message(String value, int rows) {
        JTextArea text = new JTextArea(value, rows, 24);
        text.setFont(ThemeManager.BODY);
        text.setForeground(ThemeManager.MUTED);
        text.setEditable(false);
        text.setOpaque(false);
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        text.setAlignmentX(Component.LEFT_ALIGNMENT);
        return text;
    }

    private static class ScrollContent extends JPanel implements Scrollable {
        ScrollContent() { super(new BorderLayout()); setOpaque(false); }
        public Dimension getPreferredScrollableViewportSize() { return new Dimension(900, 700); }
        public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 18; }
        public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return Math.max(18, r.height - 18); }
        public boolean getScrollableTracksViewportWidth() { return true; }
        public boolean getScrollableTracksViewportHeight() { return false; }
    }
}
