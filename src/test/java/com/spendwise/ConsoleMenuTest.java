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
/**
 *Tests console integration with the shared backend
 * @author ziaho
 */
public class ConsoleMenuTest {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) throws Exception {

        // Protect actual application data
        if (args.length != 1 || !args[0].equals("--isolated-test") || Files.exists(Path.of("data"))) {
            throw new IllegalStateException("Run this test in a fresh isolated directory.");
        }

        System.out.println("===== CONSOLE INTEGRATION TEST =====");

        AppContext context = new AppContext();

        LocalDate today = LocalDate.now();
        YearMonth month = YearMonth.from(today);

        // Prepare a shared budget
        context.budgets.setBudget("Food", month, 200.00);

        // Prepare simulated console input
        String input = String.join("\n",
                "1",
                today.toString(),
                "1",
                "800",
                "Monthly allowance",
                "2",
                today.toString(),
                "1",
                "80",
                "Food spending",
                "7",
                "8",
                month.toString(),
                "9"
        ) + "\n";

        // Run the console using the shared context
        ConsoleMenu menu = new ConsoleMenu(context);

        try (Scanner sc = new Scanner(input)) {
            menu.run(sc);
        }

        System.out.println("\n--- Checking shared backend ---");

        check("Two transactions recorded", context.transactions.getTransactionCount() == 2);

        checkAmount("Total income", 800.00, context.transactions.getTotalIncome());
        checkAmount("Total expenses", 80.00, context.transactions.getTotalExpenses());
        checkAmount("Transaction balance", 720.00, context.transactions.getBalance());

        checkAmount("Shared food budget spending", 80.00, context.budgets.getSpentAmount("Food", month));
        checkAmount("Shared food budget remaining", 120.00, context.budgets.getRemainingBudget("Food", month));

        checkAmount("Shared survival predictor balance", 720.00, context.predictor.getBalance());

        System.out.println("\n--- Checking transaction persistence ---");

        check("Transaction file exists", Files.exists(Path.of("data", "transactions.txt")));

        // Create a new context to simulate restarting the application
        AppContext reloaded = new AppContext();

        check("Two transactions restored", reloaded.transactions.getTransactionCount() == 2);
        checkAmount("Restored transaction balance", 720.00, reloaded.transactions.getBalance());
        checkAmount("Restored predictor balance", 720.00, reloaded.predictor.getBalance());

        showTestSummary();
    }

    // Check whether a condition is true
    private static void check(String name, boolean condition) {

        if (condition) {
            passed++;
            System.out.println("[PASS] " + name);
        } else {
            failed++;
            System.out.println("[FAIL] " + name);
        }
    }

    // Compare expected and actual financial amounts
    private static void checkAmount(String name, double expected, double actual) {

        if (Math.abs(expected - actual) < 0.0001) {
            passed++;
            System.out.printf("[PASS] %s: RM%.2f%n", name, actual);
        } else {
            failed++;
            System.out.printf("[FAIL] %s: Expected RM%.2f, Actual RM%.2f%n", name, expected, actual);
        }
    }

    // Display final testing summary
    private static void showTestSummary() {

        System.out.println("\n===== TEST SUMMARY =====");
        System.out.println("Total checks: " + (passed + failed));
        System.out.println("Passed: " + passed);
        System.out.println("Failed: " + failed);

        if (failed == 0) {
            System.out.println("ALL TESTS PASSED!");
        } else {
            throw new AssertionError("CONSOLE INTEGRATION TEST FAILED!");
        }
    }
}
