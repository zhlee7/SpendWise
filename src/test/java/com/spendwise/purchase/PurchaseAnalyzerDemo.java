package com.spendwise.purchase;

import com.spendwise.budget.FinancialSettings;
import com.spendwise.exception.InvalidAmountException;
import com.spendwise.exception.InvalidPaymentPlanException;
import com.spendwise.exception.InvalidTransactionException;
import com.spendwise.survival.SurvivalPredictor;
import com.spendwise.transaction.TransactionManager;
import java.time.LocalDate;

/**
 * Quick test for Member D's purchase analyzer (run this file directly).
 * @author irene
 */
public class PurchaseAnalyzerDemo {

    public static void main(String[] args) {

        try {
            // Sample data: allowance at the start of the month + daily spending
            TransactionManager manager = new TransactionManager();
            LocalDate firstDay = LocalDate.now().withDayOfMonth(1);
            manager.addTransaction("INCOME", firstDay, "Allowance", 1200, "Monthly allowance");

            for (LocalDate d = firstDay; !d.isAfter(LocalDate.now()); d = d.plusDays(1)) {
                manager.addTransaction("EXPENSE", d, "Food", 20, "Meals");
            }

            SurvivalPredictor predictor = new SurvivalPredictor(manager);

            // Member C's settings: keep RM300 as emergency reserve
            FinancialSettings settings = new FinancialSettings();
            settings.setEmergencyReserve(300);

            PurchaseAnalyzer analyzer = new PurchaseAnalyzer(manager, predictor, settings);

            Purchase laptop = new Purchase("Laptop", "Electronics", 1800);
            double monthlyFunds = analyzer.estimateMonthlyAvailableFunds();

            PurchaseAnalysis result = analyzer.analyze(laptop, 6, 310, monthlyFunds);

            System.out.println("Item: " + laptop);
            System.out.printf("Balance: RM %.2f | Available savings: RM %.2f | Monthly funds: RM %.2f%n",
                    predictor.getBalance(), result.getAvailableSavings(), monthlyFunds);
            System.out.println("Money lasts until (no purchase): "
                    + PurchaseAnalysis.formatDate(result.getCurrentSurvivalDate()));
            System.out.println();

            for (int i = 0; i < result.getOptionCount(); i++) {
                PaymentOption option = result.getOption(i);
                System.out.println(option.getName());
                System.out.println("  " + option.getSummary(
                        result.getAvailableSavings(), monthlyFunds));
                System.out.println("  Money lasts until: "
                        + PurchaseAnalysis.formatDate(result.getSurvivalDate(i)));
            }

            System.out.println();
            System.out.println(result.getRecommendationText());

            // Error handling demo: invalid instalment plan
            analyzer.analyze(laptop, 0, 0, monthlyFunds);       // valid: no instalment
            analyzer.analyze(laptop, 6, 100, monthlyFunds);      // invalid: too low

        } catch (InvalidPaymentPlanException e) {
            System.out.println("Invalid payment plan: " + e.getMessage());
        } catch (InvalidAmountException e) {
            System.out.println("Invalid amount: " + e.getMessage());
        } catch (InvalidTransactionException e) {
            System.out.println("Invalid transaction: " + e.getMessage());
        }
    }
}