/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.spendwise.survival;

import com.spendwise.transaction.TransactionManager;
import com.spendwise.exception.InvalidTransactionException;
import com.spendwise.exception.InvalidAmountException;
import java.time.LocalDate;
/**
 *
 * @author 24231510-sketch
 */
public class SurvivalPredictorTest {

    public static void main(String[] args)
            throws InvalidTransactionException, InvalidAmountException {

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

        // Test normal prediction
        System.out.println("--- Normal prediction ---");
        System.out.printf("Balance: RM%.2f%n", predictor.getBalance());
        System.out.printf("Average Daily Spending: RM%.2f%n",
                predictor.getAverageDailySpending());
        System.out.println("Days Remaining: " + predictor.getDaysRemaining());
        System.out.printf("Spendable Balance: RM%.2f%n",
                predictor.getSpendableBalance(emergencyReserve));
        System.out.printf("Recommended Daily Limit: RM%.2f%n",
                predictor.getRecommendedDailyLimit(emergencyReserve));
        System.out.printf("Survival Days: %.2f%n",
                predictor.getSurvivalDays(emergencyReserve));
        System.out.println("Survival Date: " + predictor.getSurvivalDate(emergencyReserve));
        System.out.printf("Projected Month-End Balance: RM%.2f%n",
                predictor.getProjectedEndMonthBalance());
        System.out.printf("Projected Shortfall: RM%.2f%n", predictor.getProjectedShortfall());
        System.out.println("Financial Status: " + predictor.getFinancialStatus(emergencyReserve));

        // Check that today is included
        System.out.println("Expected days remaining: " +
                (today.lengthOfMonth() - today.getDayOfMonth() + 1));

        // Test a hypothetical purchase
        System.out.println("\n--- Purchase simulation ---");
        double balanceAfterPurchase = predictor.getBalance() - 500;
        System.out.printf("Balance after RM500 purchase: RM%.2f%n", balanceAfterPurchase);
        System.out.printf("Spendable Balance: RM%.2f%n",
                predictor.getSpendableBalance(balanceAfterPurchase, emergencyReserve));
        System.out.println("Financial Status: " +
                predictor.getFinancialStatus(balanceAfterPurchase, emergencyReserve));
        System.out.printf("Original Balance: RM%.2f%n", predictor.getBalance());

        // Test without spending records
        System.out.println("\n--- No spending data ---");
        TransactionManager emptyManager = new TransactionManager();
        emptyManager.addTransaction("INCOME", today,
                "Allowance", 1000, "Monthly allowance");
        SurvivalPredictor emptyPredictor = new SurvivalPredictor(emptyManager);
        System.out.println("Has Spending Data: " + emptyPredictor.hasSpendingData());
        System.out.println("Survival Days: " + emptyPredictor.getSurvivalDays(emergencyReserve));
        System.out.println("Financial Status: " + emptyPredictor.getFinancialStatus(emergencyReserve));

        // Test invalid emergency reserve
        System.out.println("\n--- Invalid emergency reserve ---");
        try {
            predictor.getSpendableBalance(-100);
            System.out.println("Error: Negative reserve was accepted.");
        } catch (InvalidAmountException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }
}