/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 */

package com.spendwise;

import java.io.IOException;
import java.util.Scanner;
import com.spendwise.exception.InvalidBudgetException;
/**
 *main entry point for SpendWise
 * @author ziaho
 */
public class SpendWise {

    public static void main(String[] args) {
        AppContext context;

        // Initialize shared application data and backend services
        try {
            context = new AppContext();

        } catch (IOException e) {
            System.out.println("Unable to initialize SpendWise.");
            System.out.println("Storage error: " + e.getMessage());
            return;

        } catch (InvalidBudgetException e) {
            System.out.println("Unable to initialize SpendWise.");
            System.out.println("Budget error: " + e.getMessage());
            return;
        }

        // Start the console interface using the shared backend
        try (Scanner sc = new Scanner(System.in)) {

            ConsoleMenu menu = new ConsoleMenu(context);

            menu.run(sc);

        } catch (IOException e) {
            System.out.println("Unable to save all pending transaction changes.");
            System.out.println("Storage error: " + e.getMessage());
            System.out.println("Warning: Unsaved changes may be lost.");
        }
    }
}
