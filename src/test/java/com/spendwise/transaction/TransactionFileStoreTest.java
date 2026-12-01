/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Main.java to edit this template
 */
package com.spendwise.transaction;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import com.spendwise.exception.InvalidTransactionException;
/**
 *test transaction file saving and loading
 * @author ziaho
 */
public class TransactionFileStoreTest {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) throws IOException, InvalidTransactionException {

        // Prevent accidental testing in the actual project folder
        if (args.length != 1 || !args[0].equals("--isolated-test") || Files.exists(Path.of("data"))) {
            throw new IllegalStateException("Run this test in a fresh isolated directory.");
        }

        TransactionFileStore store = new TransactionFileStore();
        LocalDate today = LocalDate.now();
        Path filePath = Path.of("data", "transactions.txt");

        System.out.println("========== TRANSACTION FILE STORE TEST ==========");

        // Test loading when no file exists
        System.out.println("\n--- Loading when no saved file exists ---");

        TransactionManager manager = store.load();

        checkCount("Load empty transaction manager", 0, manager.getTransactionCount());

        // Prepare sample transactions
        System.out.println("\n--- Preparing sample transactions ---");

        manager.addTransaction("INCOME", today, "Allowance", 800.00, "Monthly allowance");
        manager.addTransaction("EXPENSE", today, "Food", 12.00, "");
        manager.addTransaction("EXPENSE", today, "Transport", 15.00, "Grab ride");

        displayTransactions(manager);

        System.out.printf("Original balance: RM%.2f%n", manager.getBalance());

        // Delete the latest transaction before saving
        System.out.println("\n--- Deleting transaction ID 3 ---");

        manager.deleteTransaction(3);

        displayTransactions(manager);

        System.out.printf("Balance after deleting: RM%.2f%n", manager.getBalance());

        // Save transaction records
        System.out.println("\n--- Saving transactions ---");

        store.save(manager);

        System.out.println("File location: " + filePath.toAbsolutePath());

        check("Transaction file created", Files.exists(filePath));

        // Display actual file contents
        System.out.println("\n--- Saved text file contents ---");

        System.out.println(Files.readString(filePath));

        // Load transactions into a new manager
        System.out.println("\n--- Loading saved transactions ---");

        TransactionManager loadedManager = store.load();

        displayTransactions(loadedManager);

        // Verify saved data
        System.out.println("\n--- Verifying restored financial data ---");

        checkCount("Transaction count restored", 2, loadedManager.getTransactionCount());
        checkAmount("Income restored", 800.00, loadedManager.getTotalIncome());
        checkAmount("Expenses restored", 12.00, loadedManager.getTotalExpenses());
        checkAmount("Balance restored", 788.00, loadedManager.getBalance());

        // Verify transaction information
        System.out.println("\n--- Verifying restored transaction information ---");

        Transaction transaction = loadedManager.findTransactionById(2);

        System.out.println("Restored transaction: " + transaction);

        check("Transaction ID restored", transaction != null && transaction.getId() == 2);
        check("Transaction category restored", transaction != null && transaction.getCategory().equals("Food"));
        check("Transaction date restored", transaction != null && transaction.getDate().equals(today));
        check("Empty description restored", transaction != null && transaction.getDescription().isEmpty());

        // Verify deleted transaction remains deleted
        System.out.println("\n--- Checking deleted transaction ID 3 ---");

        Transaction deletedTransaction = loadedManager.findTransactionById(3);

        System.out.println("Search result: " + (deletedTransaction == null ? "Transaction not found" : deletedTransaction.toString()));

        check("Deleted transaction not restored", deletedTransaction == null);

        // Verify next ID is preserved
        System.out.println("\n--- Adding new transaction after loading ---");

        Transaction newTransaction = loadedManager.addTransaction("EXPENSE", today, "Food", 10.00, "Dinner");

        System.out.println("New transaction: " + newTransaction);

        checkCount("Next transaction ID preserved", 4, newTransaction.getId());

        // Save and load again
        System.out.println("\n--- Saving updated transactions ---");

        store.save(loadedManager);

        System.out.println("Updated text file contents:");
        System.out.println(Files.readString(filePath));

        System.out.println("\n--- Loading updated transactions ---");

        TransactionManager finalManager = store.load();

        displayTransactions(finalManager);

        checkCount("Updated transaction count restored", 3, finalManager.getTransactionCount());
        checkAmount("Updated balance restored", 778.00, finalManager.getBalance());

        // Test corrupted file handling
        System.out.println("\n--- Testing corrupted transaction file ---");

        Files.writeString(filePath, "INVALID_HEADER");

        System.out.println("Corrupted file contents:");
        System.out.println(Files.readString(filePath));

        try {
            store.load();
            check("Reject corrupted transaction file", false);
        } catch (IOException e) {
            check("Reject corrupted transaction file", true);
            System.out.println("Exception message: " + e.getMessage());
        }

        showTestSummary();
    }

    // Display all transaction records
    private static void displayTransactions(TransactionManager manager) {

        Transaction[] records = manager.getTransactions();

        if (records.length == 0) {
            System.out.println("No transactions found.");
            return;
        }

        for (int i = 0; i < records.length; i++) {
            System.out.println(records[i]);
        }
    }

    // Check whether a condition is true
    private static void check(String testName, boolean condition) {

        if (condition) {
            passed++;
            System.out.println("[PASS] " + testName);
        } else {
            failed++;
            System.out.println("[FAIL] " + testName);
        }
    }

    // Compare expected and actual monetary amounts
    private static void checkAmount(String testName, double expected, double actual) {

        if (Math.abs(expected - actual) < 0.0001) {
            passed++;
            System.out.printf("[PASS] %s: RM%.2f%n", testName, actual);
        } else {
            failed++;
            System.out.printf("[FAIL] %s: Expected RM%.2f, Actual RM%.2f%n", testName, expected, actual);
        }
    }

    // Compare expected and actual integer values
    private static void checkCount(String testName, int expected, int actual) {

        if (expected == actual) {
            passed++;
            System.out.println("[PASS] " + testName + ": " + actual);
        } else {
            failed++;
            System.out.println("[FAIL] " + testName + ": Expected " + expected + ", Actual " + actual);
        }
    }

    // Display final testing summary
    private static void showTestSummary() {

        System.out.println("\n========== TEST SUMMARY ==========");
        System.out.println("Total checks: " + (passed + failed));
        System.out.println("Passed: " + passed);
        System.out.println("Failed: " + failed);

        if (failed == 0) {
            System.out.println("ALL TESTS PASSED!");
        } else {
            throw new AssertionError("SOME TESTS FAILED!");
        }
    }
}
