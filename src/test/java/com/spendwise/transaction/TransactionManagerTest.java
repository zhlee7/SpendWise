/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Main.java to edit this template
 */
package com.spendwise.transaction;

import java.time.LocalDate;
import com.spendwise.exception.InvalidTransactionException;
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
