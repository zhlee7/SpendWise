package com.spendwise.ai;

import com.spendwise.budget.FinancialSettings;
import com.spendwise.survival.SurvivalPredictor;
import com.spendwise.transaction.TransactionManager;
import java.time.LocalDate;
import java.time.YearMonth;

/**
 * A snapshot of the user's spending this month, used by the AI advisors.
 * @author irene
 */
public class SpendingSummary {

    private final double balance;
    private final double monthlyIncome;
    private final double monthlyExpenses;
    private final double averageDailySpending;
    private final double emergencyReserve;
    private final int daysRemaining;
    private final String[] categories;
    private final double[] categoryTotals;
    private final double[] lastMonthTotals;
    private final int categoryCount;

    // Constructor
    public SpendingSummary(double balance, double monthlyIncome,
                           double monthlyExpenses, double averageDailySpending,
                           double emergencyReserve, int daysRemaining,
                           String[] categories, double[] categoryTotals,
                           double[] lastMonthTotals, int categoryCount) {

        this.balance = balance;
        this.monthlyIncome = monthlyIncome;
        this.monthlyExpenses = monthlyExpenses;
        this.averageDailySpending = averageDailySpending;
        this.emergencyReserve = emergencyReserve;
        this.daysRemaining = daysRemaining;
        this.categories = categories;
        this.categoryTotals = categoryTotals;
        this.lastMonthTotals = lastMonthTotals;
        this.categoryCount = categoryCount;
    }

    // Build a summary from Member A's and Member C's classes
    public static SpendingSummary create(TransactionManager manager,
                                         SurvivalPredictor predictor,
                                         FinancialSettings settings) {

        YearMonth thisMonth = YearMonth.now();
        String[] categories = manager.getExpenseCategories();
        double[] totals = new double[categories.length];
        double[] lastMonth = new double[categories.length];

        for (int i = 0; i < categories.length; i++) {
            totals[i] = manager.getTotalExpensesByCategory(categories[i], thisMonth);
            lastMonth[i] = manager.getTotalExpensesByCategory(
                    categories[i], thisMonth.minusMonths(1));
        }

        return new SpendingSummary(
            predictor.getBalance(),
            manager.getMonthlyIncome(thisMonth),
            manager.getMonthlyExpenses(thisMonth),
            predictor.getAverageDailySpending(),
            settings.getEmergencyReserve(),
            predictor.getDaysRemaining(),
            categories,
            totals,
            lastMonth,
            categories.length
        );
    }

    // Getter methods
    public double getBalance() {
        return balance;
    }

    public double getMonthlyIncome() {
        return monthlyIncome;
    }

    public double getMonthlyExpenses() {
        return monthlyExpenses;
    }

    public double getAverageDailySpending() {
        return averageDailySpending;
    }

    public double getEmergencyReserve() {
        return emergencyReserve;
    }

    public int getDaysRemaining() {
        return daysRemaining;
    }

    public int getCategoryCount() {
        return categoryCount;
    }

    public String getCategory(int index) {
        return categories[index];
    }

    public double getCategoryTotal(int index) {
        return categoryTotals[index];
    }

    public double getLastMonthTotal(int index) {
        return lastMonthTotals[index];
    }

    // Money that can still be spent after protecting the emergency reserve
    public double getSpendableBalance() {
        return Math.max(0, balance - emergencyReserve);
    }

    // Recommended daily limit for the rest of the month
    public double getRecommendedDailyLimit() {
        if (daysRemaining <= 0) {
            return getSpendableBalance();
        }
        return getSpendableBalance() / daysRemaining;
    }

    // Date the money runs out (null = not enough spending data)
    public LocalDate getSurvivalDate() {
        if (averageDailySpending <= 0) {
            return null;
        }
        return LocalDate.now().plusDays(
                (long) (getSpendableBalance() / averageDailySpending));
    }

    // Index of the category with the highest spending (-1 if no spending)
    public int getTopCategoryIndex() {
        int top = -1;
        for (int i = 0; i < categoryCount; i++) {
            if (categoryTotals[i] > 0
                    && (top == -1 || categoryTotals[i] > categoryTotals[top])) {
                top = i;
            }
        }
        return top;
    }
}