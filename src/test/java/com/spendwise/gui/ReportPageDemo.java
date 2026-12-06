package com.spendwise.gui;

import com.spendwise.transaction.TransactionManager;
import com.spendwise.exception.InvalidTransactionException;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.time.LocalDate;
import java.time.YearMonth;
import javax.swing.*;

/**
 * @author eeling
 */
public class ReportPageDemo {

    private final TransactionManager transactions =
            new TransactionManager();

    private JFrame frame;

    private ReportPage reportPage;

    public static void main(String[] args) {

        SwingUtilities.invokeLater(
                () -> new ReportPageDemo().show());
    }

    private void show() {

        addSampleData();

        frame = new JFrame(
                "SpendWise | Member B Report Test");

        frame.setDefaultCloseOperation(
                JFrame.DISPOSE_ON_CLOSE);

        frame.setSize(1240, 820);

        frame.setMinimumSize(
                new Dimension(980, 620));

        reportPage = new ReportPage(transactions);

        rebuild();

        frame.setLocationRelativeTo(null);

        frame.setVisible(true);
    }

    // Rebuild using the shared sidebar and theme
    private void rebuild() {

        JPanel root = new JPanel(new BorderLayout());

        String[] pages = {"Reports"};

        SidebarPanel sidebar = new SidebarPanel(
                pages,
                "Reports",

                // Refresh report page
                e -> reportPage.refresh(),

                // Switch light/dark mode
                e -> {

                    ThemeManager.setDarkMode(
                            !ThemeManager.isDarkMode());

                    rebuild();
                });

        reportPage.refresh();

        root.add(sidebar, BorderLayout.WEST);

        root.add(reportPage, BorderLayout.CENTER);

        frame.setContentPane(root);

        frame.revalidate();

        frame.repaint();
    }

    // Sample transactions for testing only
    private void addSampleData() {

        LocalDate today = LocalDate.now();

        YearMonth current = YearMonth.from(today);

        YearMonth previous = current.minusMonths(1);

        try {

            transactions.addTransaction(
                    "INCOME", today,
                    "Allowance", 1500,
                    "Sample monthly allowance");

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

            // Previous month
            transactions.addTransaction(
                    "INCOME", previous.atDay(1),
                    "Allowance", 1200,
                    "Previous allowance");

            transactions.addTransaction(
                    "EXPENSE", previous.atDay(2),
                    "Food", 220,
                    "Previous food expenses");

            transactions.addTransaction(
                    "EXPENSE", previous.atDay(3),
                    "Transport", 110,
                    "Previous transportation");

        } catch (InvalidTransactionException ex) {

            throw new IllegalStateException(
                    "Unable to create sample data.", ex);
        }
    }
}