package com.spendwise.gui;

import com.spendwise.exception.InvalidTransactionException;
import com.spendwise.transaction.TransactionManager;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.time.LocalDate;
import javax.swing.*;

//test window for transaction gui
/**
 * @author ziaho
 */
public class TransactionPageDemo {

    private final TransactionManager transactions = new TransactionManager();
    private final String[] pages = {"Overview", "Transactions", "Budgets", "Savings", "Purchase Advisor", "Reports", "Settings"};
    private JFrame frame;
    private TransactionPage transactionPage;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new TransactionPageDemo().show());
    }

    private void show() {
        addSampleData();
        frame = new JFrame("SpendWise | Transaction GUI Demo (sample data)");
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.setSize(1240, 820);
        frame.setMinimumSize(new Dimension(980, 620));
        transactionPage = new TransactionPage(transactions, this::printSummary);
        rebuild();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
        printSummary();
    }

    private void rebuild() {
        JPanel root = new JPanel(new BorderLayout());
        SidebarPanel sidebar = new SidebarPanel(pages, "Transactions", e -> {
            if ("Transactions".equals(e.getActionCommand())) {
                transactionPage.refresh();
            } else {
                JOptionPane.showMessageDialog(frame, e.getActionCommand() + " will be connected during integration.");
            }
        }, e -> {
            ThemeManager.setDarkMode(!ThemeManager.isDarkMode());
            rebuild();
        });
        root.add(sidebar, BorderLayout.WEST);
        transactionPage.refresh();
        root.add(transactionPage, BorderLayout.CENTER);
        frame.setContentPane(root);
        frame.revalidate();
        frame.repaint();
    }

    // Temporary sample records only. No real transaction files are touched.
    private void addSampleData() {
        LocalDate today = LocalDate.now();
        try {
            transactions.addTransaction("INCOME", today.minusDays(3), "Allowance", 800.00, "Monthly allowance");
            transactions.addTransaction("EXPENSE", today.minusDays(2), "Food", 25.00, "Lunch");
            transactions.addTransaction("EXPENSE", today.minusDays(1), "Transport", 15.00, "Bus fare");
            transactions.addTransaction("EXPENSE", today, "Shopping", 40.00, "Stationery");
        } catch (InvalidTransactionException ex) {
            throw new IllegalStateException("Unable to create sample transactions.", ex);
        }
    }

    private void printSummary() {
        System.out.printf("Records: %d | Income: RM%.2f | Expenses: RM%.2f | Balance: RM%.2f%n", transactions.getTransactionCount(), transactions.getTotalIncome(), transactions.getTotalExpenses(), transactions.getBalance());
    }
}