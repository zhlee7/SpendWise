package com.spendwise;

import com.spendwise.budget.BudgetManager;
import com.spendwise.exception.InvalidAmountException;
import com.spendwise.exception.InvalidBudgetException;
import com.spendwise.exception.InvalidPaymentPlanException;
import com.spendwise.exception.InvalidTransactionException;
import com.spendwise.purchase.WishlistItem;
import java.time.LocalDate;
import java.time.YearMonth;

/**
 * Example data offered on the first start, so every page has something to show.
 * Dates are always relative to today (last month + this month up to today),
 * so the sample never goes out of date.
 * @author irene
 */
public class SampleData {

    // Last month's extra expenses: {day of month, category, amount, description}
    private static final Object[][] LAST_MONTH_EXTRAS = {
        {3, "Transport", 25.00, "Touch 'n Go reload"},
        {6, "Shopping", 45.90, "Stationery and notebooks"},
        {9, "Entertainment", 18.00, "Movie with friends"},
        {12, "Transport", 25.00, "Touch 'n Go reload"},
        {15, "Others", 30.00, "Phone prepaid top-up"},
        {18, "Shopping", 79.00, "New T-shirt"},
        {21, "Transport", 25.00, "Touch 'n Go reload"},
        {24, "Entertainment", 15.90, "Streaming subscription"},
        {27, "Shopping", 32.50, "Toiletries"}
    };

    // This month's extra expenses, all on day 1 so they exist whatever today's date is.
    // Chosen so the Budgets page shows different statuses:
    // Shopping is over budget, Transport is near its limit, the rest are on track.
    private static final Object[][] THIS_MONTH_EXTRAS = {
        {"Shopping", 45.00, "Stationery and notebooks"},
        {"Transport", 25.00, "Touch 'n Go reload"},
        {"Entertainment", 15.90, "Streaming subscription"}
    };

    private SampleData() {
    }

    // True when nothing has been saved yet (first start)
    public static boolean isEmpty(AppContext context) {
        return context.transactions.getTransactionCount() == 0
                && context.budgets.getBudgetCount() == 0
                && context.wishlist.getItemCount() == 0
                && context.history.getCount() == 0;
    }

    // Add sample transactions, budgets, settings and wishlist items (the caller saves them)
    public static void load(AppContext context) throws InvalidTransactionException,
            InvalidBudgetException, InvalidAmountException, InvalidPaymentPlanException {

        LocalDate today = LocalDate.now();
        YearMonth thisMonth = YearMonth.from(today);
        YearMonth lastMonth = thisMonth.minusMonths(1);

        // Last month: full month
        addIncome(context, lastMonth, lastMonth.atEndOfMonth());
        addMeals(context, lastMonth, lastMonth.atEndOfMonth());
        for (int i = 0; i < LAST_MONTH_EXTRAS.length; i++) {
            int day = (Integer) LAST_MONTH_EXTRAS[i][0];
            context.transactions.addTransaction("EXPENSE", lastMonth.atDay(day),
                    (String) LAST_MONTH_EXTRAS[i][1], (Double) LAST_MONTH_EXTRAS[i][2],
                    (String) LAST_MONTH_EXTRAS[i][3]);
        }

        // This month: up to today
        addIncome(context, thisMonth, today);
        addMeals(context, thisMonth, today);
        for (int i = 0; i < THIS_MONTH_EXTRAS.length; i++) {
            context.transactions.addTransaction("EXPENSE", thisMonth.atDay(1),
                    (String) THIS_MONTH_EXTRAS[i][0], (Double) THIS_MONTH_EXTRAS[i][1],
                    (String) THIS_MONTH_EXTRAS[i][2]);
        }

        // Budgets for this month: total, then one per expense category
        context.budgets.setBudget(BudgetManager.TOTAL, thisMonth, 900);
        context.budgets.setBudget("Food", thisMonth, 600);
        context.budgets.setBudget("Transport", thisMonth, 30);       // RM25 used -> Near Limit
        context.budgets.setBudget("Shopping", thisMonth, 40);        // RM45 used -> Overspent
        context.budgets.setBudget("Entertainment", thisMonth, 60);
        context.budgets.setBudget("Others", thisMonth, 50);

        context.settings.setEmergencyReserve(200);
        context.settings.setSavingsGoal(150);

        context.wishlist.addItem(new WishlistItem("Headphones", 250, 0, 0, today));
        context.wishlist.addItem(new WishlistItem("Laptop", 1800, 12, 160, today));
    }

    // Allowance on the 1st, part-time pay on the 15th (if that day has come)
    private static void addIncome(AppContext context, YearMonth month, LocalDate lastDay)
            throws InvalidTransactionException {
        context.transactions.addTransaction("INCOME", month.atDay(1), "Allowance", 1200,
                "Monthly allowance");
        if (lastDay.getDayOfMonth() >= 15) {
            context.transactions.addTransaction("INCOME", month.atDay(15), "Salary", 300,
                    "Part-time tutoring");
        }
    }

    // Meals every day, RM14.00 to RM21.50
    private static void addMeals(AppContext context, YearMonth month, LocalDate lastDay)
            throws InvalidTransactionException {
        for (int day = 1; day <= lastDay.getDayOfMonth(); day++) {
            double meals = 14 + (day % 4) * 2.5;
            context.transactions.addTransaction("EXPENSE", month.atDay(day), "Food", meals, "Meals");
        }
    }
}
