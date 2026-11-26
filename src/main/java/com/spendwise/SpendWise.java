/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 */

package com.spendwise;

import java.io.IOException;
import com.spendwise.transaction.TransactionManager;
import com.spendwise.transaction.TransactionFileStore;

/**
 *main entry point for SpendWise
 * @author ziaho
 */
public class SpendWise {

    public static void main(String[] args) {
        TransactionFileStore store = new TransactionFileStore();

        try {
            // Load existing transactions
            TransactionManager manager = store.load();

            // Create the console interface
            ConsoleMenu menu = new ConsoleMenu(manager, store);

            // Start the application
            menu.run();

        } catch (IOException e) {
            System.out.println("Unable to load saved transaction data.");
            System.out.println(e.getMessage());
        }
    }
}
