/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 */

package com.spendwise;

import java.time.LocalDate;
import java.io.IOException;
import com.spendwise.transaction.TransactionManager;
import com.spendwise.transaction.TransactionFileStore;
import com.spendwise.exception.InvalidTransactionException;

/**
 *
 * @author ziaho
 */
public class SpendWise {

    public static void main(String[] args) {
        
        TransactionFileStore store = new TransactionFileStore();

        try {
            TransactionManager manager = store.load();

            // Add sample data only if no transactions exist.
            if (manager.getTransactionCount() == 0) {

                manager.addTransaction("INCOME", LocalDate.now(), "Allowance", 800, "Monthly allowance");
                manager.addTransaction("EXPENSE", LocalDate.now(), "Food", 12, "Lunch");

                store.save(manager);

                System.out.println("Sample data saved.");
            }

            System.out.println("Number of transactions: " + manager.getTransactionCount());
            System.out.printf("Balance: RM%.2f%n", manager.getBalance());

        } catch (IOException | InvalidTransactionException e) {
            System.out.println(e.getMessage());
        }
    }
}
