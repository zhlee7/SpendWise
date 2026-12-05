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

    private static int passed;
    private static int failed;

    public static void main(String[] args) throws Exception {
        if (args.length != 1 || !args[0].equals("--isolated-test") || Files.exists(Path.of("data"))) {
            throw new IllegalStateException("Run this test in a fresh isolated directory.");
        }
        AppContext context = new AppContext();
        LocalDate today = LocalDate.now();
        YearMonth month = YearMonth.from(today);
        context.budgets.setBudget("Food", month, 200.00);

        String input = String.join("\n", "2", "1", today.toString(), "1", "800", "Monthly allowance", "2", today.toString(), "1", "80", "Food spending", "0", "1", "1", "2", month.toString(), "0", "0") + "\n";
        ConsoleMenu menu = new ConsoleMenu(context);
        try (Scanner sc = new Scanner(input)) {
            menu.run(sc);
        }

        check("Two transactions recorded", context.transactions.getTransactionCount() == 2);
        checkAmount("Total income", 800, context.transactions.getTotalIncome());
        checkAmount("Total expenses", 80, context.transactions.getTotalExpenses());
        checkAmount("Transaction balance", 720, context.transactions.getBalance());
        checkAmount("Shared food budget spending", 80, context.budgets.getSpentAmount("Food", month));
        checkAmount("Shared food budget remaining", 120, context.budgets.getRemainingBudget("Food", month));
        checkAmount("Shared survival predictor balance", 720, context.predictor.getBalance());
        check("Transaction file exists", Files.exists(Path.of("data", "transactions.txt")));
        AppContext reloaded = new AppContext();
        check("Two transactions restored", reloaded.transactions.getTransactionCount() == 2);
        checkAmount("Restored transaction balance", 720, reloaded.transactions.getBalance());
        checkAmount("Restored predictor balance", 720, reloaded.predictor.getBalance());
        System.out.println("\n===== TEST SUMMARY =====");
        System.out.println("Total checks: " + (passed + failed));
        System.out.println("Passed: " + passed);
        System.out.println("Failed: " + failed);
        if (failed != 0) {
            throw new AssertionError("CONSOLE INTEGRATION TEST FAILED!");
        }
        System.out.println("ALL TESTS PASSED!");
    }

    private static void check(String name, boolean condition) {
        if (condition) {
            passed++;
            System.out.println("[PASS] " + name);
        } else {
            failed++;
            System.out.println("[FAIL] " + name);
        }
    }

    private static void checkAmount(String name, double expected, double actual) {
        check(name + " (expected " + expected + ", actual " + actual + ")", Math.abs(expected - actual) < 0.0001);
    }
}
