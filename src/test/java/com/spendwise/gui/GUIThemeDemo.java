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
 * Runs the real Dashboard with temporary data for testing in NetBeans.
 * @author 24231510-sketch
 */
public class GUIThemeDemo {
    private final TransactionManager transactions = new TransactionManager();
    private final FinancialSettings settings = new FinancialSettings();
    private final BudgetManager budgets = new BudgetManager(transactions, settings);
    private final String[] pages = {"Overview", "Transactions", "Budgets", "Savings",
        "Purchase Advisor", "Reports", "Settings"};
    private JFrame frame;
    private DashboardPage dashboard;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new GUIThemeDemo().show());
    }

    private void show() {
        addSampleData();
        frame = new JFrame("SpendWise | Dashboard Test (sample data)");
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.setSize(1200, 820);
        frame.setMinimumSize(new Dimension(980, 620));
        dashboard = new DashboardPage(transactions, budgets, settings);
        rebuild();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    private void rebuild() {
        JPanel root = new JPanel(new BorderLayout());
        SidebarPanel sidebar = new SidebarPanel(pages, "Overview", e -> {
            if (!e.getActionCommand().equals("Overview")) {
                JOptionPane.showMessageDialog(frame, e.getActionCommand()
                        + " will be connected during integration.", "Dashboard test", JOptionPane.INFORMATION_MESSAGE);
            }
            dashboard.refresh();
            rebuild();
        }, e -> {
            ThemeManager.setDarkMode(!ThemeManager.isDarkMode());
            dashboard.refresh();
            rebuild();
        });
        root.add(sidebar, BorderLayout.WEST);
        root.add(dashboard, BorderLayout.CENTER);
        frame.setContentPane(root);
        frame.revalidate();
        frame.repaint();
    }

    // No files are loaded or written by this test.
    private void addSampleData() {
        LocalDate today = LocalDate.now();
        YearMonth month = YearMonth.from(today);
        try {
            transactions.addTransaction("INCOME", today, "Allowance", 1200, "Sample income");
            // Scale sample expenses to the day of the month to avoid an artificial day-one spike.
            double fraction = today.getDayOfMonth() / (double) today.lengthOfMonth();
            String[] categories = {"Food", "Transport", "Shopping", "Entertainment", "Others"};
            double[] amounts = {220, 110, 135, 55, 30};
            for (int i = 0; i < categories.length; i++) {
                double amount = Math.round(amounts[i] * fraction * 100) / 100.0;
                transactions.addTransaction("EXPENSE", today, categories[i], amount, "Sample expense");
            }
            settings.setEmergencyReserve(100);
            settings.setSavingsGoal(300);
            budgets.setBudget(BudgetManager.TOTAL, month, 800);
            budgets.setBudget("Food", month, 275);
            budgets.setBudget("Transport", month, 180);
            budgets.setBudget("Shopping", month, 125);
            budgets.setBudget("Entertainment", month, 100);
        } catch (Exception ex) {
            throw new IllegalStateException("Cannot create sample data", ex);
        }
    }
}
