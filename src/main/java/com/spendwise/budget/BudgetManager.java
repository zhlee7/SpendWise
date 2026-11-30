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
public class BudgetManager {

    public static final String TOTAL = "Total";
    private static final double EPSILON = 0.0000001;

    private final TransactionManager transactionManager;
    private final FinancialSettings settings;
    private final Budget[] budgets = new Budget[1000];
    private int budgetCount = 0;
    private YearMonth lastPreparedMonth;

    public BudgetManager(TransactionManager transactionManager, FinancialSettings settings) {
        this.transactionManager = transactionManager;
        this.settings = settings;
    }

    // Add or update a monthly budget
    public void setBudget(String category, YearMonth month, double amount)
            throws InvalidBudgetException {

        category = validateCategory(category);
        Budget budget = getBudget(category, month);

        if (budget != null) {
            budget.setAmount(amount);
        } else {
            restoreBudget(category, month, amount, 0, false);
        }
    }

    // Find a budget by category and month
    public Budget getBudget(String category, YearMonth month)
            throws InvalidBudgetException {

        category = validateCategory(category);
        validateMonth(month);

        for (int i = 0; i < budgetCount; i++) {
            if (budgets[i].getCategory().equals(category)
                    && budgets[i].getMonth().equals(month)) {
                return budgets[i];
            }
        }

        return null;
    }

    // Restore a saved budget without losing its rollover information
    public void restoreBudget(String category, YearMonth month, double amount,
            double carriedAmount, boolean rollover) throws InvalidBudgetException {

        category = validateCategory(category);
        if (getBudget(category, month) != null) {
            throw new InvalidBudgetException("A budget already exists for this category and month.");
        }
        if (budgetCount >= budgets.length) {
            throw new InvalidBudgetException("Budget storage is full.");
        }

        budgets[budgetCount] = new Budget(category, month, amount, carriedAmount, rollover);
        budgetCount++;
    }

    // Remove a budget without removing any transactions
    public void removeBudget(String category, YearMonth month)
            throws InvalidBudgetException {

        Budget budget = getBudget(category, month);
        if (budget == null) {
            throw new InvalidBudgetException("Budget is not set.");
        }

        for (int i = 0; i < budgetCount; i++) {
            if (budgets[i] == budget) {
                for (int j = i; j < budgetCount - 1; j++) {
                    budgets[j] = budgets[j + 1];
                }
                budgetCount--;
                budgets[budgetCount] = null;
                return;
            }
        }
    }

    // Return active budget records for the GUI and file storage
    public Budget[] getBudgets() {
        Budget[] result = new Budget[budgetCount];
        for (int i = 0; i < budgetCount; i++) {
            result[i] = budgets[i];
        }
        return result;
    }

    public int getBudgetCount() {
        return budgetCount;
    }

    // Save this month together with the budget records
    public YearMonth getLastPreparedMonth() {
        return lastPreparedMonth;
    }

    // Restore the saved month after loading transactions and budgets
    public void restoreLastPreparedMonth(YearMonth month) throws InvalidBudgetException {
        validateMonth(month);
        if (month.isAfter(YearMonth.now())) {
            throw new InvalidBudgetException("Cannot restore a future rollover month.");
        }
        if (lastPreparedMonth != null && !lastPreparedMonth.equals(month)) {
            throw new InvalidBudgetException("The rollover month has already been prepared.");
        }
        lastPreparedMonth = month;
    }

    // Prepare the current month when the application starts or the month changes
    public boolean prepareCurrentMonth() throws InvalidBudgetException {
        return prepareMonth(YearMonth.now());
    }

    // Prepare each missing month in order so unused funds can accumulate
    public boolean prepareMonth(YearMonth month) throws InvalidBudgetException {
        validateMonth(month);
        if (month.isAfter(YearMonth.now())) {
            throw new InvalidBudgetException("Cannot roll over a month that has not started.");
        }
        if (lastPreparedMonth != null && !month.isAfter(lastPreparedMonth)) {
            return false;
        }

        if (lastPreparedMonth == null) {
            // The earliest existing month is the starting point, not a rollover target
            lastPreparedMonth = findNextBudgetMonth(null, month);
            if (lastPreparedMonth == null) {
                lastPreparedMonth = month;
            }
        }

        while (lastPreparedMonth.isBefore(month)) {
            if (!hasBudgets(lastPreparedMonth)) {
                // Skip empty months instead of creating budgets from nothing
                YearMonth next = findNextBudgetMonth(lastPreparedMonth, month);
                lastPreparedMonth = next == null ? month : next;
            } else {
                YearMonth next = lastPreparedMonth.plusMonths(1);
                prepareNextMonth(lastPreparedMonth, next);
                lastPreparedMonth = next;
            }
        }
        return true;
    }

