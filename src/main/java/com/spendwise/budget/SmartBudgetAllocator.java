/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.spendwise.budget;

import com.spendwise.exception.InvalidBudgetException;
import com.spendwise.transaction.TransactionManager;
import java.time.YearMonth;
import java.util.Locale;

/**
 * @author 24231510-sketch
 */
public class SmartBudgetAllocator {

    // Match the current BudgetManager array capacity
    private static final int MAX_BUDGETS = 1000;
    private final TransactionManager transactionManager;
    private final BudgetManager budgetManager;

    public SmartBudgetAllocator(TransactionManager transactionManager,
            BudgetManager budgetManager) {
        this.transactionManager = transactionManager;
        this.budgetManager = budgetManager;
    }

    public String[] getCategories() {
        return transactionManager.getExpenseCategories();
    }

    // Read spending from the previous completed month
    public double[] getPreviousSpending(YearMonth month) throws InvalidBudgetException {
        validateMonth(month);
        String[] categories = getCategories();
        double[] spending = new double[categories.length];
        for (int i = 0; i < categories.length; i++) {
            spending[i] = transactionManager.getTotalExpensesByCategory(
                    categories[i], month.minusMonths(1));
        }
        if (!Double.isFinite(getTotal(spending))) {
            throw new InvalidBudgetException("Historical spending is too large to calculate.");
        }
        return spending;
    }

    public boolean hasHistoricalSpending(YearMonth month) throws InvalidBudgetException {
        return getTotal(getPreviousSpending(month)) > 0;
    }

    // Recommend base budget amounts without changing any saved budgets
    public double[] getRecommendedAmounts(YearMonth month, double totalBudget)
            throws InvalidBudgetException {
        long totalCents = toCents(totalBudget);
        double[] spending = getPreviousSpending(month);
        double totalSpending = getTotal(spending);
        if (totalSpending == 0) {
            throw new InvalidBudgetException("No expenses recorded last month. Set your budgets manually.");
        }

        long[] cents = new long[spending.length];
        double[] fractions = new double[spending.length];
        long remaining = totalCents;

        // Round down first, then distribute leftover cents
        for (int i = 0; i < spending.length; i++) {
            double exactCents = spending[i] / totalSpending * totalCents;
            cents[i] = (long) Math.floor(exactCents);
            fractions[i] = spending[i] == 0 ? -1 : exactCents - cents[i];
            remaining -= cents[i];
        }

        while (remaining > 0) {
            int best = -1;
            for (int i = 0; i < fractions.length; i++) {
                if (fractions[i] >= 0 && (best == -1 || fractions[i] > fractions[best])) {
                    best = i;
                }
            }
            if (best == -1) {
                throw new InvalidBudgetException("Unable to calculate the budget allocation.");
            }
            cents[best]++;
            fractions[best] = -1;
            remaining--;
        }
        if (remaining < 0) {
            throw new InvalidBudgetException("Unable to calculate the budget allocation.");
        }

        double[] amounts = new double[cents.length];
        for (int i = 0; i < cents.length; i++) {
            amounts[i] = cents[i] / 100.0;
        }
        return amounts;
    }

    // Suggest an action without automatically reducing any category
    public String getOptimizationTip(YearMonth month) throws InvalidBudgetException {
        double[] spending = getPreviousSpending(month);
        double total = getTotal(spending);
        if (total == 0) {
            return "No expenses recorded last month. Set your budgets manually.";
        }
        String[] categories = getCategories();
        double flexibleSpending = 0;
        for (int i = 0; i < categories.length; i++) {
            if (categories[i].equalsIgnoreCase("Shopping")
                    || categories[i].equalsIgnoreCase("Entertainment")) {
                flexibleSpending += spending[i];
            }
        }
        if (flexibleSpending > 0) {
            return String.format(Locale.ROOT,
                    "Shopping and entertainment accounted for RM%.2f (%.2f%%) of last month's expenses. Review non-essential purchases and consider lowering these budgets or leaving money unallocated.",
                    flexibleSpending, flexibleSpending / total * 100);
        }
        return "Review your planned expenses before applying the recommendation. Categories with no spending last month receive RM0; adjust them if needed.";
    }

