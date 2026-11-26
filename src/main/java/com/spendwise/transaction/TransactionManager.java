/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.spendwise.transaction;

import java.time.LocalDate;
import java.time.YearMonth;
import com.spendwise.exception.InvalidTransactionException;

/**
 * Manages income and expense transactions using plain arrays.
 * @author ziaho
 */
public class TransactionManager {
    
    private final Transaction[] transactions =
            new Transaction[1000];
    
    private int transactionCount = 0;
    private int nextId = 1;
    
    private final String[] expenseCategories = {
        "Food",
        "Transport",
        "Shopping",
        "Entertainment",
        "Others"
    };
    
    private final String[] incomeCategories = {
        "Allowance",
        "Salary",
        "Scholarship",
        "Gift",
        "Others"
    };
    
    // Creates a transaction after validating its information.
    private Transaction createTransaction(
            int id,
            String type,
            LocalDate date,
            String category,
            double amount,
            String description)
            throws InvalidTransactionException {
        
        // Validate amount
        if(!Double.isFinite(amount) || amount <= 0){
            throw new InvalidTransactionException("Amount must be greater than zero.");
        }
        
        // Validate date
        if(date == null || date.isAfter(LocalDate.now())){
            throw new InvalidTransactionException("Transaction date is invalid.");
        }
        
        // Validate transaction type
        if(!"INCOME".equalsIgnoreCase(type) 
                && !"EXPENSE".equalsIgnoreCase(type)){
            throw new InvalidTransactionException("Invalid transaction type.");
        }
        
        // Select the appropriate categories
        String[] categories;
        
        if ("INCOME".equalsIgnoreCase(type)){
            categories = incomeCategories;
        }else{
            categories = expenseCategories;
        }
        
        // Validate category
        String validCategory = null;
        
        for (int i = 0; i < categories.length; i++){
            
            if (categories[i].equalsIgnoreCase(category)){
                validCategory = categories[i];
                break;
            }
        }
        
        if (validCategory == null){
            throw new InvalidTransactionException("Invalid transaction category.");
        }
        
        // Prevent invalid text file formatting
        if (description == null
                || description.contains("|")
                || description.contains("\n")
                || description.contains("\r")){
            
            throw new InvalidTransactionException("Invalid transaction description.");
        }
        
        // Create appropriate subclass
        if ("INCOME". equalsIgnoreCase(type)){
            
            return new Income(
            id, date, validCategory,
            amount, description);
            
        }else{
            
            return new Expense(
            id, date, validCategory,
            amount, description);
        }
    }
    
    // CREATE: Add a new transaction.
    public Transaction addTransaction(
            String type,
            LocalDate date,
            String category,
            double amount,
            String description)
            throws InvalidTransactionException{
                
        if(transactionCount >= transactions.length){
            throw new InvalidTransactionException("Transaction storage is full.");
        }
                
        Transaction transaction = createTransaction(
            nextId, type, date, category,
                amount, description
        );

        transactions[transactionCount] = transaction;

        transactionCount++;
        nextId++;

        return transaction;
    }
            
    // READ: Find a transaction by its ID.
    public Transaction findTransactionById(int id) {

        for (int i = 0; i < transactionCount; i++) {

            if (transactions[i].getId() == id) {
                return transactions[i];
            }
        }

        return null;
    }

    // READ: Return all active transactions.
    public Transaction[] getTransactions() {

        Transaction[] result =
                new Transaction[transactionCount];

        for (int i = 0; i < transactionCount; i++) {
            result[i] = transactions[i];
        }

        return result;
    }

    // Returns the number of stored transactions.
    public int getTransactionCount() {
        return transactionCount;
    }

    // UPDATE: Edit an existing transaction.
    public void editTransaction(
            int id,
            String type,
            LocalDate date,
            String category,
            double amount,
            String description)
            throws InvalidTransactionException {

        for (int i = 0; i < transactionCount; i++) {

            if (transactions[i].getId() == id) {

                transactions[i] = createTransaction(
                    id, type, date, category,
                    amount, description
                );

                return;
            }
        }

        throw new InvalidTransactionException("Transaction ID not found.");
    }

