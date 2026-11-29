/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.spendwise.budget;

import com.spendwise.survival.SurvivalPredictor;
import com.spendwise.transaction.TransactionManager;
import java.time.LocalDate;
import java.time.YearMonth;

/**
 * @author 24231510-sketch
 */
public class FinancialTipsTest {

    public static void main(String[] args) throws Exception {
        LocalDate today = LocalDate.now();
        YearMonth month = YearMonth.from(today);
        TransactionManager manager = new TransactionManager();
        FinancialSettings settings = new FinancialSettings();
        BudgetManager budgets = new BudgetManager(manager, settings);
        SurvivalPredictor predictor = new SurvivalPredictor(manager);
        SavingsGoalProgress savings = new SavingsGoalProgress(predictor, settings);
        FinancialTips tips = new FinancialTips(manager, budgets, predictor, settings);

        // Missing goal and missing spending data
        check(savings.getSavingsStatus().equals("Not Set"), "No goal");
        settings.setSavingsGoal(300);
        check(Double.isNaN(savings.getProgressPercentage()), "No spending data");
        printTips("No spending data", tips.getTips());

        // Average spending is RM10 per day, regardless of the test date
        double spent = today.getDayOfMonth() * 10.0;
        int days = predictor.getDaysRemaining();
        manager.addTransaction("INCOME", today, "Allowance", spent + days * 10 + 280, "Allowance");
        manager.addTransaction("EXPENSE", today, "Food", spent, "Meals");
        settings.setEmergencyReserve(100);
        budgets.setBudget(BudgetManager.TOTAL, month, spent + days * 10 + 100);
        budgets.setBudget("Food", month, spent / 0.8);
        settings.setSavingsGoal(180 + days * 5);

        checkClose(savings.getEstimatedSavings(), 180, "Estimated savings");
        checkClose(savings.getSavingsShortfall(), days * 5, "Savings shortfall");
        checkClose(savings.getRequiredDailyReduction(), 5, "Daily reduction");
        check(savings.getSavingsStatus().equals("Below Goal"), "Below goal");
        System.out.println("\n--- Savings progress ---");
        System.out.printf("Estimated savings: RM%.2f%n", savings.getEstimatedSavings());
        System.out.printf("Goal: RM%.2f%n", savings.getSavingsGoal());
        System.out.printf("Progress: %.2f%%%n", savings.getProgressPercentage());
        System.out.printf("Shortfall: RM%.2f%n", savings.getSavingsShortfall());
        System.out.printf("Required daily reduction: RM%.2f%n", savings.getRequiredDailyReduction());
        printTips("Savings and budget alerts", tips.getTips());

        // Goal achieved and goal that cannot be reached by spending less alone
        settings.setSavingsGoal(100);
        check(savings.getSavingsStatus().equals("On Track"), "Goal achieved");
        checkClose(savings.getProgressPercentage(), 180, "Progress above 100%") ;
        settings.setSavingsGoal(predictor.getBalance() + 100);
        check(savings.getSavingsStatus().equals("Additional Funds Needed"), "Unreachable goal");
        checkClose(savings.getAdditionalFundsNeeded(), 200, "Additional funds");
        System.out.println("\n" + savings.getSavingsTip());

        // Priority and zero-budget handling
        budgets.setBudget(BudgetManager.TOTAL, month, 0);
        budgets.setBudget("Food", month, 0);
        manager.addTransaction("EXPENSE", today, "Shopping", predictor.getBalance() + 50, "Purchase");
        String[] result = tips.getTips();
        check(result.length == 3, "Maximum three tips");
        check(result[0].contains("negative"), "Critical alert first");
        check(result[1].contains("total monthly"), "Total overspending second");
        check(result[2].contains("food"), "Category overspending third");
        printTips("Priority and overspending", result);
        checkClose(savings.getEstimatedSavings(), 0, "Savings cannot be negative");
        checkClose(savings.getRequiredDailyReduction(),
                (settings.getSavingsGoal() + settings.getEmergencyReserve()
                - predictor.getProjectedEndMonthBalance()) / days, "Reserve and debt included");
        check(manager.getTransactionCount() == 3, "Transactions unchanged");
        check(budgets.getBudgetCount() == 2, "Budgets unchanged");
        System.out.println("\nAll FinancialTips tests passed.");
    }

    private static void printTips(String title, String[] tips) {
        System.out.println("\n--- " + title + " ---");
        for (int i = 0; i < tips.length; i++) {
            System.out.println((i + 1) + ". " + tips[i]);
        }
    }

    private static void check(boolean condition, String name) {
        if (!condition) {
            throw new AssertionError(name);
        }
    }

    private static void checkClose(double actual, double expected, String name) {
        check(Math.abs(actual - expected) < 0.000001, name);
    }
}
