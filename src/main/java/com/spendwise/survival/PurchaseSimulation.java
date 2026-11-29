/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.spendwise.survival;

import com.spendwise.exception.InvalidAmountException;
import com.spendwise.budget.FinancialSettings;
import java.time.LocalDate;

/**
 * @author 24231510-sketch
 */
public class PurchaseSimulation {

    private final SurvivalPredictor predictor;

    private final FinancialSettings settings;

    public PurchaseSimulation(SurvivalPredictor predictor) {
        this(predictor, new FinancialSettings());
    }

    public PurchaseSimulation(SurvivalPredictor predictor, FinancialSettings settings) {
        this.predictor = predictor;
        this.settings = settings;
    }

    // Calculate balance after a hypothetical payment
    public double getBalanceAfterPurchase(double payment)
            throws InvalidAmountException {

        validatePayment(payment);
        return predictor.getBalance() - payment;
    }

    // Calculate spendable balance after purchase
    public double getSpendableBalanceAfterPurchase(double payment, double emergencyReserve)
            throws InvalidAmountException {

        return predictor.getSpendableBalance(getBalanceAfterPurchase(payment), emergencyReserve);
    }

    // Choose whether to include the payment in the spending average
    public double getAverageDailySpendingAfterPurchase(double payment, boolean includeInAverage)
            throws InvalidAmountException {

        validatePayment(payment);

        if (includeInAverage) {
            return predictor.getAverageDailySpending(payment);
        }

        return predictor.getAverageDailySpending();
    }

    // Calculate survival days after purchase
    public double getSurvivalDaysAfterPurchase(double payment, double emergencyReserve)
            throws InvalidAmountException {

        return getSurvivalDaysAfterPurchase(payment, emergencyReserve, settings.getIncludeInAverage());
    }

    public double getSurvivalDaysAfterPurchase(double payment, double emergencyReserve, boolean includeInAverage)
            throws InvalidAmountException {

        double averageSpending = getAverageDailySpendingAfterPurchase(payment, includeInAverage);
        return predictor.getSurvivalDays(getBalanceAfterPurchase(payment), emergencyReserve, averageSpending);
    }

    // Calculate survival date after purchase
    public LocalDate getSurvivalDateAfterPurchase(double payment, double emergencyReserve)
            throws InvalidAmountException {

        return getSurvivalDateAfterPurchase(payment, emergencyReserve, settings.getIncludeInAverage());
    }

    public LocalDate getSurvivalDateAfterPurchase(double payment, double emergencyReserve, boolean includeInAverage)
            throws InvalidAmountException {

        double averageSpending = getAverageDailySpendingAfterPurchase(payment, includeInAverage);
        return predictor.getSurvivalDate(getBalanceAfterPurchase(payment), emergencyReserve, averageSpending);
    }

    // Calculate daily spending limit after purchase
    public double getDailyLimitAfterPurchase(double payment, double emergencyReserve)
            throws InvalidAmountException {

        return predictor.getRecommendedDailyLimit(getBalanceAfterPurchase(payment), emergencyReserve);
    }

    // Calculate projected month-end balance after purchase
    public double getProjectedBalanceAfterPurchase(double payment)
            throws InvalidAmountException {

        return getProjectedBalanceAfterPurchase(payment, settings.getIncludeInAverage());
    }

    public double getProjectedBalanceAfterPurchase(double payment, boolean includeInAverage)
            throws InvalidAmountException {

        double averageSpending = getAverageDailySpendingAfterPurchase(payment, includeInAverage);
        return predictor.getProjectedEndMonthBalance(getBalanceAfterPurchase(payment), averageSpending);
    }

    // Calculate projected shortfall after purchase
    public double getProjectedShortfallAfterPurchase(double payment)
            throws InvalidAmountException {

        return getProjectedShortfallAfterPurchase(payment, settings.getIncludeInAverage());
    }

    public double getProjectedShortfallAfterPurchase(double payment, boolean includeInAverage)
            throws InvalidAmountException {

        double averageSpending = getAverageDailySpendingAfterPurchase(payment, includeInAverage);
        return predictor.getProjectedShortfall(getBalanceAfterPurchase(payment), averageSpending);
    }

    // Determine financial risk after purchase
    public String getFinancialStatusAfterPurchase(double payment, double emergencyReserve)
            throws InvalidAmountException {

        return getFinancialStatusAfterPurchase(payment, emergencyReserve, settings.getIncludeInAverage());
    }

    public String getFinancialStatusAfterPurchase(double payment, double emergencyReserve, boolean includeInAverage)
            throws InvalidAmountException {

        double averageSpending = getAverageDailySpendingAfterPurchase(payment, includeInAverage);
        return predictor.getFinancialStatus(getBalanceAfterPurchase(payment), emergencyReserve, averageSpending);
    }

    // Calculate purchase as a percentage of current balance
    public double getPurchasePercentage(double payment)
            throws InvalidAmountException {

        validatePayment(payment);
        double balance = predictor.getBalance();

        if (balance <= 0) {
            return Double.NaN;
        }

        return payment / balance * 100;
    }

    // Calculate the decrease in survival days
    public double getSurvivalDaysLost(double payment, double emergencyReserve, boolean includeInAverage)
            throws InvalidAmountException {

        return predictor.getSurvivalDays(emergencyReserve)
                - getSurvivalDaysAfterPurchase(payment, emergencyReserve, includeInAverage);
    }