    // DELETE: Remove a transaction from the array.
    public void deleteTransaction(int id)
            throws InvalidTransactionException {

        for (int i = 0; i < transactionCount; i++) {

            if (transactions[i].getId() == id) {

                // Shift remaining elements to the left
                for (int j = i;
                         j < transactionCount - 1;
                         j++) {

                    transactions[j] = transactions[j + 1];
                }

                transactionCount--;

                // Clear the unused array element
                transactions[transactionCount] = null;

                return;
            }
        }

        throw new InvalidTransactionException("Transaction ID not found.");
    }

    // Calculate total income from all transactions.
    public double getTotalIncome() {

        double total = 0;

        for (int i = 0; i < transactionCount; i++) {

            if (transactions[i] instanceof Income) {
                total += transactions[i].getAmount();
            }
        }

        return total;
    }

    // Calculate total expenses from all transactions.
    public double getTotalExpenses() {

        double total = 0;

        for (int i = 0; i < transactionCount; i++) {

            if (transactions[i] instanceof Expense) {
                total += transactions[i].getAmount();
            }
        }

        return total;
    }

    // Calculate the recorded balance using polymorphism.
    public double getBalance() {

        double balance = 0;

        for (int i = 0; i < transactionCount; i++) {
            balance += transactions[i].getSignedAmount();
        }

        return balance;
    }

    // Calculate income for a selected month.
    public double getMonthlyIncome(YearMonth month) {

        double total = 0;

        for (int i = 0; i < transactionCount; i++) {

            Transaction t = transactions[i];

            if (t instanceof Income
                    && YearMonth.from(t.getDate())
                                .equals(month)) {

                total += t.getAmount();
            }
        }

        return total;
    }

    // Calculate expenses for a selected month.
    public double getMonthlyExpenses(YearMonth month) {

        double total = 0;

        for (int i = 0; i < transactionCount; i++) {

            Transaction t = transactions[i];

            if (t instanceof Expense
                    && YearMonth.from(t.getDate())
                                .equals(month)) {

                total += t.getAmount();
            }
        }

        return total;
    }

    // Calculate category expenses for a selected month.
    public double getTotalExpensesByCategory(
            String category, YearMonth month) {

        double total = 0;

        for (int i = 0; i < transactionCount; i++) {

            Transaction t = transactions[i];

            if (t instanceof Expense
                    && t.getCategory().equalsIgnoreCase(category)
                    && YearMonth.from(t.getDate())
                                .equals(month)) {

                total += t.getAmount();
            }
        }

        return total;
    }

    // Calculate average daily expenses for the current month.
    public double getAverageDailySpending() {

        LocalDate today = LocalDate.now();

        double monthlyExpenses =
                getMonthlyExpenses(YearMonth.from(today));

        int elapsedDays = today.getDayOfMonth();

        return monthlyExpenses / elapsedDays;
    }

    // Return available expense categories.
    public String[] getExpenseCategories() {
        return expenseCategories.clone();
    }

    // Return available income categories.
    public String[] getIncomeCategories() {
        return incomeCategories.clone();
    }

    // Used by TransactionFileStore.
    int getNextId() {
        return nextId;
    }

    // Restore saved transactions without changing their IDs.
    void restoreTransaction(
            int id,
            String type,
            LocalDate date,
            String category,
            double amount,
            String description)
            throws InvalidTransactionException {

        if (id <= 0
                || findTransactionById(id) != null
                || transactionCount >= transactions.length) {

            throw new InvalidTransactionException("Invalid saved transaction.");
        }

        Transaction transaction = createTransaction(
            id, type, date, category,
            amount, description
        );

        transactions[transactionCount] = transaction;
        transactionCount++;

        nextId = Math.max(nextId, id + 1);
    }

    // Restore the next available transaction ID.
    void restoreNextId(int savedNextId)
            throws InvalidTransactionException {

        if (savedNextId < nextId) {

            throw new InvalidTransactionException("Invalid saved transaction ID.");
        }

        nextId = savedNextId;
    }
    
}
