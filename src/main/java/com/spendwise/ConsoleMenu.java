/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.spendwise;

import java.util.Scanner;
import java.util.NoSuchElementException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.io.IOException;
import com.spendwise.transaction.Transaction;
import com.spendwise.transaction.TransactionManager;
import com.spendwise.exception.InvalidTransactionException;
/**
 * Provides a console interface for managing transactions
 * @author ziaho
 */
public class ConsoleMenu {
    private final AppContext context;
    private final TransactionManager manager;
    private boolean transactionsUnsaved;

    public ConsoleMenu(AppContext context) {
        this.context = context;
        this.manager = context.transactions;
    }

    // Display the main menu
    public void run(Scanner sc) throws IOException {

        while (true) {

            System.out.println("\n===== SPENDWISE =====");
            System.out.println("1. Add Income");
            System.out.println("2. Add Expense");
            System.out.println("3. View Transactions");
            System.out.println("4. Search Transaction");
            System.out.println("5. Edit Transaction");
            System.out.println("6. Delete Transaction");
            System.out.println("7. Financial Summary");
            System.out.println("8. Monthly Summary");
            System.out.println("9. Save and Exit");

            if (transactionsUnsaved) {
                System.out.println("Warning: There are unsaved transaction changes.");
            }

            System.out.print("Enter choice: ");

            if (!sc.hasNextLine()) {
                break;
            }

            String choice = sc.nextLine().trim();

            try {
                switch (choice) {
                    case "1":
                        enterTransaction(sc, "INCOME", 0);
                        saveTransactionChange("Income saved.");
                        break;
                    case "2":
                        enterTransaction(sc, "EXPENSE", 0);
                        saveTransactionChange("Expense saved.");
                        break;
                    case "3":
                        viewTransactions();
                        break;
                    case "4":
                        searchTransaction(sc);
                        break;
                    case "5":
                        editTransaction(sc);
                        saveTransactionChange("Transaction saved.");
                        break;
                    case "6":
                        deleteTransaction(sc);
                        saveTransactionChange("Transaction deleted.");
                        break;
                    case "7":
                        showSummary();
                        break;
                    case "8":
                        showMonthlySummary(sc);
                        break;
                    case "9":
                        savePendingTransactions();
                        System.out.println("All transaction changes saved.");
                        System.out.println("Goodbye!");
                        return;
                    default:
                        System.out.println("Invalid choice.");
                }

            } catch (InvalidTransactionException e) {
                System.out.println("Error: " + e.getMessage());

            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid number.");

            } catch (DateTimeParseException e) {
                System.out.println("Invalid date or month format.");

            } catch (IOException e) {
                System.out.println("Saving failed: " + e.getMessage());
                System.out.println("Changes are retained in memory.");
                System.out.println("Fix the storage problem and save again before exiting.");

            } catch (NoSuchElementException e) {
                System.out.println("\nInput ended before the operation was completed.");
                break;
            }
        }

        // Retry pending changes if console input ends unexpectedly
        savePendingTransactions();
        System.out.println("\nConsole input ended. All transaction changes saved.");
        System.out.println("Goodbye!");
    }

    // Save transaction changes immediately
    private void saveTransactionChange(String message) throws IOException {

        transactionsUnsaved = true;

        savePendingTransactions();

        System.out.println(message);
    }

    // Retry saving any pending transaction changes
    private void savePendingTransactions() throws IOException {

        if (transactionsUnsaved) {
            context.store.save(manager);
            transactionsUnsaved = false;
        }
    }

    // Add or update transaction information
    private void enterTransaction(Scanner sc, String type, int editId) throws InvalidTransactionException {

        System.out.print("Date (YYYY-MM-DD): ");
        LocalDate date = LocalDate.parse(sc.nextLine().trim());

        String[] categories;

        if (type.equals("INCOME")) {
            categories = manager.getIncomeCategories();
        } else {
            categories = manager.getExpenseCategories();
        }

        System.out.println("\nAvailable categories:");

        for (int i = 0; i < categories.length; i++) {
            System.out.println((i + 1) + ". " + categories[i]);
        }

        System.out.print("Select category: ");
        int categoryChoice = Integer.parseInt(sc.nextLine().trim());

        if (categoryChoice < 1 || categoryChoice > categories.length) {
            throw new InvalidTransactionException("Invalid category selection.");
        }

        String category = categories[categoryChoice - 1];

        System.out.print("Amount (RM): ");
        double amount = Double.parseDouble(sc.nextLine().trim());

        System.out.print("Description: ");
        String description = sc.nextLine();

        if (editId == 0) {
            manager.addTransaction(type, date, category, amount, description);
        } else {
            manager.editTransaction(editId, type, date, category, amount, description);
        }
    }

    // Display all stored transactions
    private void viewTransactions() {

        Transaction[] records = manager.getTransactions();

        if (records.length == 0) {
            System.out.println("No transactions found.");
            return;
        }

        System.out.println("\n===== TRANSACTION HISTORY =====");

        for (int i = 0; i < records.length; i++) {
            System.out.println(records[i]);
        }
    }

    // Search for a transaction using its ID
    private void searchTransaction(Scanner sc) {

        System.out.print("Enter transaction ID: ");
        int id = Integer.parseInt(sc.nextLine().trim());

        Transaction transaction = manager.findTransactionById(id);

        if (transaction == null) {
            System.out.println("Transaction not found.");
        } else {
            System.out.println(transaction);
        }
    }

    // Edit an existing transaction
    private void editTransaction(Scanner sc) throws InvalidTransactionException {

        System.out.print("Enter transaction ID: ");
        int id = Integer.parseInt(sc.nextLine().trim());

        Transaction existing = manager.findTransactionById(id);

        if (existing == null) {
            throw new InvalidTransactionException("Transaction ID not found.");
        }

        System.out.println("Current transaction:");
        System.out.println(existing);

        System.out.println("\nEnter updated information:");

        enterTransaction(sc, existing.getType(), id);
    }

    // Delete an existing transaction
    private void deleteTransaction(Scanner sc) throws InvalidTransactionException {

        System.out.print("Enter transaction ID: ");
        int id = Integer.parseInt(sc.nextLine().trim());

        manager.deleteTransaction(id);
    }

    // Display overall financial information
    private void showSummary() {

        System.out.println("\n===== FINANCIAL SUMMARY =====");

        System.out.printf("Total Income: RM%.2f%n", manager.getTotalIncome());
        System.out.printf("Total Expenses: RM%.2f%n", manager.getTotalExpenses());
        System.out.printf("Remaining Balance: RM%.2f%n", manager.getBalance());
        System.out.println("Total Transactions: " + manager.getTransactionCount());
    }

    // Display financial information for a selected month
    private void showMonthlySummary(Scanner sc) {

        System.out.print("Enter month (YYYY-MM): ");
        YearMonth month = YearMonth.parse(sc.nextLine().trim());

        double income = manager.getMonthlyIncome(month);
        double expenses = manager.getMonthlyExpenses(month);

        System.out.println("\n===== MONTHLY SUMMARY =====");

        System.out.println("Month: " + month);
        System.out.printf("Monthly Income: RM%.2f%n", income);
        System.out.printf("Monthly Expenses: RM%.2f%n", expenses);
        System.out.printf("Monthly Net Cash Flow: RM%.2f%n", income - expenses);

        System.out.println("\nExpenses by category:");

        String[] categories = manager.getExpenseCategories();

        for (int i = 0; i < categories.length; i++) {
            double spent = manager.getTotalExpensesByCategory(categories[i], month);

            System.out.printf("%s: RM%.2f%n", categories[i], spent);
        }
    }
}
