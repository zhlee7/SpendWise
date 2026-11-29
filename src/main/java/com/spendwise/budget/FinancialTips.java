/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.spendwise.budget;

import com.spendwise.exception.InvalidAmountException;
import com.spendwise.exception.InvalidBudgetException;
import com.spendwise.survival.SurvivalPredictor;
import com.spendwise.transaction.TransactionManager;
import java.time.YearMonth;
import java.util.Locale;

/**
 * @author 24231510-sketch
 */
public class FinancialTips {

    private static final int MAX_TIPS = 3;
    private static final double EPSILON = 0.0000001;
    private final TransactionManager transactionManager;
    private final BudgetManager budgetManager;
    private final SurvivalPredictor predictor;
    private final FinancialSettings settings;
    private final SavingsGoalProgress savingsProgress;

    public FinancialTips(TransactionManager transactionManager, BudgetManager budgetManager,
            SurvivalPredictor predictor, FinancialSettings settings) {
        this.transactionManager = transactionManager;
        this.budgetManager = budgetManager;
        this.predictor = predictor;
        this.settings = settings;
        savingsProgress = new SavingsGoalProgress(predictor, settings);
    }

    // Return up to three current-month tips in order of priority
    public String[] getTips() throws InvalidBudgetException, InvalidAmountException {
        String[] tips = new String[MAX_TIPS];
        int[] priorities = new int[MAX_TIPS];
        YearMonth month = YearMonth.now();
        double balance = predictor.getBalance();
        double reserve = settings.getEmergencyReserve();
        double projected = predictor.getProjectedEndMonthBalance();
        double spendable = predictor.getSpendableBalance(reserve);
        double dailyLimit = predictor.getRecommendedDailyLimit(reserve);

        // Financial shortages take priority over optional spending
        if (balance < 0) {
            addTip(tips, priorities, 100, String.format(Locale.ROOT,
                    "Your balance is negative by RM%.2f. Pause optional purchases and plan to cover the deficit.",
                    -balance));
        } else if (projected < 0) {
            addTip(tips, priorities, 100, String.format(Locale.ROOT,
                    "You may run short by RM%.2f before month-end. Prioritise essentials and aim to spend no more than RM%.2f per day, or arrange extra funds.",
                    -projected, floorMoney(dailyLimit)));
        } else if (balance < reserve || projected < reserve) {
            double shortage = Math.max(reserve - balance, reserve - projected);
            // A missing forecast must not hide a current reserve shortage
            if (Double.isNaN(shortage)) {
                shortage = reserve - balance;
            }
            addTip(tips, priorities, 95, String.format(Locale.ROOT,
                    "Your emergency reserve is at risk by RM%.2f. Limit optional spending and protect the reserve.",
                    shortage));
        }

        addBudgetTip(BudgetManager.TOTAL, month, tips, priorities);
        String[] categories = transactionManager.getExpenseCategories();
        for (int i = 0; i < categories.length; i++) {
            addBudgetTip(categories[i], month, tips, priorities);
        }

        double remaining = budgetManager.getRemainingBudget(BudgetManager.TOTAL, month);
        if (remaining - spendable > EPSILON) {
            addTip(tips, priorities, 75, budgetManager.getBudgetBalanceWarning(month)
                    + String.format(Locale.ROOT, " Keep total daily spending within RM%.2f where possible.",
                            floorMoney(dailyLimit)));
        }
        if (budgetManager.getAllocationExcess(month) > EPSILON) {
            addTip(tips, priorities, 55, budgetManager.getAllocationWarning(month)
                    + " Review category limits to fit your total budget.");
        }

        String savingsStatus = savingsProgress.getSavingsStatus();
        if (savingsStatus.equals("Additional Funds Needed")) {
            addTip(tips, priorities, 70, savingsProgress.getSavingsTip());
        } else if (savingsStatus.equals("Below Goal")) {
            addTip(tips, priorities, 60, savingsProgress.getSavingsTip());
        } else if (savingsStatus.equals("Not Set")) {
            addTip(tips, priorities, 20, savingsProgress.getSavingsTip());
        }
        if (!predictor.hasSpendingData()) {
            addTip(tips, priorities, 45,
                    "There is no expense data for this month yet. Record your spending before relying on forecasts.");
        }
        if (tips[0] == null) {
            addTip(tips, priorities, 10,
                    "No major budget or savings alerts. Keep recording expenses and review your monthly limits regularly.");
        }

        int count = 0;
        while (count < tips.length && tips[count] != null) {
            count++;
        }
        String[] result = new String[count];
        for (int i = 0; i < count; i++) {
            result[i] = tips[i];
        }
        return result;
    }

    // Use the existing budget alerts and add a practical spending action
    private void addBudgetTip(String category, YearMonth month, String[] tips, int[] priorities)
            throws InvalidBudgetException, InvalidAmountException {
        String status = budgetManager.getBudgetStatus(category, month);
        String alert = budgetManager.getBudgetAlert(category, month);
        boolean total = category.equals(BudgetManager.TOTAL);
        if (status.equals("Overspent")) {
            addTip(tips, priorities, total ? 90 : 85, alert
                    + " Review non-essential expenses before spending more.");
        } else if (status.equals("Budget Used")) {
            addTip(tips, priorities, total ? 88 : 80, alert
                    + " Avoid further optional spending in this budget.");
        } else if (status.equals("Near Limit")) {
            double remaining = budgetManager.getRemainingBudget(category, month);
            double spendable = predictor.getSpendableBalance(settings.getEmergencyReserve());
            double totalRemaining = budgetManager.getRemainingBudget(BudgetManager.TOTAL, month);
            double available = Math.min(remaining, spendable);
            if (!Double.isNaN(totalRemaining)) {
                available = Math.min(available, totalRemaining);
            }
            double daily = floorMoney(available / predictor.getDaysRemaining());
            addTip(tips, priorities, total ? 65 : 50, alert
                    + String.format(Locale.ROOT,
                            " Aim for no more than RM%.2f per day in this budget over the remaining %d days.",
                            daily, predictor.getDaysRemaining()));
        } else if (status.equals("Not Set") && (total || budgetManager.getSpentAmount(category, month) > 0)) {
            addTip(tips, priorities, total ? 40 : 30, alert);
        }
    }

    // Insert higher-priority tips before lower-priority tips
    private void addTip(String[] tips, int[] priorities, int priority, String message) {
        for (int i = 0; i < tips.length; i++) {
            if (tips[i] == null || priority > priorities[i]) {
                for (int j = tips.length - 1; j > i; j--) {
                    tips[j] = tips[j - 1];
                    priorities[j] = priorities[j - 1];
                }
                tips[i] = message;
                priorities[i] = priority;
                return;
            }
        }
    }

    // Round spending limits down to avoid exceeding the available amount
    private double floorMoney(double amount) {
        return Math.floor(amount * 100) / 100;
    }
}

