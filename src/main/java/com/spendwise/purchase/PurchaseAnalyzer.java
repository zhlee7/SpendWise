package com.spendwise.purchase;

import com.spendwise.budget.FinancialSettings;
import com.spendwise.exception.InvalidAmountException;
import com.spendwise.exception.InvalidPaymentPlanException;
import com.spendwise.survival.PurchaseSimulation;
import com.spendwise.survival.SurvivalPredictor;
import com.spendwise.transaction.TransactionManager;
import java.time.LocalDate;
import java.time.YearMonth;

/**
 * Compares the payment options for a purchase and recommends one.
 */
public class PurchaseAnalyzer {

    private final TransactionManager transactionManager;
    private final SurvivalPredictor predictor;
    private final FinancialSettings settings;
    private final PurchaseSimulation simulation;

    // Constructor: uses Member C's predictor, settings and purchase simulation
    public PurchaseAnalyzer(TransactionManager transactionManager,
                            SurvivalPredictor predictor,
                            FinancialSettings settings) {
        this.transactionManager = transactionManager;
        this.predictor = predictor;
        this.settings = settings;
        this.simulation = new PurchaseSimulation(predictor, settings);
    }

    // Estimate how much money is left each month:
    // this month's income - expected spending for the whole month
    public double estimateMonthlyAvailableFunds() {

        LocalDate today = LocalDate.now();
        double monthlyIncome =
                transactionManager.getMonthlyIncome(YearMonth.from(today));
        double expectedSpending =
                predictor.getAverageDailySpending() * today.lengthOfMonth();

        return Math.max(0, monthlyIncome - expectedSpending);
    }

    // Predict the date the money runs out after paying a certain amount now.
    // Uses Member C's PurchaseSimulation, so the user's include/exclude
    // setting is applied (null = not enough spending data)
    public LocalDate predictSurvivalDate(double paymentNow) throws InvalidAmountException {
        return simulation.getSurvivalDateAfterPurchase(
                paymentNow, settings.getEmergencyReserve());
    }

    // Main analysis method.
    // Set instalmentMonths to 0 if there is no instalment offer.
    // The emergency reserve comes from Member C's FinancialSettings.
    public PurchaseAnalysis analyze(Purchase purchase,
                                    int instalmentMonths,
                                    double instalmentMonthlyPayment,
                                    double monthlyAvailableFunds)
            throws InvalidAmountException, InvalidPaymentPlanException {

        double emergencyReserve = settings.getEmergencyReserve();

        // Validate user input
        if (!Double.isFinite(monthlyAvailableFunds) || monthlyAvailableFunds < 0) {
            throw new InvalidAmountException(
                "Monthly available funds cannot be negative.");
        }

        // Store the payment options in a plain array with a counter
        PaymentOption[] options = new PaymentOption[3];
        int optionCount = 0;

        options[optionCount] = new CashPayment(purchase);
        optionCount++;

        options[optionCount] = new SavingsPlan(purchase);
        optionCount++;

        if (instalmentMonths > 0) {
            // May throw InvalidPaymentPlanException
            options[optionCount] = new InstallmentPlan(
                    purchase, instalmentMonths, instalmentMonthlyPayment);
            optionCount++;
        }

        // Money available now after protecting the emergency reserve
        double availableSavings = predictor.getSpendableBalance(emergencyReserve);

        // Survival date for each option (polymorphism: getUpfrontPayment()
        // returns a different amount for each subclass)
        LocalDate[] survivalDates = new LocalDate[optionCount];

        for (int i = 0; i < optionCount; i++) {
            survivalDates[i] = predictSurvivalDate(options[i].getUpfrontPayment());
        }

        LocalDate currentSurvivalDate = predictSurvivalDate(0);

        PaymentOption recommended = chooseRecommendation(
                options, survivalDates, optionCount,
                availableSavings, monthlyAvailableFunds);

        return new PurchaseAnalysis(purchase, options, survivalDates, optionCount,
                availableSavings, monthlyAvailableFunds,
                currentSurvivalDate, recommended);
    }

    // Business rules for choosing the recommended option
    private PaymentOption chooseRecommendation(PaymentOption[] options,
                                               LocalDate[] survivalDates,
                                               int optionCount,
                                               double availableSavings,
                                               double monthlyAvailableFunds) {

        PaymentOption cash = null;
        PaymentOption savings = null;
        PaymentOption instalment = null;
        LocalDate cashDate = null;
        LocalDate instalmentDate = null;

        for (int i = 0; i < optionCount; i++) {
            if (options[i] instanceof CashPayment) {
                cash = options[i];
                cashDate = survivalDates[i];
            } else if (options[i] instanceof SavingsPlan) {
                savings = options[i];
            } else if (options[i] instanceof InstallmentPlan) {
                instalment = options[i];
                instalmentDate = survivalDates[i];
            }
        }

        // Rule 1: pay cash if affordable and the money still lasts the month
        if (cash != null && cash.isAffordable(availableSavings, monthlyAvailableFunds)
                && lastsUntilMonthEnd(cashDate)) {
            return cash;
        }

        // Rule 2: a 0% instalment that fits the budget is a good deal
        if (instalment != null
                && instalment.isAffordable(availableSavings, monthlyAvailableFunds)
                && instalment.getExtraCost() <= 0.01
                && lastsUntilMonthEnd(instalmentDate)) {
            return instalment;
        }

        // Rule 3: otherwise save first (no extra cost)
        if (savings != null
                && savings.isAffordable(availableSavings, monthlyAvailableFunds)) {
            return savings;
        }

        // Rule 4: last choice is an affordable instalment
        if (instalment != null
                && instalment.isAffordable(availableSavings, monthlyAvailableFunds)) {
            return instalment;
        }

        // Nothing fits the budget
        return null;
    }

    // True if the money is predicted to last until the end of this month
    private boolean lastsUntilMonthEnd(LocalDate survivalDate) {
        if (survivalDate == null) {
            return true; // not enough data, do not block the option
        }
        LocalDate monthEnd = YearMonth.now().atEndOfMonth();
        return !survivalDate.isBefore(monthEnd);
    }
}