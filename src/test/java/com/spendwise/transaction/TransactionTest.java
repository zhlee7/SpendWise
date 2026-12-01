/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Main.java to edit this template
 */
package com.spendwise.transaction;

import java.time.LocalDate;
/**
 *tests inheritance and polymorphism in transaction classes
 * @author ziaho
 */
public class TransactionTest {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {

        LocalDate today = LocalDate.now();

        System.out.println("========== TRANSACTION OOP TEST ==========");

        // Create subclass objects using parent class references
        Transaction income = new Income(1, today, "Allowance", 800.00, "Monthly allowance");
        Transaction expense = new Expense(2, today, "Food", 12.00, "Lunch");

        // Display income object
        System.out.println("\n--- Income object ---");

        displayTransaction(income);

        // Display expense object
        System.out.println("\n--- Expense object ---");

        displayTransaction(expense);

        // Test inheritance
        System.out.println("\n--- Inheritance testing ---");

        System.out.println("Income object class: " + income.getClass().getSimpleName());
        System.out.println("Income parent class: " + income.getClass().getSuperclass().getSimpleName());

        check("Income inherits Transaction", income instanceof Transaction);

        System.out.println("Expense object class: " + expense.getClass().getSimpleName());
        System.out.println("Expense parent class: " + expense.getClass().getSuperclass().getSimpleName());

        check("Expense inherits Transaction", expense instanceof Transaction);

        // Test subclass types
        System.out.println("\n--- Transaction type testing ---");

        checkText("Income transaction type", "INCOME", income.getType());
        checkText("Expense transaction type", "EXPENSE", expense.getType());

        // Test getter methods
        System.out.println("\n--- Getter method testing ---");

        checkCount("Income ID", 1, income.getId());
        checkText("Expense category", "Food", expense.getCategory());
        checkText("Transaction date", today.toString(), income.getDate().toString());
        checkText("Expense description", "Lunch", expense.getDescription());

        // Test polymorphism
        System.out.println("\n--- Polymorphism testing ---");

        checkAmount("Income signed amount", 800.00, income.getSignedAmount());
        checkAmount("Expense signed amount", -12.00, expense.getSignedAmount());

        // Store different subclasses in the same parent class array
        Transaction[] transactions = {income, expense};

        double balance = 0;

        System.out.println("\n--- Transaction array ---");

        for (int i = 0; i < transactions.length; i++) {

            Transaction transaction = transactions[i];

            System.out.println("Array index: " + i);
            System.out.println("Object type: " + transaction.getType());
            System.out.printf("Signed amount: RM%.2f%n", transaction.getSignedAmount());

            balance += transaction.getSignedAmount();

            System.out.printf("Running balance: RM%.2f%n", balance);
        }

        // Verify final balance
        System.out.println("\n--- Polymorphic balance calculation ---");

        System.out.printf("Income: RM%.2f%n", income.getSignedAmount());
        System.out.printf("Expense: RM%.2f%n", expense.getSignedAmount());

        checkAmount("Polymorphic balance calculation", 788.00, balance);

        showTestSummary();
    }

    // Display transaction information
    private static void displayTransaction(Transaction transaction) {

        System.out.println("Transaction ID: " + transaction.getId());
        System.out.println("Date: " + transaction.getDate());
        System.out.println("Type: " + transaction.getType());
        System.out.println("Category: " + transaction.getCategory());
        System.out.printf("Amount: RM%.2f%n", transaction.getAmount());
        System.out.println("Description: " + transaction.getDescription());
        System.out.printf("Signed amount: RM%.2f%n", transaction.getSignedAmount());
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