    // Preview the effective allocation, including existing carried amounts
    public String getAllocationWarning(YearMonth month, double totalBudget,
            double[] amounts) throws InvalidBudgetException {
        validateAllocation(month, totalBudget, amounts);
        String[] categories = getCategories();
        double allocated = 0;
        for (int i = 0; i < categories.length; i++) {
            allocated += amounts[i] + getCarriedAmount(categories[i], month);
        }
        double effectiveTotal = totalBudget + getCarriedAmount(BudgetManager.TOTAL, month);
        double difference = allocated - effectiveTotal;
        if (difference > 0.0000001) {
            return String.format(Locale.ROOT,
                    "Category budgets exceed your total budget by RM%.2f, including carried amounts.", difference);
        } else if (difference < -0.0000001) {
            return String.format(Locale.ROOT,
                    "RM%.2f remains unallocated, including carried amounts.", -difference);
        }
        return "Category allocations match the total budget, including carried amounts.";
    }

    // Apply edited or recommended amounts only after confirmation
    public boolean applyAllocation(YearMonth month, double totalBudget,
            double[] amounts, boolean confirmed) throws InvalidBudgetException {
        if (!confirmed) {
            return false;
        }
        validateAllocation(month, totalBudget, amounts);
        if (!hasHistoricalSpending(month)) {
            throw new InvalidBudgetException("No expenses recorded last month. Set your budgets manually.");
        }

        // Check storage before updating any records
        String[] categories = getCategories();
        int needed = budgetManager.getBudget(BudgetManager.TOTAL, month) == null ? 1 : 0;
        for (int i = 0; i < categories.length; i++) {
            if (budgetManager.getBudget(categories[i], month) == null) {
                needed++;
            }
        }
        if (budgetManager.getBudgetCount() + needed > MAX_BUDGETS) {
            throw new InvalidBudgetException("Budget storage is full.");
        }

        // setBudget preserves the existing carried amount and rollover preference
        budgetManager.setBudget(BudgetManager.TOTAL, month, totalBudget);
        for (int i = 0; i < categories.length; i++) {
            budgetManager.setBudget(categories[i], month, amounts[i]);
        }
        return true;
    }

    private double getCarriedAmount(String category, YearMonth month)
            throws InvalidBudgetException {
        Budget budget = budgetManager.getBudget(category, month);
        return budget == null ? 0 : budget.getCarriedAmount();
    }

    private void validateAllocation(YearMonth month, double totalBudget,
            double[] amounts) throws InvalidBudgetException {
        validateMonth(month);
        toCents(totalBudget);
        String[] categories = getCategories();
        if (amounts == null || amounts.length != categories.length) {
            throw new InvalidBudgetException("Enter one amount for each expense category.");
        }
        double allocated = 0;
        for (int i = 0; i < amounts.length; i++) {
            toCents(amounts[i]);
            allocated += amounts[i] + getCarriedAmount(categories[i], month);
        }
        if (!Double.isFinite(allocated)
                || !Double.isFinite(totalBudget + getCarriedAmount(BudgetManager.TOTAL, month))) {
            throw new InvalidBudgetException("Total budget must be a finite amount.");
        }
    }

    private void validateMonth(YearMonth month) throws InvalidBudgetException {
        if (month == null || month.isAfter(YearMonth.now())
                || month.equals(YearMonth.of(java.time.Year.MIN_VALUE, 1))) {
            throw new InvalidBudgetException("Select a month with a completed previous month.");
        }
    }

    // Use cents to keep recommended amounts accurate to two decimal places
    private long toCents(double amount) throws InvalidBudgetException {
        if (!Double.isFinite(amount) || amount < 0 || amount > 1000000000000.0) {
            throw new InvalidBudgetException("Enter a valid budget between RM0 and RM1 trillion.");
        }
        long cents = Math.round(amount * 100);
        if (Math.abs(amount - cents / 100.0) > 0.0000001) {
            throw new InvalidBudgetException("Budget amounts must have at most two decimal places.");
        }
        return cents;
    }

    private double getTotal(double[] amounts) {
        double total = 0;
        for (int i = 0; i < amounts.length; i++) {
            total += amounts[i];
        }
        return total;
    }
}
