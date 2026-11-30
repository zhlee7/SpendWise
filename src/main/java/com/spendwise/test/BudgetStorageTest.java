package com.spendwise.test;

import com.spendwise.budget.Budget;
import com.spendwise.budget.BudgetManager;
import com.spendwise.budget.FinancialSettings;
import com.spendwise.transaction.TransactionManager;
import com.spendwise.storage.FileManager;

import com.spendwise.exception.InvalidAmountException;
import com.spendwise.exception.InvalidBudgetException;

import java.time.YearMonth;
import java.io.IOException;

public class BudgetStorageTest {

    public static void main(String[] args) {

        TransactionManager transactions =new TransactionManager();

        FinancialSettings settings =new FinancialSettings();

        try {

            // Create sample financial settings
            settings.setEmergencyReserve(200.00);
            settings.setSavingsGoal(500.00);
            settings.setIncludeInAverage(true);
            settings.setBudgetWarningPercentage(80.00);

            // Create budget manager
            BudgetManager budgets =new BudgetManager(transactions, settings);

            YearMonth month = YearMonth.of(2026, 11);

            // Create sample budget records
            budgets.restoreBudget("Food", month, 300.00, 50.00, true);

            budgets.restoreBudget("Transport", month, 150.00, 0.00, false);

            // Save data
            budgets.prepareCurrentMonth();
            FileManager.saveSettings(settings);
            FileManager.saveBudgets(budgets);

            System.out.println("Data saved successfully!");

            // Load saved data
            
            FinancialSettings loadedSettings = FileManager.loadSettings();
            BudgetManager loadedBudgets = FileManager.loadBudgets(transactions, loadedSettings);
            System.out.println("Last Prepared Month: " + loadedBudgets.getLastPreparedMonth());
            boolean preparedAgain = loadedBudgets.prepareCurrentMonth();
            System.out.println("Prepared again: " + preparedAgain);

            // Display restored settings
            System.out.println("\n===== SETTINGS =====");

            System.out.println("Emergency Reserve: RM"
                    + loadedSettings.getEmergencyReserve());

            System.out.println("Savings Goal: RM"
                    + loadedSettings.getSavingsGoal());

            System.out.println("Include In Average: "
                    + loadedSettings.getIncludeInAverage());

            System.out.println("Warning Percentage: "
                    + loadedSettings.getBudgetWarningPercentage());

            // Display restored budgets
            System.out.println("\n===== BUDGETS =====");

            Budget[] records = loadedBudgets.getBudgets();

            for (int i = 0; i < records.length; i++) {

                Budget b = records[i];

                System.out.println("\nCategory: "
                        + b.getCategory());

                System.out.println("Month: " + b.getMonth());

                System.out.println("Amount: RM"
                        + b.getAmount());

                System.out.println("Carried Amount: RM"
                        + b.getCarriedAmount());

                System.out.println("Total Budget: RM"
                        + b.getTotalBudget());

                System.out.println("Rollover: "
                        + b.isRollover());
            }

        } catch (InvalidAmountException | InvalidBudgetException | IOException e) {

            System.out.println("Error: " + e.getMessage());
        }
    }
}
