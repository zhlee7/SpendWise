package com.spendwise.gui;

import com.spendwise.transaction.TransactionManager;
import com.spendwise.history.PurchaseHistoryManager;
import com.spendwise.history.PurchaseRecord;
import com.spendwise.exception.InvalidTransactionException;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.time.LocalDate;

import javax.swing.*;

/**
 * @author eeling
 */
public class MainReportPageDemo {

    private final TransactionManager transactions =
            new TransactionManager();

    private final PurchaseHistoryManager history =
            new PurchaseHistoryManager();

    private JFrame frame;
    private MainReportPage reportsPage;

    public static void main(String[] args) {

        SwingUtilities.invokeLater(
                () -> new MainReportPageDemo().show());
    }

    private void show() {

        addSampleData();

        frame = new JFrame(
                "SpendWise | Member B Reports Test");

        frame.setDefaultCloseOperation(
                JFrame.DISPOSE_ON_CLOSE);

        frame.setSize(1240, 820);

        frame.setMinimumSize(
                new Dimension(980, 620));

        // False prevents saving sample purchase history
        reportsPage = new MainReportPage(
                transactions, history, false);

        rebuild();

        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    private void rebuild() {

        JPanel root = new JPanel(
                new BorderLayout());

        String[] pages = {
            "Overview",
            "Transactions",
            "Budgets",
            "Savings",
            "Purchase Advisor",
            "Reports",
            "Settings"
        };

        SidebarPanel sidebar = new SidebarPanel(
                pages,
                "Reports",

                e -> {

                    if (e.getActionCommand().equals("Reports")) {

                        reportsPage.refresh();

                    } else {

                        JOptionPane.showMessageDialog(
                                frame,
                                "This page will be connected "
                                + "during final integration.");
                    }
                },

                e -> {

                    ThemeManager.setDarkMode(
                            !ThemeManager.isDarkMode());

                    rebuild();
                });

        reportsPage.refresh();

        root.add(sidebar, BorderLayout.WEST);

        root.add(reportsPage, BorderLayout.CENTER);

        frame.setContentPane(root);

        frame.revalidate();
        frame.repaint();
    }

    // Temporary data for testing
    private void addSampleData() {

        LocalDate today = LocalDate.now();

        try {

            transactions.addTransaction(
                    "INCOME", today,
                    "Allowance", 1500,
                    "Sample income");

            transactions.addTransaction(
                    "EXPENSE", today,
                    "Food", 300,
                    "Sample food expenses");

            transactions.addTransaction(
                    "EXPENSE", today,
                    "Transport", 120,
                    "Sample transportation");

            transactions.addTransaction(
                    "EXPENSE", today,
                    "Shopping", 100,
                    "Sample shopping");

            transactions.addTransaction(
                    "EXPENSE", today,
                    "Entertainment", 80,
                    "Sample entertainment");

            transactions.addTransaction(
                    "EXPENSE", today,
                    "Others", 50,
                    "Sample other expenses");

        } catch (InvalidTransactionException ex) {

            throw new IllegalStateException(
                    "Unable to create sample data.", ex);
        }

        history.addRecord(new PurchaseRecord(
                "2026-11-24",
                "Laptop",
                2500.00,
                "Not affordable",
                "Save for 9 months",
                "RM250 per month",
                "Save before purchasing."
        ));

        history.addRecord(new PurchaseRecord(
                "2026-11-25",
                "Headphones",
                150.00,
                "Affordable",
                "Not required",
                "Not recommended",
                "Pay using cash."
        ));

        history.addRecord(new PurchaseRecord(
                "2026-11-26",
                "Tablet",
                1800.00,
                "Not affordable",
                "Save for 6 months",
                "RM150 per month",
                "Save first."
        ));
    }
}