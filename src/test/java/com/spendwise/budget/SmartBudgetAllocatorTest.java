/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.spendwise.budget;

import com.spendwise.exception.InvalidBudgetException;
import com.spendwise.transaction.TransactionManager;
import java.time.YearMonth;

/**
 * @author 24231510-sketch
 */
public class SmartBudgetAllocatorTest {

    public static void main(String[] args) throws Exception {
        YearMonth month = YearMonth.now();
        YearMonth previous = month.minusMonths(1);
        TransactionManager manager = new TransactionManager();
        BudgetManager budgets = new BudgetManager(manager, new FinancialSettings());
        SmartBudgetAllocator allocator = new SmartBudgetAllocator(manager, budgets);

        System.out.println("--- No historical spending ---");
        check(!allocator.hasHistoricalSpending(month), "No historical spending");
        System.out.println(allocator.getOptimizationTip(month));
        try {
            allocator.getRecommendedAmounts(month, 1000);
            throw new AssertionError("Missing history accepted");
        } catch (InvalidBudgetException e) {
            System.out.println(e.getMessage());
        }

        manager.addTransaction("EXPENSE", previous.atDay(1), "Food", 450, "Meals");
        manager.addTransaction("EXPENSE", previous.atDay(2), "Transport", 200, "Travel");
        manager.addTransaction("EXPENSE", previous.atDay(3), "Shopping", 150, "Shopping");
        manager.addTransaction("EXPENSE", previous.atDay(4), "Entertainment", 100, "Activities");
        manager.addTransaction("EXPENSE", previous.atDay(5), "Others", 100, "Other expenses");
        manager.addTransaction("EXPENSE", month.atDay(1), "Food", 25, "Current expenses");
        manager.addTransaction("EXPENSE", previous.minusMonths(1).atDay(1), "Food", 900, "Older expenses");
        budgets.setBudget(BudgetManager.TOTAL, month, 1000);
        budgets.restoreBudget("Food", month, 500, 30, true);
        budgets.setBudget("Transport", month, 300);

        System.out.println("\n--- Recommendations ---");
        double[] amounts = allocator.getRecommendedAmounts(month, 1000);
        double[] expected = {450, 200, 150, 100, 100};
        String[] categories = allocator.getCategories();
        for (int i = 0; i < amounts.length; i++) {
            checkClose(amounts[i], expected[i], categories[i]);
            System.out.printf("%s: RM%.2f%n", categories[i], amounts[i]);
        }
        System.out.println(allocator.getOptimizationTip(month));
        checkClose(budgets.getBudget("Food", month).getAmount(), 500, "Preview does not modify budgets");
        check(!allocator.applyAllocation(month, 1000, amounts, false), "Cancel allocation");
        check(budgets.getBudgetCount() == 3, "Cancel leaves all budgets unchanged");

        System.out.println("\n--- Edited allocation and confirmation ---");
        amounts[0] = 400;
        amounts[2] = 100;
        System.out.println(allocator.getAllocationWarning(month, 1000, amounts));
        check(allocator.applyAllocation(month, 1000, amounts, true), "Confirm allocation");
        Budget food = budgets.getBudget("Food", month);
        checkClose(food.getAmount(), 400, "Edited food budget");
        checkClose(food.getCarriedAmount(), 30, "Carried amount preserved");
        check(food.isRollover(), "Rollover preference preserved");
        checkClose(budgets.getSpentAmount("Food", month), 25, "Actual expenses preserved");
        check(budgets.getBudgetCount() == 6, "All categories created");
        System.out.printf("Food: RM%.2f base + RM%.2f carried%n", food.getAmount(), food.getCarriedAmount());
        System.out.println(budgets.getAllocationWarning(month));

        System.out.println("\n--- Over-allocation and invalid inputs ---");
        amounts[0] = 600;
        System.out.println(allocator.getAllocationWarning(month, 1000, amounts));
        allocator.applyAllocation(month, 1000, amounts, true);
        checkClose(budgets.getAllocationExcess(month), 130, "Over-allocation allowed with warning");
        amounts[4] = -1;
        try {
            allocator.applyAllocation(month, 2000, amounts, true);
            throw new AssertionError("Negative budget accepted");
        } catch (InvalidBudgetException e) {
            System.out.println(e.getMessage());
        }
        checkClose(budgets.getBudget(BudgetManager.TOTAL, month).getAmount(), 1000, "Invalid input leaves total unchanged");
        checkClose(food.getAmount(), 600, "Invalid input leaves category unchanged");

        System.out.println("\n--- Rounding and zero-spending categories ---");
        double[] rounded = allocator.getRecommendedAmounts(month, 1000.01);
        checkTotal(rounded, 100001);
        System.out.printf("Rounded total: RM%.2f%n", sumCents(rounded) / 100.0);
        TransactionManager smallManager = new TransactionManager();
        SmartBudgetAllocator small = new SmartBudgetAllocator(smallManager,
                new BudgetManager(smallManager, new FinancialSettings()));
        smallManager.addTransaction("EXPENSE", previous.atDay(1), "Food", 1, "Meals");
        smallManager.addTransaction("EXPENSE", previous.atDay(1), "Transport", 1, "Travel");
        smallManager.addTransaction("EXPENSE", previous.atDay(1), "Shopping", 1, "Shopping");
        double[] tiny = small.getRecommendedAmounts(month, 0.01);
        checkTotal(tiny, 1);
        checkClose(tiny[3], 0, "Zero history category receives zero");
        checkClose(tiny[4], 0, "Zero history category receives zero");
        checkTotal(small.getRecommendedAmounts(month, 0), 0);
        check(manager.getTransactionCount() == 7, "Transaction records unchanged");
        System.out.println("All SmartBudgetAllocator tests passed.");
    }

    private static long sumCents(double[] amounts) {
        long total = 0;
        for (int i = 0; i < amounts.length; i++) {
            total += Math.round(amounts[i] * 100);
        }
        return total;
    }

    private static void checkTotal(double[] amounts, long expected) {
        check(sumCents(amounts) == expected, "Exact cent total");
    }

    private static void checkClose(double actual, double expected, String name) {
        check(Math.abs(actual - expected) < 0.000001, name);
    }

    private static void check(boolean condition, String name) {
        if (!condition) {
            throw new AssertionError(name);
        }
    }
}
