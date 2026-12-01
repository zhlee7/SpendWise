/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Main.java to edit this template
 */
package com.spendwise.transaction;

import java.time.LocalDate;
import com.spendwise.exception.InvalidTransactionException;
import java.time.YearMonth;

/**
 * Tests the transaction management functionality
 * @author ziaho
 */
public class TransactionManagerTest {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) throws InvalidTransactionException {
        testBasicTransactions();
        testCRUD();
        testFinancialCalculations();
        testValidation();
        showTestSummary();
        
    }

    // Test adding income and expenses
    private static void testBasicTransactions() throws InvalidTransactionException {

        TransactionManager manager = new TransactionManager();
        LocalDate today = LocalDate.now();

        System.out.println("\n========== BASIC TRANSACTION TEST ==========");

        // Test empty transaction manager
        System.out.println("\n--- Initial transaction manager ---");

        checkCount("Initial transaction count", 0, manager.getTransactionCount());
        checkAmount("Initial balance", 0.00, manager.getBalance());

        // Test adding income
        System.out.println("\n--- Adding income ---");

        manager.addTransaction("INCOME", today, "Allowance", 800.00, "Monthly allowance");

        displayTransactions(manager);

        checkAmount("Total income", 800.00, manager.getTotalIncome());
        checkAmount("Balance after income", 800.00, manager.getBalance());

        // Test adding expenses
        System.out.println("\n--- Adding expenses ---");

        manager.addTransaction("EXPENSE", today, "Food", 12.00, "Lunch at UM");
        manager.addTransaction("EXPENSE", today, "Transport", 15.00, "Grab ride");

        displayTransactions(manager);

        checkAmount("Total expenses", 27.00, manager.getTotalExpenses());
        checkAmount("Balance after expenses", 773.00, manager.getBalance());
        checkCount("Transaction count", 3, manager.getTransactionCount());
        checkCount("Transaction array length", 3, manager.getTransactions().length);
    }

    // Test searching, editing and deleting transactions
    private static void testCRUD() throws InvalidTransactionException {

        TransactionManager manager = new TransactionManager();
        LocalDate today = LocalDate.now();

        System.out.println("\n========== CRUD OPERATION TEST ==========");

        // Prepare sample transactions
        manager.addTransaction("INCOME", today, "Allowance", 800.00, "Monthly allowance");
        manager.addTransaction("EXPENSE", today, "Food", 12.00, "Lunch");
        manager.addTransaction("EXPENSE", today, "Transport", 15.00, "Grab ride");

        System.out.println("\n--- Original transactions ---");
        displayTransactions(manager);

        System.out.printf("Original balance: RM%.2f%n", manager.getBalance());

        // Test searching
        System.out.println("\n--- Searching transaction ID 2 ---");

        Transaction transaction = manager.findTransactionById(2);

        System.out.println("Search result: " + transaction);

        check("Search existing transaction", transaction != null);
        check("Search correct category", transaction != null && transaction.getCategory().equals("Food"));
        check("Search correct amount", transaction != null && Math.abs(transaction.getAmount() - 12.00) < 0.0001);

        System.out.println("\n--- Searching nonexistent transaction ID 999 ---");

        Transaction missing = manager.findTransactionById(999);

        System.out.println("Search result: " + (missing == null ? "Transaction not found" : missing.toString()));

        check("Search nonexistent transaction", missing == null);

        // Test editing
        System.out.println("\n--- Editing transaction ID 2 ---");

        System.out.println("Before editing: " + manager.findTransactionById(2));

        manager.editTransaction(2, "EXPENSE", today, "Food", 20.00, "Lunch and drink");

        Transaction edited = manager.findTransactionById(2);

        System.out.println("After editing: " + edited);

        checkAmount("Updated transaction amount", 20.00, edited.getAmount());
        checkText("Updated description", "Lunch and drink", edited.getDescription());
        checkAmount("Balance after editing", 765.00, manager.getBalance());
        checkCount("Transaction count after editing", 3, manager.getTransactionCount());
        checkCount("Transaction ID remains unchanged", 2, edited.getId());

        // Test deleting
        System.out.println("\n--- Deleting transaction ID 2 ---");

        System.out.println("Transaction to delete: " + manager.findTransactionById(2));

        manager.deleteTransaction(2);

        System.out.println("\nRemaining transactions:");
        displayTransactions(manager);

        check("Deleted transaction cannot be found", manager.findTransactionById(2) == null);
        checkCount("Transaction count after deleting", 2, manager.getTransactionCount());
        checkAmount("Balance after deleting", 785.00, manager.getBalance());

        // Test array shifting
        System.out.println("\n--- Array shifting ---");

        Transaction[] records = manager.getTransactions();

        for (int i = 0; i < records.length; i++) {
            System.out.println("Array index " + i + ": Transaction ID " + records[i].getId());
        }

        check("Remaining transaction shifted correctly", records.length == 2 && records[1].getId() == 3);

        // Test unique transaction ID
        System.out.println("\n--- Adding a new transaction after deletion ---");

        Transaction newTransaction = manager.addTransaction("EXPENSE", today, "Food", 10.00, "Dinner");

        System.out.println("New transaction: " + newTransaction);

        checkCount("Deleted ID is not reused", 4, newTransaction.getId());
        checkAmount("Final balance", 775.00, manager.getBalance());

        System.out.println("\n--- Final transaction records ---");
        displayTransactions(manager);
    }

    // Test monthly and category-specific financial calculations
    private static void testFinancialCalculations() throws InvalidTransactionException {

        TransactionManager manager = new TransactionManager();

        LocalDate today = LocalDate.now();
        YearMonth currentMonth = YearMonth.from(today);
        YearMonth previousMonth = currentMonth.minusMonths(1);

        System.out.println("\n========== FINANCIAL CALCULATION TEST ==========");

        // Current month transactions
        manager.addTransaction("INCOME", today, "Allowance", 800.00, "Monthly allowance");
        manager.addTransaction("EXPENSE", today, "Food", 12.00, "Lunch");
        manager.addTransaction("EXPENSE", today, "Transport", 15.00, "Grab ride");

        // Previous month transactions
        manager.addTransaction("INCOME", previousMonth.atDay(1), "Allowance", 300.00, "Previous allowance");
        manager.addTransaction("EXPENSE", previousMonth.atDay(5), "Food", 40.00, "Previous food expenses");

        // Display sample transactions
        System.out.println("\n--- All transaction records ---");
        displayTransactions(manager);

        // Test current month calculations
        System.out.println("\n--- Current month summary: " + currentMonth + " ---");

        checkAmount("Current monthly income", 800.00, manager.getMonthlyIncome(currentMonth));
        checkAmount("Current monthly expenses", 27.00, manager.getMonthlyExpenses(currentMonth));
        checkAmount("Current food expenses", 12.00, manager.getTotalExpensesByCategory("Food", currentMonth));
        checkAmount("Current transport expenses", 15.00, manager.getTotalExpensesByCategory("Transport", currentMonth));

        // Test previous month calculations
        System.out.println("\n--- Previous month summary: " + previousMonth + " ---");

        checkAmount("Previous monthly income", 300.00, manager.getMonthlyIncome(previousMonth));
        checkAmount("Previous monthly expenses", 40.00, manager.getMonthlyExpenses(previousMonth));
        checkAmount("Previous food expenses", 40.00, manager.getTotalExpensesByCategory("Food", previousMonth));

        // Test overall financial calculations
        System.out.println("\n--- Overall financial summary ---");

        checkAmount("Overall income", 1100.00, manager.getTotalIncome());
        checkAmount("Overall expenses", 67.00, manager.getTotalExpenses());
        checkAmount("Overall balance", 1033.00, manager.getBalance());

        // Test average daily spending
        System.out.println("\n--- Average daily spending ---");

        double expectedAverage = 27.00 / today.getDayOfMonth();

        System.out.println("Current date: " + today);
        System.out.println("Elapsed days: " + today.getDayOfMonth());
        System.out.printf("Current month expenses: RM%.2f%n", manager.getMonthlyExpenses(currentMonth));

        checkAmount("Average daily spending", expectedAverage, manager.getAverageDailySpending());
    }

    // Test invalid inputs and custom exceptions
    private static void testValidation() throws InvalidTransactionException {

        TransactionManager manager = new TransactionManager();
        LocalDate today = LocalDate.now();

        System.out.println("\n========== INPUT VALIDATION TEST ==========");

        // Prepare a valid transaction
        manager.addTransaction("INCOME", today, "Allowance", 800.00, "Monthly allowance");

        System.out.println("\n--- Original transaction ---");
        displayTransactions(manager);

        // Test negative amount
        System.out.println("\n--- Testing negative amount: RM-50 ---");

        try {
            manager.addTransaction("EXPENSE", today, "Food", -50.00, "Invalid expense");
            check("Reject negative amount", false);
        } catch (InvalidTransactionException e) {
            check("Reject negative amount", true);
            System.out.println("Exception message: " + e.getMessage());
        }

        // Test zero amount
        System.out.println("\n--- Testing zero amount: RM0 ---");

        try {
            manager.addTransaction("EXPENSE", today, "Food", 0.00, "Invalid expense");
            check("Reject zero amount", false);
        } catch (InvalidTransactionException e) {
            check("Reject zero amount", true);
            System.out.println("Exception message: " + e.getMessage());
        }

        // Test NaN amount
        System.out.println("\n--- Testing NaN amount ---");

        try {
            manager.addTransaction("EXPENSE", today, "Food", Double.NaN, "Invalid expense");
            check("Reject NaN amount", false);
        } catch (InvalidTransactionException e) {
            check("Reject NaN amount", true);
            System.out.println("Exception message: " + e.getMessage());
        }

        // Test infinite amount
        System.out.println("\n--- Testing infinite amount ---");

        try {
            manager.addTransaction("EXPENSE", today, "Food", Double.POSITIVE_INFINITY, "Invalid expense");
            check("Reject infinite amount", false);
        } catch (InvalidTransactionException e) {
            check("Reject infinite amount", true);
            System.out.println("Exception message: " + e.getMessage());
        }

        // Test future date
        System.out.println("\n--- Testing future date: " + today.plusDays(1) + " ---");

        try {
            manager.addTransaction("EXPENSE", today.plusDays(1), "Food", 20.00, "Future expense");
            check("Reject future date", false);
        } catch (InvalidTransactionException e) {
            check("Reject future date", true);
            System.out.println("Exception message: " + e.getMessage());
        }

        // Test invalid category
        System.out.println("\n--- Testing invalid category ---");

        try {
            manager.addTransaction("EXPENSE", today, "Invalid Category", 20.00, "Test");
            check("Reject invalid category", false);
        } catch (InvalidTransactionException e) {
            check("Reject invalid category", true);
            System.out.println("Exception message: " + e.getMessage());
        }

        // Test invalid description
        System.out.println("\n--- Testing invalid description: Lunch | Dinner ---");

        try {
            manager.addTransaction("EXPENSE", today, "Food", 20.00, "Lunch | Dinner");
            check("Reject invalid description", false);
        } catch (InvalidTransactionException e) {
            check("Reject invalid description", true);
            System.out.println("Exception message: " + e.getMessage());
        }

        // Test deleting nonexistent transaction
        System.out.println("\n--- Testing deletion of nonexistent ID 999 ---");

        try {
            manager.deleteTransaction(999);
            check("Reject nonexistent transaction deletion", false);
        } catch (InvalidTransactionException e) {
            check("Reject nonexistent transaction deletion", true);
            System.out.println("Exception message: " + e.getMessage());
        }

        // Test editing with invalid amount
        System.out.println("\n--- Testing invalid transaction editing ---");

        try {
            manager.editTransaction(1, "INCOME", today, "Allowance", -100.00, "Invalid income");
            check("Reject invalid transaction editing", false);
        } catch (InvalidTransactionException e) {
            check("Reject invalid transaction editing", true);
            System.out.println("Exception message: " + e.getMessage());
        }

        // Verify original data remains unchanged
        System.out.println("\n--- Transaction records after invalid operations ---");

        displayTransactions(manager);

        checkCount("Original transaction count preserved", 1, manager.getTransactionCount());
        checkAmount("Original balance preserved", 800.00, manager.getBalance());
        checkText("Original description preserved", "Monthly allowance", manager.findTransactionById(1).getDescription());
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

    // Compare expected and actual text values
    private static void checkText(String testName, String expected, String actual) {

        if (expected.equals(actual)) {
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