    // Find the first recorded month within the requested range
    private YearMonth findNextBudgetMonth(YearMonth after, YearMonth target) {
        YearMonth earliest = null;
        for (int i = 0; i < budgetCount; i++) {
            YearMonth month = budgets[i].getMonth();
            if ((after == null || month.isAfter(after)) && !month.isAfter(target)
                    && (earliest == null || month.isBefore(earliest))) {
                earliest = month;
            }
        }
        return earliest;
    }

    private boolean hasBudgets(YearMonth month) {
        for (int i = 0; i < budgetCount; i++) {
            if (budgets[i].getMonth().equals(month)) {
                return true;
            }
        }
        return false;
    }

    // Validate every new record before changing the next month's budgets
    private void prepareNextMonth(YearMonth previous, YearMonth next)
            throws InvalidBudgetException {
        Budget[] pending = new Budget[budgets.length];
        int pendingCount = 0;
        int newCount = 0;

        for (int i = 0; i < budgetCount; i++) {
            Budget old = budgets[i];
            if (!old.getMonth().equals(previous)) {
                continue;
            }

            String category = old.getCategory();
            Budget existing = getBudget(category, next);
            double carried = 0;
            if (old.isRollover()) {
                carried = getRemainingBudget(category, previous);
            }

            // Keep manual settings if a budget already exists for the next month
            double amount = old.getAmount();
            boolean rollover = old.isRollover();
            if (existing != null) {
                amount = existing.getAmount();
                rollover = existing.isRollover();
            } else {
                newCount++;
            }

            pending[pendingCount] = new Budget(category, next, amount, carried, rollover);
            pendingCount++;
        }

        if (budgetCount + newCount > budgets.length) {
            throw new InvalidBudgetException("Budget storage is full. Cannot prepare the next month.");
        }

        for (int i = 0; i < pendingCount; i++) {
            Budget prepared = pending[i];
            Budget existing = getBudget(prepared.getCategory(), next);
            if (existing == null) {
                budgets[budgetCount] = prepared;
                budgetCount++;
            } else {
                // Replace, never add, the calculated carried amount
                existing.setCarriedAmount(prepared.getCarriedAmount());
            }
        }
    }

    // Get actual spending from TransactionManager
    public double getSpentAmount(String category, YearMonth month)
            throws InvalidBudgetException {

        category = validateCategory(category);
        validateMonth(month);
        if (category.equals(TOTAL)) {
            return transactionManager.getMonthlyExpenses(month);
        }
        return transactionManager.getTotalExpensesByCategory(category, month);
    }

    // Return NaN if no budget has been set
    public double getRemainingBudget(String category, YearMonth month)
            throws InvalidBudgetException {

        Budget budget = getBudget(category, month);
        if (budget == null) {
            return Double.NaN;
        }
        return Math.max(0, getBudgetDifference(category, month, budget));
    }

    public double getOverspentAmount(String category, YearMonth month)
            throws InvalidBudgetException {

        Budget budget = getBudget(category, month);
        if (budget == null) {
            return Double.NaN;
        }
        return Math.max(0, -getBudgetDifference(category, month, budget));
    }

    // A zero budget has no meaningful usage percentage
    public double getUsagePercentage(String category, YearMonth month)
            throws InvalidBudgetException {

        Budget budget = getBudget(category, month);
        if (budget == null || budget.getTotalBudget() == 0) {
            return Double.NaN;
        }
        return getSpentAmount(category, month) / budget.getTotalBudget() * 100;
    }

    public String getBudgetStatus(String category, YearMonth month)
            throws InvalidBudgetException {

        Budget budget = getBudget(category, month);
        if (budget == null) {
            return "Not Set";
        }

        double difference = getBudgetDifference(category, month, budget);
        if (difference < 0) {
            return "Overspent";
        } else if (difference == 0) {
            return "Budget Used";
        } else if (getUsagePercentage(category, month) >= settings.getBudgetWarningPercentage()) {
            return "Near Limit";
        } else {
            return "On Track";
        }
    }

