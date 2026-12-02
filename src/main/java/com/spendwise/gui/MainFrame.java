/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.spendwise.gui;

import com.spendwise.AppContext;
import java.awt.BorderLayout;
import java.awt.Dimension;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
/**
 * @author ziaho
 */
public class MainFrame extends JFrame{
    
    private final AppContext context;
    private final String[] pages = {"Overview", "Transactions", "Budgets", "Savings", "Purchase Advisor", "Reports", "Settings"};
    private final DashboardPage dashboardPage;
    private final TransactionPage transactionPage;
    private final JPanel content = new JPanel(new BorderLayout());

    private SidebarPanel sidebar;
    private String selectedPage = "Overview";

    public MainFrame(AppContext context) {
        super("SpendWise");

        this.context = context;

        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(1240, 820);
        setMinimumSize(new Dimension(980, 620));

        // Initialize pages using the shared backend
        dashboardPage = new DashboardPage(context.transactions, context.budgets, context.settings);
        transactionPage = new TransactionPage(context.transactions, this::onTransactionsChanged);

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

    // Display the selected page
    private void showPage(String page) {
        selectedPage = page;

        sidebar.setSelectedPage(page);
        content.removeAll();

        switch (page) {
            case "Overview":
                dashboardPage.refresh();
                content.add(dashboardPage, BorderLayout.CENTER);
                break;

            case "Transactions":
                transactionPage.refresh();
                content.add(transactionPage, BorderLayout.CENTER);
                break;

            default:
                content.add(createPlaceholder(page), BorderLayout.CENTER);
                break;
        }

        revalidate();
        repaint();
    }

    // Temporary placeholder for pages not yet connected
    private JPanel createPlaceholder(String page) {
        JPanel panel = UIComponents.pageBackground(new BorderLayout());

        panel.setBorder(new EmptyBorder(20, 20, 20, 20));
        panel.add(UIComponents.label(page, ThemeManager.TITLE, ThemeManager.TEXT), BorderLayout.NORTH);

        JLabel message = UIComponents.caption("This page will be connected in the next Phase 3 steps.");
        message.setHorizontalAlignment(SwingConstants.CENTER);

        panel.add(message, BorderLayout.CENTER);

        return panel;
    }

    // Called after adding, editing or deleting a transaction
    private void onTransactionsChanged() {
        // The next visit to Overview refreshes it using the same manager.
        System.out.printf("Records: %d | Balance: RM%.2f%n", context.transactions.getTransactionCount(), context.transactions.getBalance());
    }

    // Switch between Ocean Frost and Deep Ocean
    private void toggleTheme() {
        ThemeManager.setDarkMode(!ThemeManager.isDarkMode());

        rebuildWindow();
    }
}
