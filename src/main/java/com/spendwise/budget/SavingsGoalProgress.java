/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.spendwise.budget;

import com.spendwise.exception.InvalidAmountException;
import com.spendwise.survival.SurvivalPredictor;
import java.util.Locale;

/**
 * @author 24231510-sketch
 */
public class SavingsGoalProgress {

    private final SurvivalPredictor predictor;
    private final FinancialSettings settings;

    public SavingsGoalProgress(SurvivalPredictor predictor, FinancialSettings settings) {
        this.predictor = predictor;
        this.settings = settings;
    }

    public double getSavingsGoal() {
        return settings.getSavingsGoal();
    }

    public boolean hasSavingsGoal() {
        return getSavingsGoal() > 0;
    }

    // Estimate available savings after protecting the emergency reserve
    public double getEstimatedSavings() throws InvalidAmountException {
        double projected = predictor.getProjectedEndMonthBalance();
        return Math.max(0, projected - settings.getEmergencyReserve());
    }

    // Return NaN when the goal or spending data is missing
    public double getProgressPercentage() throws InvalidAmountException {
        if (!hasSavingsGoal()) {
            return Double.NaN;
        }
        return getEstimatedSavings() / getSavingsGoal() * 100;
    }

    public double getSavingsShortfall() throws InvalidAmountException {
        if (!hasSavingsGoal()) {
            return Double.NaN;
        }
        return Math.max(0, getSavingsGoal() - getEstimatedSavings());
    }

    // Include any projected debt or reserve shortage in the required reduction
    public double getRequiredDailyReduction() throws InvalidAmountException {
        if (!hasSavingsGoal()) {
            return Double.NaN;
        }
        double target = getSavingsGoal() + settings.getEmergencyReserve();
        double projected = predictor.getProjectedEndMonthBalance();
        return Math.max(0, target - projected) / predictor.getDaysRemaining();
    }

    // Extra funds required even if no more money is spent this month
    public double getAdditionalFundsNeeded() {
        if (!hasSavingsGoal()) {
            return Double.NaN;
        }
        return Math.max(0, getSavingsGoal() + settings.getEmergencyReserve()
                - predictor.getBalance());
    }

    public String getSavingsStatus() throws InvalidAmountException {
        if (!hasSavingsGoal()) {
            return "Not Set";
        }
        double savings = getEstimatedSavings();
        if (Double.isNaN(savings)) {
            return "Insufficient Data";
        } else if (savings >= getSavingsGoal() - 0.0000001) {
            return "On Track";
        } else if (getAdditionalFundsNeeded() > 0.0000001) {
            return "Additional Funds Needed";
        }
        return "Below Goal";
    }

    // Explain the projected savings and suggest a realistic action
    public String getSavingsTip() throws InvalidAmountException {
        String status = getSavingsStatus();
        if (status.equals("Not Set")) {
            return "Set a monthly savings goal to track your estimated progress.";
        } else if (status.equals("Insufficient Data")) {
            return "Record your expenses before estimating monthly savings.";
        } else if (status.equals("On Track")) {
            return String.format(Locale.ROOT,
                    "Estimated savings of RM%.2f meet your RM%.2f goal. Maintain your spending plan.",
                    getEstimatedSavings(), getSavingsGoal());
        } else if (status.equals("Additional Funds Needed")) {
            return String.format(Locale.ROOT,
                    "Estimated savings are RM%.2f below your goal. Even with no further spending, "
                    + "you need at least RM%.2f in extra funds to meet your goal and protect your reserve. "
                    + "Review the goal or plan additional income.",
                    getSavingsShortfall(), Math.ceil(getAdditionalFundsNeeded() * 100) / 100);
        }
        double reduction = Math.ceil(getRequiredDailyReduction() * 100) / 100;
        return String.format(Locale.ROOT,
                "Estimated savings are RM%.2f below your goal. Reduce average daily spending by "
                + "about RM%.2f over the remaining %d days, assuming no additional income.",
                getSavingsShortfall(), reduction, predictor.getDaysRemaining());
    }
}
