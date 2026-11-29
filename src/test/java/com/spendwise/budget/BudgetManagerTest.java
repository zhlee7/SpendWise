/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.spendwise.budget;

import com.spendwise.exception.InvalidAmountException;
import com.spendwise.exception.InvalidBudgetException;
import com.spendwise.exception.InvalidTransactionException;
import com.spendwise.transaction.TransactionManager;
import java.time.LocalDate;
import java.time.YearMonth;

/**
 * @author 24231510-sketch
 */
public class BudgetManagerTest {

    public static void main(String[] args) {
        TransactionManager manager = new TransactionManager();
        FinancialSettings settings = new FinancialSettings();
        BudgetManager budgetManager = new BudgetManager(manager, settings);
        LocalDate today = LocalDate.now();
        YearMonth month = YearMonth.from(today);

        try {
            manager.addTransaction("INCOME", today, "Allowance", 1000, "Allowance");
            manager.addTransaction("EXPENSE", today, "Food", 400, "Meals");
            manager.addTransaction("EXPENSE", today, "Transport", 250, "Travel");
            manager.addTransaction("EXPENSE", today, "Shopping", 180, "Clothes");
            settings.setEmergencyReserve(100);

            budgetManager.setBudget(BudgetManager.TOTAL, month, 800);
            budgetManager.setBudget("Food", month, 500);
            budgetManager.setBudget("Transport", month, 300);

            System.out.println("--- Budget alerts ---");
            System.out.println(budgetManager.getBudgetStatus("Food", month));
            System.out.println(budgetManager.getBudgetAlert("Food", month));
            System.out.println(budgetManager.getBudgetAlert("Shopping", month));
            System.out.println(budgetManager.getBudgetAlert(BudgetManager.TOTAL, month));

            System.out.println("\n--- Allocation and updates ---");
            budgetManager.setBudget("Shopping", month, 200);
            System.out.println(budgetManager.getAllocationWarning(month));
            budgetManager.setBudget("Food", month, 300);
            System.out.println(budgetManager.getBudgetAlert("Food", month));
            budgetManager.setBudget("Food", month, 400);
            System.out.println(budgetManager.getBudgetStatus("Food", month));
            budgetManager.setBudget("Food", month, 500);
            settings.setBudgetWarningPercentage(90);
            System.out.println("After changing threshold to 90%: " + budgetManager.getBudgetStatus("Food", month));

            System.out.println("\n--- Zero budget and balance warning ---");
            budgetManager.setBudget("Shopping", month, 0);
            System.out.println(budgetManager.getBudgetStatus("Shopping", month));
            System.out.println("Zero budget percentage: " + budgetManager.getUsagePercentage("Shopping", month));
            budgetManager.setBudget(BudgetManager.TOTAL, month, 1000);
            System.out.println(budgetManager.getBudgetBalanceWarning(month));

            System.out.println("\n--- Month and storage data ---");
            YearMonth nextMonth = month.plusMonths(1);
            budgetManager.restoreBudget("Food", nextMonth, 500, 80, true);
            System.out.printf("Restored next month budget: RM%.2f%n", budgetManager.getBudget("Food", nextMonth).getTotalBudget());
            System.out.println("Current month food budget: " + budgetManager.getBudget("Food", month).getAmount());
            budgetManager.removeBudget("Shopping", month);
            System.out.println(budgetManager.getBudgetAlert("Shopping", month));
            System.out.println("Budget count: " + budgetManager.getBudgetCount());
            System.out.println("Transaction count: " + manager.getTransactionCount());

            System.out.println("\n--- Invalid inputs ---");
            try {
                budgetManager.setBudget("Food", month, -100);
            } catch (InvalidBudgetException e) {
                System.out.println(e.getMessage());
            }
            try {
                settings.setBudgetWarningPercentage(120);
            } catch (InvalidBudgetException e) {
                System.out.println(e.getMessage());
            }
        } catch (InvalidBudgetException | InvalidTransactionException | InvalidAmountException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }
}
