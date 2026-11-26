/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 */

package com.spendwise;

import java.time.LocalDate;
import java.time.YearMonth;
import com.spendwise.transaction.Transaction;
import com.spendwise.transaction.TransactionManager;
import com.spendwise.exception.InvalidTransactionException;
/**
 *
 * @author ziaho
 */
public class SpendWise {

    public static void main(String[] args) {
        
        TransactionManager manager =
                new TransactionManager();

        try {

            // Test adding income
            manager.addTransaction(
                "INCOME",
                LocalDate.now(),
                "Allowance",
                800.00,
                "Monthly allowance"
            );

            // Test adding expenses
            manager.addTransaction(
                "EXPENSE",
                LocalDate.now(),
                "Food",
                12.00,
                "Lunch at UM"
            );

            manager.addTransaction(
                "EXPENSE",
                LocalDate.now(),
                "Transport",
                15.00,
                "Grab ride"
            );

            // Display all transactions
            System.out.println("===== TRANSACTIONS =====");

            Transaction[] records =
                    manager.getTransactions();

            for (int i = 0; i < records.length; i++) {
                System.out.println(records[i]);
            }

            // Display financial summary
            System.out.println("\n===== SUMMARY =====");

            System.out.printf(
                "Total Income: RM%.2f%n",
                manager.getTotalIncome()
            );

            System.out.printf(
                "Total Expenses: RM%.2f%n",
                manager.getTotalExpenses()
            );

            System.out.printf(
                "Balance: RM%.2f%n",
                manager.getBalance()
            );

            System.out.println(
                "Number of transactions: "
                + manager.getTransactionCount()
            );

            // Test category calculation
            System.out.printf(
                "Monthly Food Expenses: RM%.2f%n",
                manager.getTotalExpensesByCategory(
                    "Food", YearMonth.now()
                )
            );

            // Test editing
            manager.editTransaction(
                2,
                "EXPENSE",
                LocalDate.now(),
                "Food",
                20.00,
                "Lunch and drink"
            );

            System.out.printf(
                "%nBalance after editing: RM%.2f%n",
                manager.getBalance()
            );

            // Test deleting
            manager.deleteTransaction(3);

            System.out.printf(
                "Balance after deleting: RM%.2f%n",
                manager.getBalance()
            );

            // Test custom exception
            manager.addTransaction(
                "EXPENSE",
                LocalDate.now(),
                "Food",
                -50,
                "Invalid expense"
            );

        } catch (InvalidTransactionException e) {

            System.out.println(
                "Error: " + e.getMessage()
            );
        }
    }
}
