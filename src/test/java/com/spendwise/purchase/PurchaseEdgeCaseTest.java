package com.spendwise.purchase;

import com.spendwise.budget.FinancialSettings;
import com.spendwise.survival.SurvivalPredictor;
import com.spendwise.transaction.TransactionManager;
import java.time.LocalDate;

/**
 * Checks the edge cases from the code review (run this file directly).
 * Uses in-memory data only, no files are touched.
 * @author irene
 */
public class PurchaseEdgeCaseTest {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) throws Exception {
        LocalDate today = LocalDate.now();
        LocalDate firstDay = today.withDayOfMonth(1);

        // 1. No spending data: no recommendation, status "Need data"
        TransactionManager empty = new TransactionManager();
        empty.addTransaction("INCOME", firstDay, "Allowance", 1200, "Allowance");
        PurchaseAnalyzer noData = analyzer(empty, 300, 0);
        PurchaseAnalysis a1 = noData.analyze(new Purchase("Headphones", "Others", 100), 0, 0, 0);
        check("No data -> no recommendation", a1.getRecommendedOption() == null);
        check("No data -> hasEnoughData false", !a1.hasEnoughData());
        check("No data -> status Need data", new WishlistPlanner(new WishlistManager(
                tempFile()), noData).getStatus(a1).equals("Need data"));

        // Normal data: RM1200 income, RM20 spent every day so far
        TransactionManager normal = new TransactionManager();
        normal.addTransaction("INCOME", firstDay, "Allowance", 1200, "Allowance");
        for (LocalDate d = firstDay; !d.isAfter(today); d = d.plusDays(1)) {
            normal.addTransaction("EXPENSE", d, "Food", 20, "Meals");
        }
        PurchaseAnalyzer analyzer = analyzer(normal, 300, 0);
        double safe = analyzer.getSafeToSpendNow();
        double monthly = analyzer.estimateMonthlyAvailableFunds();
        System.out.printf("Safe to spend now: RM%.2f, monthly spare: RM%.2f%n", safe, monthly);

        // 2. Instalment whose first payment is more than the safe amount
        InstallmentPlan bigFirst = new InstallmentPlan(
                new Purchase("Phone", "Others", 4000), 4, 1000);
        check("Instalment not affordable if first payment > savings",
                !bigFirst.isAffordable(500, 2000));
        check("Instalment affordable when both fit", bigFirst.isAffordable(1500, 1200));

        // 3. "Save first" must never show "buy today"
        WishlistPlanner planner = new WishlistPlanner(new WishlistManager(tempFile()), analyzer);
        double[] prices = {safe + 1, safe + 50, safe * 2 + 10, 5000};
        for (int i = 0; i < prices.length; i++) {
            PurchaseAnalysis a = analyzer.analyze(new Purchase("Item", "Others", prices[i]), 0, 0, monthly);
            LocalDate buy = planner.getBuyDate(a);
            if (a.getRecommendedOption() instanceof SavingsPlan) {
                check(String.format("RM%.2f save first -> buy date after today", prices[i]),
                        buy != null && buy.isAfter(today));
            }
            if (a.getRecommendedOption() instanceof CashPayment) {
                check(String.format("RM%.2f cash -> within safe amount", prices[i]), prices[i] <= safe);
            }
        }
        PurchaseAnalysis small = analyzer.analyze(new Purchase("Pen", "Others", 5), 0, 0, monthly);
        check("Cheap item -> buy now with cash", small.getRecommendedOption() instanceof CashPayment);

        // 5. Savings goal lowers the monthly estimate
        PurchaseAnalyzer withGoal = analyzer(normal, 300, 100);
        check("Savings goal is kept aside each month",
                Math.abs(monthly - withGoal.estimateMonthlyAvailableFunds() - Math.min(100, monthly)) < 0.01);

        System.out.println();
        System.out.println("Passed: " + passed + "  Failed: " + failed);
    }

    private static PurchaseAnalyzer analyzer(TransactionManager manager, double reserve, double goal)
            throws Exception {
        FinancialSettings settings = new FinancialSettings();
        settings.setEmergencyReserve(reserve);
        settings.setSavingsGoal(goal);
        return new PurchaseAnalyzer(manager, new SurvivalPredictor(manager), settings);
    }

    private static String tempFile() throws Exception {
        java.io.File file = java.io.File.createTempFile("wishlist-test", ".txt");
        file.deleteOnExit();
        return file.getPath();
    }

    private static void check(String name, boolean ok) {
        System.out.println((ok ? "PASS  " : "FAIL  ") + name);
        if (ok) {
            passed++;
        } else {
            failed++;
        }
    }
}
