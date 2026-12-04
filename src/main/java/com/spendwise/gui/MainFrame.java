/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.spendwise.gui;

import com.spendwise.AppContext;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.time.YearMonth;
import javax.swing.*;

/**
 * @author ziaho
 */
public class MainFrame extends JFrame{
    
    private final AppContext context;
    private final String[] pages = {"Overview", "Transactions", "Budgets", "Savings", "Purchase Advisor", "Reports", "Settings"};

    private final DashboardPage dashboardPage;
    private final TransactionPage transactionPage;
    private final BudgetPage budgetPage;
    private final SavingsPage savingsPage;
    private final PurchaseAdvisorPage purchaseAdvisorPage;
    private final MainReportPage mainReportPage;
    private final FinancialSettingsPage settingsPage;

    private final JPanel content = new JPanel(new BorderLayout());

    private SidebarPanel sidebar;
    private String selectedPage = "Overview";

    public MainFrame(AppContext context) {
        super("SpendWise");
        this.context = context;

        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(1240, 820);
        setMinimumSize(new Dimension(980, 620));

        // Initialize all pages using the shared backend
        dashboardPage = new DashboardPage(context.transactions, context.budgets, context.settings);
        transactionPage = new TransactionPage(context.transactions, this::onDataChanged);
        budgetPage = new BudgetPage(context.transactions, context.budgets, this::onDataChanged);
        savingsPage = new SavingsPage(context.transactions, context.settings, this::onDataChanged);
        purchaseAdvisorPage = new PurchaseAdvisorPage(context);
        mainReportPage = new MainReportPage(context.transactions, context.history, true);
        settingsPage = new FinancialSettingsPage(context.settings, this::onDataChanged, this::rebuildWindow);

        dashboardPage.setTransactionNavigator(this::openDashboardTransactions);

        rebuildWindow();
        setLocationRelativeTo(null);
    }

    // Build the main application window
    private void rebuildWindow() {
        JPanel root = new JPanel(new BorderLayout());
        sidebar = new SidebarPanel(pages, selectedPage, e -> showPage(e.getActionCommand()), e -> toggleTheme());

        root.add(sidebar, BorderLayout.WEST);
        root.add(content, BorderLayout.CENTER);
        setContentPane(root);
        showPage(selectedPage);
    }

    // Connect Dashboard chart selections to the existing Transactions page
    private void openDashboardTransactions(YearMonth month, String[] categories) {
        transactionPage.showDashboardExpenses(month, categories);
        displayPage("Transactions", transactionPage);
    }

    // Display and refresh the selected page
    private void showPage(String page) {
        switch (page) {
            case "Overview":
                dashboardPage.refresh();
                displayPage(page, dashboardPage);
                break;

            case "Transactions":
                transactionPage.refresh();
                displayPage(page, transactionPage);
                break;

            case "Budgets":
                budgetPage.refresh();
                displayPage(page, budgetPage);
                break;

            case "Savings":
                savingsPage.refresh();
                displayPage(page, savingsPage);
                break;

            case "Purchase Advisor":
                purchaseAdvisorPage.refresh();
                displayPage(page, purchaseAdvisorPage);
                break;

            case "Reports":
                mainReportPage.refresh();
                displayPage(page, mainReportPage);
                break;

            case "Settings":
                settingsPage.refresh();
                displayPage(page, settingsPage);
                break;

            default:
                throw new IllegalArgumentException("Unknown page: " + page);
        }
    }

    // Display a prepared page and update the sidebar selection
    private void displayPage(String page, JPanel panel) {
        selectedPage = page;
        sidebar.setSelectedPage(page);

        content.removeAll();
        content.add(panel, BorderLayout.CENTER);

        revalidate();
        repaint();
    }

    // Called after successfully changing shared financial data
    private void onDataChanged() {
        // Pages refresh on navigation. General persistence will be added in Phase 3.5.
        System.out.printf("Records: %d | Balance: RM%.2f%n", context.transactions.getTransactionCount(), context.transactions.getBalance());
        System.out.printf("Budgets: %d | Reserve: RM%.2f | Savings goal: RM%.2f | Warning: %.2f%%%n", context.budgets.getBudgetCount(), context.settings.getEmergencyReserve(), context.settings.getSavingsGoal(), context.settings.getBudgetWarningPercentage());
    }

    // Switch between Ocean Frost and Deep Ocean
    private void toggleTheme() {
        ThemeManager.setDarkMode(!ThemeManager.isDarkMode());
        rebuildWindow();
    }
}
