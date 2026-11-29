/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.spendwise.survival;
import com.spendwise.transaction.TransactionManager;
import com.spendwise.exception.InvalidTransactionException;
import java.time.LocalDate;
public class SurvivalPredictorTest {
   
    public static void main(String[] args)
            throws InvalidTransactionException {

        TransactionManager manager = new TransactionManager();

        LocalDate today = LocalDate.now();

        manager.addTransaction("INCOME", today,
                "Allowance", 1000, "Monthly allowance");

        manager.addTransaction("EXPENSE", today,
                "Food", 400, "Food expenses");

        manager.addTransaction("EXPENSE", today,
                "Transport", 250, "Transport expenses");

        SurvivalPredictor predictor = new SurvivalPredictor(manager);

        double emergencyReserve = 100;

        System.out.printf("Balance: RM%.2f%n",
                predictor.getBalance());

        System.out.printf("Average Daily Spending: RM%.2f%n",
                predictor.getAverageDailySpending());

        System.out.println("Days Remaining: "
                + predictor.getDaysRemaining());

        try {
            System.out.printf("Spendable Balance: RM%.2f%n",
                predictor.getSpendableBalance(emergencyReserve));

        } catch (IllegalArgumentException e) {
            System.out.println("Error: " + e.getMessage());
            return;
        }

        System.out.printf("Recommended Daily Limit: RM%.2f%n",
                predictor.getRecommendedDailyLimit(emergencyReserve));

        System.out.printf("Survival Days: %.2f%n",
                predictor.getSurvivalDays(emergencyReserve));

        System.out.println("Survival Date: "
                + predictor.getSurvivalDate(emergencyReserve));

        System.out.printf("Projected Month-End Balance: RM%.2f%n",
                predictor.getProjectedEndMonthBalance());

        System.out.printf("Projected Shortfall: RM%.2f%n",
                predictor.getProjectedShortfall());

        System.out.println("Financial Status: "
                + predictor.getFinancialStatus(emergencyReserve));
    }
}

