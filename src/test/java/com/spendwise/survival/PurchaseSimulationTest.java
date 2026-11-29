/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.spendwise.survival;

import com.spendwise.budget.FinancialSettings;
import com.spendwise.transaction.TransactionManager;
import com.spendwise.exception.InvalidTransactionException;
import com.spendwise.exception.InvalidAmountException;
import java.time.LocalDate;

/**
 * @author 24231510-sketch
 */
public class PurchaseSimulationTest {

    public static void main(String[] args)
            throws InvalidTransactionException, InvalidAmountException {

        TransactionManager manager = new TransactionManager();
        LocalDate today = LocalDate.now();

        manager.addTransaction("INCOME", today, "Allowance", 1000, "Monthly allowance");
        manager.addTransaction("EXPENSE", today, "Food", 400, "Food expenses");
        manager.addTransaction("EXPENSE", today, "Transport", 250, "Transport expenses");

        SurvivalPredictor predictor = new SurvivalPredictor(manager);
        FinancialSettings settings = new FinancialSettings();
        settings.setEmergencyReserve(100);
        settings.setSavingsGoal(300);
        PurchaseSimulation simulation = new PurchaseSimulation(predictor, settings);
        double reserve = settings.getEmergencyReserve();
        double payment = 200;

        System.out.println("--- Purchase impact ---");
        System.out.printf("Before: RM%.2f%n", predictor.getBalance());
        System.out.printf("After: RM%.2f%n", simulation.getBalanceAfterPurchase(payment));
        System.out.printf("Purchase Percentage: %.2f%%%n", simulation.getPurchasePercentage(payment));
        System.out.printf("Survival Days Before: %.2f%n", predictor.getSurvivalDays(reserve));
        System.out.printf("Survival Days After: %.2f%n", simulation.getSurvivalDaysAfterPurchase(payment, reserve));
        System.out.printf("Survival Days Lost: %.2f%n", simulation.getSurvivalDaysLost(payment, reserve, false));
        System.out.printf("Daily Limit Reduction: RM%.2f%n", simulation.getDailyLimitReduction(payment, reserve));
        System.out.printf("Month-End Balance Reduction: RM%.2f%n", simulation.getProjectedBalanceReduction(payment, false));

        System.out.println("\n--- Exclude purchase from average ---");
        System.out.printf("Average: RM%.2f%n", simulation.getAverageDailySpendingAfterPurchase(payment, false));
        System.out.printf("Living Expenses: RM%.2f%n", simulation.getRemainingLivingExpenses(payment, false));
        System.out.printf("Affordable Amount: RM%.2f%n", simulation.getAffordablePurchaseAmount(reserve, false));
        System.out.printf("Reserve Shortfall: RM%.2f%n", simulation.getProjectedReserveShortfall(payment, reserve, false));
        System.out.println("Risk: " + simulation.getFinancialStatusAfterPurchase(payment, reserve));
        System.out.println(simulation.getPurchaseSuggestion(payment, reserve, false));

        System.out.println("\n--- Include purchase from settings ---");
        settings.setIncludeInAverage(true);
        System.out.printf("Average: RM%.2f%n", simulation.getAverageDailySpendingAfterPurchase(payment, true));
        System.out.printf("Survival Days: %.2f%n", simulation.getSurvivalDaysAfterPurchase(payment, reserve));
        System.out.printf("Affordable Amount: RM%.2f%n", simulation.getAffordablePurchaseAmount(reserve, true));
        System.out.printf("Reserve Shortfall: RM%.2f%n", simulation.getProjectedReserveShortfall(payment, reserve, true));
        System.out.println("Risk: " + simulation.getFinancialStatusAfterPurchase(payment, reserve));
        System.out.println(simulation.getPurchaseSuggestion(payment, reserve, true));
        System.out.printf("Override for one purchase: %.2f days%n", simulation.getSurvivalDaysAfterPurchase(payment, reserve, false));
        System.out.println("Saved preference unchanged: " + settings.getIncludeInAverage());

        System.out.println("\n--- Exceeding balance ---");
        System.out.printf("Purchase Percentage: %.2f%%%n", simulation.getPurchasePercentage(500));
        System.out.printf("Balance: RM%.2f%n", simulation.getBalanceAfterPurchase(500));
        System.out.printf("Immediate Reserve Shortfall: RM%.2f%n", simulation.getImmediateReserveShortfall(500, reserve));
        System.out.println("Risk: " + simulation.getFinancialStatusAfterPurchase(500, reserve));
        System.out.println(simulation.getPurchaseSuggestion(500, reserve, false));
        System.out.printf("Original Balance: RM%.2f%n", predictor.getBalance());
        System.out.println("Transaction Count: " + manager.getTransactionCount());

        System.out.println("\n--- No spending data ---");
        TransactionManager emptyManager = new TransactionManager();
        emptyManager.addTransaction("INCOME", today, "Allowance", 1000, "Monthly allowance");
        PurchaseSimulation emptySimulation = new PurchaseSimulation(new SurvivalPredictor(emptyManager));
        System.out.println("Affordable Amount: " + emptySimulation.getAffordablePurchaseAmount(reserve, false));
        System.out.println(emptySimulation.getPurchaseSuggestion(200, reserve, false));

        System.out.println("\n--- Invalid payment ---");
        try {
            simulation.getBalanceAfterPurchase(-100);
            System.out.println("Error: Negative payment was accepted.");
        } catch (InvalidAmountException e) {
            System.out.println(e.getMessage());
        }
    }
}