    // Provide a clear message for the current budget status
    public String getBudgetAlert(String category, YearMonth month)
            throws InvalidBudgetException {

        category = validateCategory(category);
        String status = getBudgetStatus(category, month);
        String name = category.equals(TOTAL) ? "total monthly" : category.toLowerCase(Locale.ROOT);

        if (status.equals("Not Set")) {
            return "You have not set a " + name + " budget yet. Set a monthly limit to help manage your spending.";
        } else if (status.equals("Overspent")) {
            return String.format(Locale.ROOT, "You have exceeded your %s budget by RM%.2f.",
                    name, getOverspentAmount(category, month));
        } else if (status.equals("Budget Used")) {
            return "Your " + name + " budget has no remaining allowance.";
        } else if (status.equals("Near Limit")) {
            return String.format(Locale.ROOT, "You have used %.2f%% of your %s budget. RM%.2f remaining.",
                    getUsagePercentage(category, month), name, getRemainingBudget(category, month));
        } else {
            return String.format(Locale.ROOT, "Your %s budget is on track. RM%.2f remaining.",
                    name, getRemainingBudget(category, month));
        }
    }

    // Sum category budgets without counting the total budget twice
    public double getTotalAllocatedBudget(YearMonth month) throws InvalidBudgetException {
        validateMonth(month);
        double total = 0;
        for (int i = 0; i < budgetCount; i++) {
            if (budgets[i].getMonth().equals(month) && !budgets[i].getCategory().equals(TOTAL)) {
                total += budgets[i].getTotalBudget();
            }
        }
        return total;
    }

    public double getAllocationExcess(YearMonth month) throws InvalidBudgetException {
        Budget totalBudget = getBudget(TOTAL, month);
        if (totalBudget == null) {
            return Double.NaN;
        }
        double excess = getTotalAllocatedBudget(month) - totalBudget.getTotalBudget();
        return excess > EPSILON ? excess : 0;
    }

    public String getAllocationWarning(YearMonth month) throws InvalidBudgetException {
        double excess = getAllocationExcess(month);
        if (Double.isNaN(excess)) {
            return "Set a total monthly budget to compare your category allocations.";
        } else if (excess > 0) {
            return String.format(Locale.ROOT, "Category budgets exceed your total budget by RM%.2f.", excess);
        }
        return "Category allocations are within the total budget.";
    }

    // Compare remaining current-month budget with money available now
    public String getBudgetBalanceWarning(YearMonth month) throws InvalidBudgetException {
        validateMonth(month);
        if (!month.equals(YearMonth.now())) {
            return "Current balance can only be compared with this month's budget.";
        }
        double remaining = getRemainingBudget(TOTAL, month);
        if (Double.isNaN(remaining)) {
            return getBudgetAlert(TOTAL, month);
        }
        double spendable = Math.max(0, transactionManager.getBalance() - settings.getEmergencyReserve());
        if (remaining - spendable > EPSILON) {
            return String.format(Locale.ROOT, "Your remaining budget exceeds your current spendable balance by RM%.2f. A budget is not extra money.",
                    remaining - spendable);
        }
        return "Your remaining budget is within your current spendable balance.";
    }

    // Ignore tiny floating-point differences when comparing amounts
    private double getBudgetDifference(String category, YearMonth month, Budget budget)
            throws InvalidBudgetException {
        double difference = budget.getTotalBudget() - getSpentAmount(category, month);
        if (Math.abs(difference) < EPSILON) {
            return 0;
        }
        return difference;
    }

    // Use the same category names as TransactionManager
    private String validateCategory(String category) throws InvalidBudgetException {
        if (category != null) {
            category = category.trim();
            if (category.equalsIgnoreCase(TOTAL)) {
                return TOTAL;
            }
            String[] categories = transactionManager.getExpenseCategories();
            for (int i = 0; i < categories.length; i++) {
                if (categories[i].equalsIgnoreCase(category)) {
                    return categories[i];
                }
            }
        }
        throw new InvalidBudgetException("Please select a valid expense category or Total.");
    }

    private void validateMonth(YearMonth month) throws InvalidBudgetException {
        if (month == null) {
            throw new InvalidBudgetException("Please select a budget month.");
        }
    }
}
