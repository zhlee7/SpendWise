/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Main.java to edit this template
 */
package com.spendwise.gui;

import com.spendwise.AppContext;
import com.spendwise.budget.BudgetManager;
import com.spendwise.purchase.WishlistItem;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.YearMonth;
import javax.swing.*;
/**
 * @author ziaho
 */
public class MainFrameDemo {

    public static void main(String[] args) {
        // Protect actual application data
        if (args.length != 1 || !args[0].equals("--isolated-test") || Files.exists(Path.of("data"))) {
            throw new IllegalStateException("Run this demo in a fresh isolated directory with --isolated-test.");
        }

        try {
            AppContext context = new AppContext();
            LocalDate today = LocalDate.now();

            // Prepare sample transactions
            context.transactions.addTransaction("INCOME", today, "Allowance", 800.00, "Monthly allowance");
            context.transactions.addTransaction("EXPENSE", today, "Food", 80.00, "Food spending");

            // Additional records to test month, category and type filtering
            context.transactions.addTransaction("EXPENSE", today, "Food", 20.00, "Lunch");
            context.transactions.addTransaction("EXPENSE", today, "Transport", 30.00, "Bus fares");
            context.transactions.addTransaction("EXPENSE", today.minusMonths(1), "Food", 40.00, "Previous month food");
            context.transactions.addTransaction("INCOME", today, "Others", 50.00, "Other income");
            context.transactions.addTransaction("EXPENSE", today, "Others", 10.00, "Other expense");

            // Prepare sample budgets
            context.budgets.setBudget(BudgetManager.TOTAL, YearMonth.from(today), 400.00);
            context.budgets.setBudget("Food", YearMonth.from(today), 200.00);

            // Prepare sample financial settings
            context.settings.setEmergencyReserve(100.00);
            context.settings.setSavingsGoal(200.00);

            // Prepare sample wishlist items in memory
            context.wishlist.addItem(new WishlistItem("Headphones", 250.00, 0, 0, today));
            context.wishlist.addItem(new WishlistItem("Laptop", 1800.00, 12, 160.00, today));

            System.out.printf("Records: %d | Balance: RM%.2f%n", context.transactions.getTransactionCount(), context.transactions.getBalance());
            System.out.printf("Wishlist: %d | Purchase history: %d%n", context.wishlist.getItemCount(), context.history.getCount());

            SwingUtilities.invokeLater(() -> {
                ThemeManager.setDarkMode(false);
                MainFrame frame = new MainFrame(context);
                frame.setVisible(true);
            });

        } catch (Exception ex) {
            ex.printStackTrace();
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(null, ex.getMessage(), "SpendWise startup error", JOptionPane.ERROR_MESSAGE));
        }
    }
}