    // Calculate the decrease in daily spending limit
    public double getDailyLimitReduction(double payment, double emergencyReserve)
            throws InvalidAmountException {

        return predictor.getRecommendedDailyLimit(emergencyReserve)
                - getDailyLimitAfterPurchase(payment, emergencyReserve);
    }

    // Calculate estimated living expenses for the rest of the month
    public double getRemainingLivingExpenses(double payment, boolean includeInAverage)
            throws InvalidAmountException {

        double averageSpending = getAverageDailySpendingAfterPurchase(payment, includeInAverage);

        if (averageSpending == 0) {
            return Double.NaN;
        }

        return averageSpending * predictor.getDaysRemaining();
    }

    // Calculate the emergency reserve shortfall immediately after purchase
    public double getImmediateReserveShortfall(double payment, double emergencyReserve)
            throws InvalidAmountException {

        double balanceAfterPurchase = getBalanceAfterPurchase(payment);
        predictor.getSpendableBalance(balanceAfterPurchase, emergencyReserve);

        return Math.min(emergencyReserve, Math.max(0, emergencyReserve - balanceAfterPurchase));
    }

    // Calculate the estimated emergency reserve shortfall at month-end
    public double getProjectedReserveShortfall(double payment, double emergencyReserve, boolean includeInAverage)
            throws InvalidAmountException {

        double immediateShortfall = getImmediateReserveShortfall(payment, emergencyReserve);
        double projectedBalance = getProjectedBalanceAfterPurchase(payment, includeInAverage);

        if (immediateShortfall == emergencyReserve) {
            return emergencyReserve;
        }

        if (Double.isNaN(projectedBalance)) {
            return Double.NaN;
        }

        return Math.min(emergencyReserve, Math.max(0, emergencyReserve - projectedBalance));
    }

    // Calculate extra emergency reserve used by the purchase itself
    public double getReserveUsedByPurchase(double payment, double emergencyReserve)
            throws InvalidAmountException {

        return getImmediateReserveShortfall(payment, emergencyReserve)
                - getImmediateReserveShortfall(0, emergencyReserve);
    }

    // Calculate the maximum purchase amount under the chosen spending mode
    public double getAffordablePurchaseAmount(double emergencyReserve, boolean includeInAverage)
            throws InvalidAmountException {

        predictor.getSpendableBalance(emergencyReserve);

        if (predictor.getBalance() <= emergencyReserve) {
            return 0;
        }

        if (!predictor.hasSpendingData()) {
            return Double.NaN;
        }

        double amount = predictor.getProjectedEndMonthBalance() - emergencyReserve;

        if (includeInAverage) {
            double daysElapsed = LocalDate.now().getDayOfMonth();
            amount = amount / (1 + predictor.getDaysRemaining() / daysElapsed);
        }

        // Round down to avoid exceeding the estimated limit
        return Math.floor(Math.max(0, amount) * 100) / 100;
    }

    // Calculate the decrease in projected month-end balance
    public double getProjectedBalanceReduction(double payment, boolean includeInAverage)
            throws InvalidAmountException {

        return predictor.getProjectedEndMonthBalance()
                - getProjectedBalanceAfterPurchase(payment, includeInAverage);
    }

    // Calculate the projected buffer above the emergency reserve
    public double getProjectedBuffer(double payment, double emergencyReserve, boolean includeInAverage)
            throws InvalidAmountException {

        predictor.getSpendableBalance(emergencyReserve);
        return getProjectedBalanceAfterPurchase(payment, includeInAverage) - emergencyReserve;
    }

    // Provide a basic suggestion based on the simulated payment
    public String getPurchaseSuggestion(double payment, double emergencyReserve, boolean includeInAverage)
            throws InvalidAmountException {

        double balanceAfterPurchase = getBalanceAfterPurchase(payment);
        double affordableAmount = getAffordablePurchaseAmount(emergencyReserve, includeInAverage);
        double projectedBuffer = getProjectedBuffer(payment, emergencyReserve, includeInAverage);

        if (balanceAfterPurchase < 0) {
            return String.format("You need RM%.2f more to make this payment.", -balanceAfterPurchase);
        } else if (balanceAfterPurchase < emergencyReserve) {
            return String.format("Your emergency reserve would be short by RM%.2f immediately.",
                    getImmediateReserveShortfall(payment, emergencyReserve));
        } else if (Double.isNaN(affordableAmount)) {
            return "Record more spending before estimating a safe purchase amount.";
        } else if (projectedBuffer < 0) {
            if (payment > affordableAmount && affordableAmount > 0) {
                return String.format("Consider reducing the purchase cost by RM%.2f or postponing it.",
                        payment - affordableAmount);
            }
            return "Avoid additional purchases and review your daily spending. Your projected reserve is not protected.";
        } else if (Double.isNaN(projectedBuffer)) {
            return "There is not enough spending data for a month-end prediction.";
        } else {
            return String.format("Your estimated month-end buffer above the reserve is RM%.2f. Review any upcoming bills before buying.",
                    projectedBuffer);
        }
    }

    // Validate hypothetical payment
    private void validatePayment(double payment) throws InvalidAmountException {

        if (Double.isNaN(payment)) {
            throw new InvalidAmountException("Please enter a valid monetary amount.");
        }

        if (Double.isInfinite(payment)) {
            throw new InvalidAmountException("Please enter a finite amount.");
        }

        if (payment < 0) {
            throw new InvalidAmountException("Payment cannot be negative. Enter RM0 or above.");
        }
    }
}
