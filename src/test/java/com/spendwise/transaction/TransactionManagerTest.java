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

    /**
     * @param args the command line arguments
     */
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

        System.out.println("\n===== BASIC TRANSACTION TEST =====");

        // Test empty transaction manager
        check("Initial transaction count", manager.getTransactionCount() == 0);
        checkAmount("Initial balance", 0.00, manager.getBalance());

        //test adding income
        manager.addTransaction("INCOME", today, "Allowance", 800.00, "Monthly allowance");

        checkAmount("Total income", 800.00, manager.getTotalIncome());
        checkAmount("Balance after income", 800.00, manager.getBalance());

        //test adding expenses
        manager.addTransaction("EXPENSE", today, "Food", 12.00, "Lunch at UM");
        manager.addTransaction("EXPENSE", today, "Transport", 15.00, "Grab ride");

        checkAmount("Total expenses", 27.00, manager.getTotalExpenses());
        checkAmount("Balance after expenses", 773.00, manager.getBalance());
        check("Transaction count", manager.getTransactionCount() == 3);
        check("Transaction array length", manager.getTransactions().length == 3);
    }
    
    // Test searching, editing and deleting transactions
    private static void testCRUD() throws InvalidTransactionException {

        TransactionManager manager = new TransactionManager();
        LocalDate today = LocalDate.now();

        System.out.println("\n===== CRUD OPERATION TEST =====");

        //Prepare sample transactions
        manager.addTransaction("INCOME", today, "Allowance", 800.00, "Monthly allowance");
        manager.addTransaction("EXPENSE", today, "Food", 12.00, "Lunch");
        manager.addTransaction("EXPENSE", today, "Transport", 15.00, "Grab ride");

        //Test searching
        Transaction transaction = manager.findTransactionById(2);

        check("Search existing transaction", transaction != null);
        check("Search correct category", transaction != null && transaction.getCategory().equals("Food"));
        check("Search correct amount", transaction != null && Math.abs(transaction.getAmount() - 12.00) < 0.0001);
        check("Search nonexistent transaction", manager.findTransactionById(999) == null);

        //Test editing
        manager.editTransaction(2, "EXPENSE", today, "Food", 20.00, "Lunch and drink");

        Transaction edited = manager.findTransactionById(2);

        checkAmount("Updated transaction amount", 20.00, edited.getAmount());
        check("Updated description", edited.getDescription().equals("Lunch and drink"));
        checkAmount("Balance after editing", 765.00, manager.getBalance());
        check("Transaction count after editing", manager.getTransactionCount() == 3);
        check("Transaction ID remains unchanged", edited.getId() == 2);

        //test deleting the middle transaction
        manager.deleteTransaction(2);

        check("Deleted transaction cannot be found", manager.findTransactionById(2) == null);
        check("Transaction count after deleting", manager.getTransactionCount() == 2);
        checkAmount("Balance after deleting", 785.00, manager.getBalance());

        //test array shifting
        Transaction[] records = manager.getTransactions();

        check("Remaining transaction shifted correctly", records.length == 2 && records[1].getId() == 3);

        //test unique transaction ID
        Transaction newTransaction = manager.addTransaction("EXPENSE", today, "Food", 10.00, "Dinner");

        check("Deleted ID is not reused", newTransaction.getId() == 4);
        checkAmount("Final balance", 775.00, manager.getBalance());
    }

    // Test monthly and category-specific financial calculations
    private static void testFinancialCalculations() throws InvalidTransactionException {

        TransactionManager manager = new TransactionManager();

        LocalDate today = LocalDate.now();
        YearMonth currentMonth = YearMonth.from(today);
        YearMonth previousMonth = currentMonth.minusMonths(1);

        System.out.println("\n===== FINANCIAL CALCULATION TEST =====");

        // Current month transactions
        manager.addTransaction("INCOME", today, "Allowance", 800.00, "Monthly allowance");
        manager.addTransaction("EXPENSE", today, "Food", 12.00, "Lunch");
        manager.addTransaction("EXPENSE", today, "Transport", 15.00, "Grab ride");

        // Previous month transactions
        manager.addTransaction("INCOME", previousMonth.atDay(1), "Allowance", 300.00, "Previous allowance");
        manager.addTransaction("EXPENSE", previousMonth.atDay(5), "Food", 40.00, "Previous food expenses");

        // Test current month calculations
        checkAmount("Current monthly income", 800.00, manager.getMonthlyIncome(currentMonth));
        checkAmount("Current monthly expenses", 27.00, manager.getMonthlyExpenses(currentMonth));
        checkAmount("Current food expenses", 12.00, manager.getTotalExpensesByCategory("Food", currentMonth));
        checkAmount("Current transport expenses", 15.00, manager.getTotalExpensesByCategory("Transport", currentMonth));

        // Test previous month calculations
        checkAmount("Previous monthly income", 300.00, manager.getMonthlyIncome(previousMonth));
        checkAmount("Previous monthly expenses", 40.00, manager.getMonthlyExpenses(previousMonth));
        checkAmount("Previous food expenses", 40.00, manager.getTotalExpensesByCategory("Food", previousMonth));

        // Test overall financial calculations
        checkAmount("Overall income", 1100.00, manager.getTotalIncome());
        checkAmount("Overall expenses", 67.00, manager.getTotalExpenses());
        checkAmount("Overall balance", 1033.00, manager.getBalance());

        // Test average daily spending
        double expectedAverage = 27.00 / today.getDayOfMonth();

        checkAmount("Average daily spending", expectedAverage, manager.getAverageDailySpending());
    }
    
    // Test invalid inputs and custom exceptions
    private static void testValidation() throws InvalidTransactionException {

        TransactionManager manager = new TransactionManager();
        LocalDate today = LocalDate.now();

        System.out.println("\n===== INPUT VALIDATION TEST =====");

        // prepare a valid transaction
        manager.addTransaction("INCOME", today, "Allowance", 800.00, "Monthly allowance");

        // Test negative amount
        try {
            manager.addTransaction("EXPENSE", today, "Food", -50.00, "Invalid expense");
            check("Reject negative amount", false);
        } catch (InvalidTransactionException e) {
            check("Reject negative amount", true);
        }

        // Test zero amount
        try {
            manager.addTransaction("EXPENSE", today, "Food", 0.00, "Invalid expense");
            check("Reject zero amount", false);
        } catch (InvalidTransactionException e) {
            check("Reject zero amount", true);
        }

        // Test NaN amount
        try {
            manager.addTransaction("EXPENSE", today, "Food", Double.NaN, "Invalid expense");
            check("Reject NaN amount", false);
        } catch (InvalidTransactionException e) {
            check("Reject NaN amount", true);
        }

        // Test infinite amount
        try {
            manager.addTransaction("EXPENSE", today, "Food", Double.POSITIVE_INFINITY, "Invalid expense");
            check("Reject infinite amount", false);
        } catch (InvalidTransactionException e) {
            check("Reject infinite amount", true);
        }

        // Test future date
        try {
            manager.addTransaction("EXPENSE", today.plusDays(1), "Food", 20.00, "Future expense");
            check("Reject future date", false);
        } catch (InvalidTransactionException e) {
            check("Reject future date", true);
        }

        // Test invalid category
        try {
            manager.addTransaction("EXPENSE", today, "Invalid Category", 20.00, "Test");
            check("Reject invalid category", false);
        } catch (InvalidTransactionException e) {
            check("Reject invalid category", true);
        }

        // Test invalid description
        try {
            manager.addTransaction("EXPENSE", today, "Food", 20.00, "Lunch | Dinner");
            check("Reject invalid description", false);
        } catch (InvalidTransactionException e) {
            check("Reject invalid description", true);
        }

        // Test deleting nonexistent transaction
        try {
            manager.deleteTransaction(999);
            check("Reject nonexistent transaction deletion", false);
        } catch (InvalidTransactionException e) {
            check("Reject nonexistent transaction deletion", true);
        }

        // Test editing with invalid amount
        try {
            manager.editTransaction(1, "INCOME", today, "Allowance", -100.00, "Invalid income");
            check("Reject invalid transaction editing", false);
        } catch (InvalidTransactionException e) {
            check("Reject invalid transaction editing", true);
        }

        // Verify that invalid operations did not affect existing data
        check("Original transaction count preserved", manager.getTransactionCount() == 1);
        checkAmount("Original balance preserved", 800.00, manager.getBalance());
        check("Original description preserved", manager.findTransactionById(1).getDescription().equals("Monthly allowance"));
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

        boolean condition = Math.abs(expected - actual) < 0.0001;

        check(testName, condition);

        if (!condition) {
            System.out.println("Expected: " + expected + ", Actual: " + actual);
        }
    }

    // Display the final testing summary
    private static void showTestSummary() {

        System.out.println("\n===== TEST SUMMARY =====");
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
