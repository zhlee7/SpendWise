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
public class AutomaticRolloverTest {

    public static void main(String[] args) throws Exception {
        YearMonth current = YearMonth.now();
        YearMonth second = current.minusMonths(1);
        YearMonth first = current.minusMonths(2);
        TransactionManager manager = new TransactionManager();
        FinancialSettings settings = new FinancialSettings();
        BudgetManager budgets = new BudgetManager(manager, settings);

        manager.addTransaction("EXPENSE", first.atDay(1), "Food", 400, "Meals");
        manager.addTransaction("EXPENSE", first.atDay(2), "Transport", 150, "Travel");
        manager.addTransaction("EXPENSE", first.atDay(3), "Shopping", 180, "Clothes");
        manager.addTransaction("EXPENSE", second.atDay(1), "Food", 400, "Meals");
        int transactionCount = manager.getTransactionCount();
        double balance = manager.getBalance();

        budgets.restoreBudget("Food", first, 500, 0, true);
        budgets.restoreBudget("Transport", first, 200, 0, true);
        budgets.restoreBudget("Shopping", first, 150, 0, true);
        budgets.restoreBudget("Entertainment", first, 100, 0, false);
        budgets.restoreBudget(BudgetManager.TOTAL, first, 1000, 0, true);
        // A manually created next-month budget must keep its base and preference
        budgets.restoreBudget("Transport", second, 250, 0, false);
        Budget manual = budgets.getBudget("Transport", second);

        System.out.println("--- First rollover ---");
        check(budgets.prepareMonth(second), "Prepare second month");
        checkClose(budgets.getBudget("Food", second).getTotalBudget(), 600, "Food total");
        checkClose(manual.getAmount(), 250, "Manual base preserved");
        checkClose(manual.getCarriedAmount(), 50, "Manual record receives carry");
        check(!manual.isRollover(), "Manual preference preserved");
        checkClose(budgets.getBudget("Shopping", second).getCarriedAmount(), 0, "No negative rollover");
        checkClose(budgets.getBudget("Entertainment", second).getTotalBudget(), 100, "Disabled rollover still copies base");
        checkClose(budgets.getBudget(BudgetManager.TOTAL, second).getTotalBudget(), 1270, "Total budget rollover");
        printBudget(budgets, "Food", second);
        printBudget(budgets, "Transport", second);
        printBudget(budgets, "Shopping", second);
        printBudget(budgets, "Entertainment", second);
        printBudget(budgets, BudgetManager.TOTAL, second);

        System.out.println("\n--- Accumulation and repeat protection ---");
        check(budgets.prepareCurrentMonth(), "Prepare current month");
        checkClose(budgets.getBudget("Food", current).getTotalBudget(), 700, "Accumulated rollover");
        checkClose(budgets.getBudget("Transport", current).getTotalBudget(), 250, "Disabled rollover stops next transfer");
        checkClose(budgets.getBudget(BudgetManager.TOTAL, current).getTotalBudget(), 1870, "Total accumulates independently");
        int count = budgets.getBudgetCount();
        check(!budgets.prepareCurrentMonth(), "Same month is not processed twice");
        check(budgets.getBudgetCount() == count, "No duplicate records");
        printBudget(budgets, "Food", current);
        printBudget(budgets, "Transport", current);

        System.out.println("\n--- Simulated restart ---");
        budgets.setBudget("Food", current, 550);
        budgets.removeBudget("Shopping", current);
        BudgetManager restored = new BudgetManager(manager, settings);
        Budget[] saved = budgets.getBudgets();
        for (int i = 0; i < saved.length; i++) {
            Budget b = saved[i];
            restored.restoreBudget(b.getCategory(), b.getMonth(), b.getAmount(),
                    b.getCarriedAmount(), b.isRollover());
        }
        restored.restoreLastPreparedMonth(budgets.getLastPreparedMonth());
        check(!restored.prepareCurrentMonth(), "Restart skips prepared month");
        checkClose(restored.getBudget("Food", current).getTotalBudget(), 750, "Manual edit preserved");
        check(restored.getBudget("Shopping", current) == null, "Deleted budget stays deleted");
        check(restored.getBudgetCount() == saved.length, "No duplicate records after restart");
        printBudget(restored, "Food", current);
        System.out.println("Last prepared month: " + restored.getLastPreparedMonth());

        System.out.println("\n--- Catch up after missed months ---");
        BudgetManager missed = new BudgetManager(manager, settings);
        missed.restoreBudget("Food", first, 500, 0, true);
        missed.prepareCurrentMonth();
        checkClose(missed.getBudget("Food", current).getTotalBudget(), 700, "Missed months processed in order");
        printBudget(missed, "Food", current);
        BudgetManager empty = new BudgetManager(manager, settings);
        empty.prepareCurrentMonth();
        check(empty.getBudgetCount() == 0, "No budgets created without a previous budget");

        System.out.println("\n--- Invalid future month ---");
        try {
            restored.prepareMonth(current.plusMonths(1));
            throw new AssertionError("Future month accepted");
        } catch (InvalidBudgetException e) {
            System.out.println(e.getMessage());
        }
        check(manager.getTransactionCount() == transactionCount, "Transactions unchanged");
        checkClose(manager.getBalance(), balance, "Real balance unchanged");
        System.out.println("All AutomaticRollover tests passed.");
    }

    private static void printBudget(BudgetManager manager, String category, YearMonth month)
            throws InvalidBudgetException {
        Budget budget = manager.getBudget(category, month);
        System.out.printf("%s %s: RM%.2f base + RM%.2f carried = RM%.2f%n",
                month, category, budget.getAmount(), budget.getCarriedAmount(), budget.getTotalBudget());
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void checkClose(double actual, double expected, String message) {
        check(Math.abs(actual - expected) < 0.000001,
                message + ": expected " + expected + ", actual " + actual);
    }
}

