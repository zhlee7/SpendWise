/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.spendwise.gui;

import com.spendwise.budget.BudgetManager;
import com.spendwise.budget.FinancialSettings;
import com.spendwise.transaction.TransactionManager;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.time.LocalDate;
import java.time.YearMonth;
import javax.swing.*;

/**
 * Test BudgetPage, SavingsPage, FinancialSettingsPage and DashboardPage with shared temporary records.
 * @author 24231510-sketch
 */
public class BudgetPageDemo {
    private final TransactionManager transactions = new TransactionManager();
    private final FinancialSettings settings = new FinancialSettings();
    private final BudgetManager budgets = new BudgetManager(transactions, settings);
    private final String[] pages = {"Overview", "Transactions", "Budgets", "Savings", "Purchase Advisor", "Reports", "Settings"};
    private JFrame frame;
    private DashboardPage dashboard;
    private BudgetPage budgetPage;
    private SavingsPage savingsPage;
    private FinancialSettingsPage settingsPage;
    private String selected = "Overview";

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new BudgetPageDemo().show());
    }

    private void show() {
        addSampleData();
        frame = new JFrame("SpendWise | Member C Test (sample data)");
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.setSize(1240, 820);
        frame.setMinimumSize(new Dimension(980, 620));
        dashboard = new DashboardPage(transactions, budgets, settings);
        budgetPage = new BudgetPage(transactions, budgets, () -> dashboard.refresh());
        savingsPage = new SavingsPage(transactions, settings, () -> dashboard.refresh());
        settingsPage = new FinancialSettingsPage(settings, () -> dashboard.refresh(), this::rebuild);
        rebuild();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    private void rebuild() {
        JPanel root = new JPanel(new BorderLayout());
        SidebarPanel sidebar = new SidebarPanel(pages, selected, e -> {
            String page = e.getActionCommand();
            if (page.equals("Overview") || page.equals("Budgets") || page.equals("Savings") || page.equals("Settings")) {
                selected = page;
                rebuild();
            } else {
                JOptionPane.showMessageDialog(frame, page + " will be connected during integration.");
                rebuild();
            }
        }, e -> {
            ThemeManager.setDarkMode(!ThemeManager.isDarkMode());
            rebuild();
        });
        root.add(sidebar, BorderLayout.WEST);
        if (selected.equals("Budgets")) {
            budgetPage.refresh();
            root.add(budgetPage, BorderLayout.CENTER);
        } else if (selected.equals("Settings")) {
            settingsPage.refresh();
            root.add(settingsPage, BorderLayout.CENTER);
        } else if (selected.equals("Savings")) {
            savingsPage.refresh();
            root.add(savingsPage, BorderLayout.CENTER);
        } else {
            dashboard.refresh();
            root.add(dashboard, BorderLayout.CENTER);
        }
        frame.setContentPane(root);
        frame.revalidate();
        frame.repaint();
    }

    // Sample history enables allocation without touching real files.
    private void addSampleData() {
        LocalDate today = LocalDate.now();
        YearMonth month = YearMonth.from(today);
        YearMonth previous = month.minusMonths(1);
        try {
            String[] categories = {"Food", "Transport", "Shopping", "Entertainment", "Others"};
            double[] previousAmounts = {220, 110, 135, 55, 30};
            double[] limits = {275, 180, 125, 100, 70};
            transactions.addTransaction("INCOME", previous.atDay(1), "Allowance", 550, "Sample previous income");
            for (int i = 0; i < categories.length; i++) {
                transactions.addTransaction("EXPENSE", previous.atEndOfMonth(), categories[i], previousAmounts[i], "Sample previous expense");
            }
            transactions.addTransaction("INCOME", today, "Allowance", 1200, "Sample income");
            double fraction = today.getDayOfMonth() / (double) today.lengthOfMonth();
            for (int i = 0; i < categories.length; i++) {
                double amount = Math.round(previousAmounts[i] * fraction * 100) / 100.0;
                if (amount > 0) transactions.addTransaction("EXPENSE", today, categories[i], amount, "Sample expense");
            }
            settings.setEmergencyReserve(100);
            settings.setSavingsGoal(300);
            budgets.setBudget(BudgetManager.TOTAL, previous, 800);
            for (int i = 0; i < categories.length - 1; i++) budgets.setBudget(categories[i], previous, limits[i]);
            budgets.getBudget("Transport", previous).setRollover(true);
            // Prepare once after loading. The production startup must call this after FileManager loads data.
            budgets.prepareCurrentMonth();
        } catch (Exception ex) { throw new IllegalStateException("Cannot create sample data", ex); }
    }
}
