/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Main.java to edit this template
 */
package com.spendwise;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Scanner;
/**
 *Tests final menu navigation, validation, pending saves and the application lock
 * @author ziaho
 */

public class ConsoleNavigationTest {

    private static int passed;

    public static void main(String[] args) throws Exception {
        if (args.length != 1 || !args[0].equals("--isolated-test") || Files.exists(Path.of("data")) || Files.exists(Path.of("config.txt")) || Files.exists(Path.of(".spendwise.lock"))) {
            throw new IllegalStateException("Run this test in a fresh isolated directory.");
        }

        // Verify the application lock without creating a second AppContext.
        try (ApplicationLock lock = ApplicationLock.tryAcquire()) {
            check("First application acquires lock", lock != null);
            try (ApplicationLock second = ApplicationLock.tryAcquire()) {
                check("Second application lock rejected", second == null);
            }
        }
        try (ApplicationLock lock = ApplicationLock.tryAcquire()) {
            check("Lock can be acquired after closing", lock != null);
        }

        AppContext context = new AppContext();
        ConsoleMenu menu = new ConsoleMenu(context);
        LocalDate today = LocalDate.now();
        YearMonth month = YearMonth.now();
        String output = run(menu, false, "2", "1", today.toString(), "1", "800", "Allowance", "2", today.toString(), "1", "80", "Food", "0", "1", "1", "2", "", "0", "0");
        check("Final navigation reaches transactions and overview", output.contains("TRANSACTION MANAGEMENT") && output.contains("FINANCIAL OVERVIEW") && output.contains("MONTHLY SUMMARY"));
        check("Transactions saved through final menu", context.transactions.getTransactionCount() == 2 && context.transactions.getBalance() == 720);

        output = run(menu, false, "2", "6", "2", "n", "3", "0", "0");
        check("Cancelled deletion preserves transaction", output.contains("Deletion cancelled.") && context.transactions.getTransactionCount() == 2);
        output = run(menu, false, "2", "6", "2", "y", "0", "0");
        check("Confirmed deletion removes transaction", output.contains("Transaction deleted.") && context.transactions.getTransactionCount() == 1 && context.transactions.getBalance() == 800);

        output = run(menu, false, "2", "2", today.toString(), "1", "1.234", "2", today.toString(), "1", "20", "Valid expense", "0", "0");
        check("Invalid monetary input stays in transaction menu", output.contains("up to two decimal places") && context.transactions.getTransactionCount() == 2 && context.transactions.getBalance() == 780);
        output = run(menu, false, "9", "4", "101", "4", "75", "0", "0");
        check("Invalid settings input stays in settings menu", output.contains("Error:") && context.settings.getBudgetWarningPercentage() == 75);
        output = run(menu, false, "3", "1", "2026-15", "2", "", "2", "200", "y", "0", "0");
        check("Invalid month stays in budget menu", output.contains("Invalid date or month format") && context.budgets.getBudget("Food", month).getAmount() == 200);
        output = run(menu, false, "5", "1", "0", "6", "0", "7", "0", "8", "1", "0", "2", "0", "0", "0");
        check("Advisor, wishlist, reports and history routes reachable", output.contains("SURVIVAL PREDICTION") && output.contains("PURCHASE ADVISOR") && output.contains("WISHLIST PLANNER") && output.contains("MONTHLY FINANCIAL REPORTS") && output.contains("PURCHASE HISTORY"));
        run(menu, false, "2", "1", today.toString(), "1", "50");
        check("EOF during unfinished transaction makes no change", context.transactions.getBalance() == 780);

        // Block every financial write, then test the failed exit and EOF retry.
        Path data = Path.of("data");
        Path backup = Path.of("data-backup");
        Files.move(data, backup);
        try {
            Files.createFile(data);
            output = run(menu, true, "2", "2", today.toString(), "1", "30", "Pending expense", "0", "3", "2", "", "2", "250", "y", "0", "9", "2", "100", "0", "0", "1", "1", "0");
            check("Failed saves retain all three changes in memory", context.transactions.getBalance() == 750 && context.budgets.getBudget("Food", month).getAmount() == 250 && context.settings.getEmergencyReserve() == 100);
            check("Failed Save and Exit leaves console usable", output.contains("Saving failed") && output.contains("FINANCIAL SUMMARY") && output.contains("Retrying pending saves") && !output.contains("All financial changes saved. Goodbye!"));
        } finally {
            Files.deleteIfExists(data);
            Files.move(backup, data);
        }

        // Block only budgets; other pending files must still be saved.
        Path budgets = data.resolve("budgets.txt");
        Path budgetBackup = data.resolve("budgets-backup.txt");
        Files.move(budgets, budgetBackup);
        try {
            Files.createDirectory(budgets);
            Files.writeString(budgets.resolve("blocker"), "block");
            output = run(menu, true, "0");
            check("Transactions save even when budgets fail", context.store.load().getBalance() == 750);
            check("Settings save even when budgets fail", com.spendwise.storage.FileManager.loadSettings().getEmergencyReserve() == 100);
            check("Failed budget save still prevents successful exit", output.contains("Budgets:") && !output.contains("All financial changes saved. Goodbye!"));
        } finally {
            Files.deleteIfExists(budgets.resolve("blocker"));
            Files.deleteIfExists(budgets);
            Files.move(budgetBackup, budgets);
        }

        // A later successful settings operation retries the pending budget.
        output = run(menu, false, "9", "3", "300", "0", "0");
        check("Later mutation retries pending budget", output.contains("Financial settings saved.") && output.contains("All financial changes saved. Goodbye!"));
        AppContext restored = new AppContext();
        check("All financial changes restored", restored.transactions.getBalance() == 750 && restored.budgets.getBudget("Food", month).getAmount() == 250 && restored.settings.getEmergencyReserve() == 100 && restored.settings.getSavingsGoal() == 300);
        check("Rollover preference remains saved", restored.budgets.getBudget("Food", month).isRollover());
        System.out.println("\nALL " + passed + " CHECKS PASSED!");
    }

    // Capture output and verify whether a final storage exception is expected.
    private static String run(ConsoleMenu menu, boolean expectFailure, String... lines) throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        PrintStream original = System.out;
        boolean failed = false;
        try (Scanner sc = new Scanner(String.join("\n", lines) + "\n"); PrintStream capture = new PrintStream(output)) {
            System.setOut(capture);
            try {
                menu.run(sc);
            } catch (IOException e) {
                failed = true;
                if (!expectFailure) {
                    throw e;
                }
            }
        } finally {
            System.setOut(original);
        }
        if (failed != expectFailure) {
            throw new AssertionError("Unexpected save outcome: " + output);
        }
        return output.toString();
    }

    private static void check(String name, boolean condition) {
        if (!condition) {
            throw new AssertionError(name);
        }
        passed++;
        System.out.println("[PASS] " + name);
    }
}

