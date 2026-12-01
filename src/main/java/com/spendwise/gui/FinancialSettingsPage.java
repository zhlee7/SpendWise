/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.spendwise.gui;

import com.spendwise.budget.FinancialSettings;
import com.spendwise.exception.InvalidAmountException;
import com.spendwise.exception.InvalidBudgetException;
import java.awt.*;
import java.util.Locale;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/**
 * Manage shared financial preferences without changing transactions.
 * @author 24231510-sketch
 */
public class FinancialSettingsPage extends JPanel {
    private final FinancialSettings settings;
    private final Runnable onChanged;
    private final Runnable onThemeChanged;
    private JTextField reserveInput, goalInput, warningInput;
    private JCheckBox includePurchase;
    private JLabel feedback;
    private JScrollPane scroll;

    public FinancialSettingsPage(FinancialSettings settings, Runnable onChanged) {
        this(settings, onChanged, null);
    }

    public FinancialSettingsPage(FinancialSettings settings, Runnable onChanged, Runnable onThemeChanged) {
        super(new BorderLayout());
        this.settings = settings;
        this.onChanged = onChanged;
        this.onThemeChanged = onThemeChanged;
        refresh();
    }

    // Rebuild using the current saved values and shared theme.
    public void refresh() {
        int position = scroll == null ? 0 : scroll.getVerticalScrollBar().getValue();
        removeAll();
        JPanel content = vertical();
        content.setBorder(new EmptyBorder(18, 22, 20, 22));
        content.add(UIComponents.caption("SPENDWISE  /  PREFERENCES"));
        content.add(UIComponents.label("Make SpendWise yours.", ThemeManager.TITLE, ThemeManager.TEXT));
        content.add(UIComponents.caption("Choose the financial rules that guide your forecasts and alerts."));
        gap(content, 14);
        JPanel hero = UIComponents.oceanCard(new BorderLayout(12, 8));
        JPanel intro = vertical();
        intro.add(UIComponents.label("YOUR FINANCIAL SAFETY NET", ThemeManager.SMALL, Color.WHITE));
        intro.add(UIComponents.label(money(settings.getEmergencyReserve()), ThemeManager.HERO_NUMBER, Color.WHITE));
        intro.add(UIComponents.label("Protected emergency reserve", ThemeManager.BODY, Color.WHITE));
        hero.add(intro, BorderLayout.CENTER);
        hero.add(MascotManager.getMascot("save", 56), BorderLayout.EAST);
        content.add(hero);
        gap(content, 12);
        JPanel row = UIComponents.panel(new GridLayout(1, 2, 12, 0));
        JPanel protection = UIComponents.card(new BorderLayout());
        JPanel p = vertical();
        p.add(UIComponents.heading("Financial protection"));
        gap(p, 12);
        reserveInput = field(p, "Emergency reserve (RM)", settings.getEmergencyReserve(),
                "Keep this amount protected when SpendWise calculates your spending limit and money runway.");
        gap(p, 12);
        goalInput = field(p, "Monthly savings goal (RM)", settings.getSavingsGoal(),
                "A planning target above your reserve. Enter 0 to clear the goal.");
        protection.add(p, BorderLayout.NORTH);
        row.add(protection);
        JPanel behaviour = UIComponents.card(new BorderLayout());
        JPanel b = vertical();
        b.add(UIComponents.heading("Alerts & purchase forecast"));
        gap(b, 12);
        warningInput = field(b, "Budget warning threshold (%)", settings.getBudgetWarningPercentage(),
                "Show Near Limit when spending reaches this percentage. Valid range: 1 to 100.");
        gap(b, 12);
        includePurchase = new JCheckBox("Include simulated purchase in daily average", settings.getIncludeInAverage());
        includePurchase.setOpaque(false);
        includePurchase.setFont(ThemeManager.BODY);
        includePurchase.setForeground(ThemeManager.TEXT);
        includePurchase.setAlignmentX(Component.LEFT_ALIGNMENT);
        b.add(includePurchase);
        b.add(note("Off: deduct the purchase once from the balance. On: also reflect it in the estimated spending rate. Neither option records a transaction."));
        behaviour.add(b, BorderLayout.NORTH);
        row.add(behaviour);
        content.add(row);
        gap(content, 12);
        JPanel appearance = UIComponents.card(new BorderLayout(12, 6));
        JPanel a = vertical();
        a.add(UIComponents.heading("Appearance"));
        a.add(UIComponents.caption(ThemeManager.isDarkMode() ? "Deep Ocean · Dark Mode" : "Ocean Frost · Light Mode"));
        a.add(note("Use the same crystal theme across all SpendWise pages."));
        appearance.add(a, BorderLayout.CENTER);
        if (onThemeChanged != null) {
            JButton theme = UIComponents.button(ThemeManager.isDarkMode() ? "Switch to Light" : "Switch to Dark");
            theme.addActionListener(e -> {
                ThemeManager.setDarkMode(!ThemeManager.isDarkMode());
                onThemeChanged.run();
            });
            JPanel action = UIComponents.panel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
            action.add(theme);
            appearance.add(action, BorderLayout.EAST);
        }
        content.add(appearance);
        gap(content, 12);
        JPanel actions = UIComponents.card(new BorderLayout(10, 8));
        JPanel buttons = UIComponents.panel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        JButton save = UIComponents.button("Save settings");
        save.addActionListener(e -> saveSettings());
        JButton reset = UIComponents.button("Discard changes");
        reset.addActionListener(e -> refresh());
        buttons.add(save);
        buttons.add(reset);
        actions.add(buttons, BorderLayout.WEST);
        feedback = UIComponents.caption("Changes apply to the current session. File saving is handled by the main application.");
        actions.add(feedback, BorderLayout.SOUTH);
        content.add(actions);
        JPanel top = UIComponents.panel(new BorderLayout());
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

    // Validate every input before updating any shared settings.
    private void saveSettings() {
        try {
            double reserve = amount(reserveInput, "Emergency reserve");
            double goal = amount(goalInput, "Savings goal");
            double warning = amount(warningInput, "Budget warning threshold");
            if (warning < 1 || warning > 100) {
                throw new InvalidBudgetException("Budget warning threshold must be between 1 and 100.");
            }
            settings.setEmergencyReserve(reserve);
            settings.setSavingsGoal(goal);
            settings.setBudgetWarningPercentage(warning);
            settings.setIncludeInAverage(includePurchase.isSelected());
            if (onChanged != null) onChanged.run();
            refresh();
            feedback.setText("Settings applied. Your financial forecasts and budget alerts are updated.");
            feedback.setForeground(ThemeManager.SUCCESS);
        } catch (InvalidAmountException | InvalidBudgetException ex) {
            feedback.setText(ex.getMessage());
            feedback.setForeground(ThemeManager.DANGER_TEXT);
        }
    }

    private double amount(JTextField field, String label) throws InvalidAmountException {
        String text = field.getText().trim();
        if (!text.matches("[0-9]+(\\.[0-9]{1,2})?")) {
            throw new InvalidAmountException(label + ": enter a non-negative number with up to two decimal places.");
        }
        double value = Double.parseDouble(text);
        if (!Double.isFinite(value) || value > 1000000000000.0) {
            throw new InvalidAmountException(label + ": enter a number up to 1 trillion.");
        }
        return value;
    }

    private JTextField field(JPanel parent, String label, double value, String description) {
        JLabel name = UIComponents.label(label, ThemeManager.BODY, ThemeManager.TEXT);
        parent.add(name);
        gap(parent, 4);
        JTextField input = UIComponents.input(String.format(Locale.ROOT, "%.2f", value), 12);
        input.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        input.setAlignmentX(Component.LEFT_ALIGNMENT);
        name.setLabelFor(input);
        parent.add(input);
        gap(parent, 4);
        parent.add(note(description));
        return input;
    }
    private JTextArea note(String text) {
        JTextArea area = new JTextArea(text, Math.max(2, (int)Math.ceil(text.length() / 55.0)), 24);
        area.setEditable(false);
        area.setOpaque(false);
        area.setFocusable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(ThemeManager.SMALL);
        area.setForeground(ThemeManager.MUTED);
        area.setAlignmentX(Component.LEFT_ALIGNMENT);
        return area;
    }
    private JPanel vertical() {
        JPanel panel = UIComponents.panel(null);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        return panel;
    }
    private void gap(JPanel panel, int height) { panel.add(Box.createVerticalStrut(height)); }
    private String money(double amount) { return String.format(Locale.ROOT, "RM%,.2f", amount); }
}
