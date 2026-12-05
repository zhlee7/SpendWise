/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Main.java to edit this template
 */
package com.spendwise;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Scanner;
import com.spendwise.budget.BudgetManager;
/**
 *Tests budget, savings and settings console integration
 * @author ziaho
 */

public class ConsoleFinancialTest {

    private static int passed;

    public static void main(String[] args) throws Exception {

        // Protect actual application data
        if (args.length != 1 || !args[0].equals("--isolated-test") || Files.exists(Path.of("data"))) {
            throw new IllegalStateException("Run this test in a fresh isolated directory.");
        }

        AppContext context = new AppContext();

        YearMonth month = YearMonth.now();
        LocalDate previous = month.minusMonths(1).atDay(1);

        // Prepare current and historical transactions
        context.transactions.addTransaction("INCOME", LocalDate.now(), "Allowance", 800, "Test income");
        context.transactions.addTransaction("EXPENSE", LocalDate.now(), "Food", 80, "Current spending");
        context.transactions.addTransaction("EXPENSE", previous, "Food", 60, "Previous spending");
        context.transactions.addTransaction("EXPENSE", previous, "Transport", 40, "Previous transport");

        context.store.save(context.transactions);

        double originalBalance = context.transactions.getBalance();

        ConsoleMenu menu = new ConsoleMenu(context);

        // Test cancelling smart allocation
        run(menu, "10", "4", "", "300", "", "", "", "", "", "n", "0", "9");

        check("Cancelled allocation leaves budgets unchanged", context.budgets.getBudgetCount() == 0);

        // Test applying recommended budgets
        run(menu, "10", "4", "", "300", "", "", "", "", "", "y", "0", "9");

        checkAmount("Recommended food budget", 180, context.budgets.getBudget("Food", month).getAmount());
        checkAmount("Recommended transport budget", 120, context.budgets.getBudget("Transport", month).getAmount());
        checkAmount("Total monthly budget", 300, context.budgets.getBudget(BudgetManager.TOTAL, month).getAmount());

        // Test editing, removing and viewing budgets
        run(menu, "10", "2", "", "2", "200", "y", "3", "", "4", "y", "1", "", "0", "9");

        checkAmount("Updated food budget", 200, context.budgets.getBudget("Food", month).getAmount());
        check("Food rollover enabled", context.budgets.getBudget("Food", month).isRollover());
        check("Shopping budget removed", context.budgets.getBudget("Shopping", month) == null);

        checkAmount("Shared food spending", 80, context.budgets.getSpentAmount("Food", month));
        checkAmount("Remaining food budget", 120, context.budgets.getRemainingBudget("Food", month));
        checkAmount("Allocation excess", 20, context.budgets.getAllocationExcess(month));

        // Test savings goal, progress and tips
        run(menu, "11", "2", "250", "1", "4", "0", "9");

        checkAmount("Savings goal updated", 250, context.settings.getSavingsGoal());

        // Test clearing the savings goal
        run(menu, "11", "3", "y", "0", "9");

        checkAmount("Savings goal cleared", 0, context.settings.getSavingsGoal());

        // Test updating financial settings
        run(menu, "12", "2", "100", "3", "300", "4", "75", "5", "y", "1", "0", "9");

        checkAmount("Emergency reserve", 100, context.settings.getEmergencyReserve());
        checkAmount("Settings savings goal", 300, context.settings.getSavingsGoal());
        checkAmount("Warning threshold", 75, context.settings.getBudgetWarningPercentage());
        check("Include simulated purchase", context.settings.getIncludeInAverage());

        // Test invalid financial settings
        run(menu, "12", "4", "101", "9");

        checkAmount("Invalid threshold rejected", 75, context.settings.getBudgetWarningPercentage());

        // Budget and savings planning should not change the transaction balance
        checkAmount("Planning does not change balance", originalBalance, context.transactions.getBalance());

        // Simulate reopening the application
        AppContext restored = new AppContext();

        checkAmount("Restored food budget", 200, restored.budgets.getBudget("Food", month).getAmount());
        check("Restored rollover preference", restored.budgets.getBudget("Food", month).isRollover());
        check("Removed budget stays removed", restored.budgets.getBudget("Shopping", month) == null);

        checkAmount("Restored reserve", 100, restored.settings.getEmergencyReserve());
        checkAmount("Restored savings goal", 300, restored.settings.getSavingsGoal());
        checkAmount("Restored threshold", 75, restored.settings.getBudgetWarningPercentage());
        check("Restored purchase preference", restored.settings.getIncludeInAverage());
        checkAmount("Restored balance", originalBalance, restored.transactions.getBalance());

        System.out.println("\nALL " + passed + " CHECKS PASSED!");
    }

    // Supply simulated console input
    private static void run(ConsoleMenu menu, String... lines) throws Exception {

        try (Scanner sc = new Scanner(String.join("\n", lines) + "\n")) {
            menu.run(sc);
        }
    }

    // Check whether a condition is true
    private static void check(String name, boolean condition) {

        if (!condition) {
            throw new AssertionError(name);
        }

        passed++;

        System.out.println("[PASS] " + name);
    }

    // Compare expected and actual amounts
    private static void checkAmount(String name, double expected, double actual) {

        check(name + " (expected " + expected + ", actual " + actual + ")", Math.abs(expected - actual) < 0.0001);
    }
}

