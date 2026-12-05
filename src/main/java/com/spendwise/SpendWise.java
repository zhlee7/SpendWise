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
        // Acquire the lock BEFORE loading or preparing any application data.
        try (ApplicationLock lock = ApplicationLock.tryAcquire()) {
            if (lock == null) {
                System.out.println("SpendWise is already running in this working directory. Close it before starting another instance.");
                return;
            }

            AppContext context;
            try {
                context = new AppContext();
            } catch (IOException e) {
                System.out.println("Unable to initialize SpendWise. Storage error: " + e.getMessage());
                return;
            } catch (InvalidBudgetException e) {
                System.out.println("Unable to initialize SpendWise. Budget error: " + e.getMessage());
                return;
            }

            try (Scanner sc = new Scanner(System.in)) {
                ConsoleMenu menu = new ConsoleMenu(context);
                menu.run(sc);
            } catch (IOException e) {
                System.out.println("Unable to save all pending financial changes.");
                System.out.println("Storage error: " + e.getMessage());
                System.out.println("Warning: Unsaved changes may be lost.");
            }
        } catch (IOException e) {
            System.out.println("Unable to acquire or release the SpendWise application lock: " + e.getMessage());
        }
    }
}
