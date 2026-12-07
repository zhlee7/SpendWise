package com.spendwise.ai;

import com.spendwise.budget.FinancialSettings;
import com.spendwise.purchase.Purchase;
import com.spendwise.purchase.PurchaseAnalysis;
import com.spendwise.purchase.PurchaseAnalyzer;
import com.spendwise.survival.SurvivalPredictor;
import com.spendwise.transaction.TransactionManager;
import java.time.LocalDate;

/**
 * Tests the real Gemini connection (needs config.txt and internet).
 * If Gemini fails, it automatically falls back to the offline advisor.
 * @author irene
 */
public class OnlineAdvisorDemo {

    public static void main(String[] args) throws Exception {

        // Sample data
        TransactionManager manager = new TransactionManager();
        LocalDate firstDay = LocalDate.now().withDayOfMonth(1);
        manager.addTransaction("INCOME", firstDay, "Allowance", 1200, "Monthly allowance");

        for (LocalDate d = firstDay; !d.isAfter(LocalDate.now()); d = d.plusDays(1)) {
            manager.addTransaction("EXPENSE", d, "Food", 20, "Meals");
            if (d.getDayOfMonth() % 5 == 0) {
                manager.addTransaction("EXPENSE", d, "Shopping", 25, "Online shopping");
            }
        }

        SurvivalPredictor predictor = new SurvivalPredictor(manager);

        // Member C's settings: keep RM300 as emergency reserve
        FinancialSettings settings = new FinancialSettings();
        settings.setEmergencyReserve(300);

        PurchaseAnalyzer analyzer = new PurchaseAnalyzer(manager, predictor, settings);

        PurchaseAnalysis analysis = analyzer.analyze(
                new Purchase("Laptop", "Electronics", 1800), 6, 310,
                analyzer.estimateMonthlyAvailableFunds());
        SpendingSummary summary = SpendingSummary.create(manager, predictor, settings);

        AdvisorService service = new AdvisorService(
                new OnlineAIAdvisor(), new RuleBasedAdvisor());

        System.out.println("=== Purchase advice ===");
        System.out.println(service.getPurchaseAdvice(analysis));
        printStatus(service);

        System.out.println();
        System.out.println("=== Spending advice ===");
        System.out.println(service.getSpendingAdvice(summary));
        printStatus(service);
    }

    private static void printStatus(AdvisorService service) {
        System.out.println("(Advisor used: " + service.getLastAdvisorUsed() + ")");
        if (!service.getLastErrorMessage().isEmpty()) {
            System.out.println("(Online AI failed: " + service.getLastErrorMessage() + ")");
        }
    }
}