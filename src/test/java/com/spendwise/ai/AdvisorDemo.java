package com.spendwise.ai;

import com.spendwise.budget.FinancialSettings;
import com.spendwise.exception.AIServiceException;
import com.spendwise.purchase.Purchase;
import com.spendwise.purchase.PurchaseAnalysis;
import com.spendwise.purchase.PurchaseAnalyzer;
import com.spendwise.survival.SurvivalPredictor;
import com.spendwise.transaction.TransactionManager;
import java.time.LocalDate;

/**
 * Quick test for Member D's advisors (run this file directly).
 * @author irene
 */
public class AdvisorDemo {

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

        // Some food spending last month, to compare
        LocalDate lastMonthDay = firstDay.minusMonths(1);
        manager.addTransaction("INCOME", lastMonthDay, "Allowance", 400, "Last month allowance");
        manager.addTransaction("EXPENSE", lastMonthDay, "Food", 400, "Meals last month");

        SurvivalPredictor predictor = new SurvivalPredictor(manager);

        // Member C's settings: keep RM300 as emergency reserve
        FinancialSettings settings = new FinancialSettings();
        settings.setEmergencyReserve(300);

        PurchaseAnalyzer analyzer = new PurchaseAnalyzer(manager, predictor, settings);

        PurchaseAnalysis analysis = analyzer.analyze(
                new Purchase("Laptop", "Electronics", 1800), 6, 310,
                analyzer.estimateMonthlyAvailableFunds());
        SpendingSummary summary = SpendingSummary.create(manager, predictor, settings);

        // A fake online advisor that always fails, to test the backup
        AIAdvisor brokenOnline = new AIAdvisor() {
            public String getName() { return "Online AI"; }
            public String getPurchaseAdvice(PurchaseAnalysis a) throws AIServiceException {
                throw new AIServiceException("No internet connection.");
            }
            public String getSpendingAdvice(SpendingSummary s) throws AIServiceException {
                throw new AIServiceException("No internet connection.");
            }
            public String answerQuestion(String q, SpendingSummary s) throws AIServiceException {
                throw new AIServiceException("No internet connection.");
            }
        };

        AdvisorService service = new AdvisorService(brokenOnline, new RuleBasedAdvisor());

        System.out.println("=== Purchase advice ===");
        System.out.println(service.getPurchaseAdvice(analysis));
        System.out.println("(Advisor used: " + service.getLastAdvisorUsed()
                + " | Online AI error: " + service.getLastErrorMessage() + ")");

        System.out.println();
        System.out.println("=== Spending advice ===");
        System.out.println(service.getSpendingAdvice(summary));
        System.out.println("(Advisor used: " + service.getLastAdvisorUsed() + ")");
    }
}