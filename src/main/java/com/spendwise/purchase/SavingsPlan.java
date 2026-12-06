package com.spendwise.purchase;

/**
 * Save money first, then buy the item later.
 * @author irene
 */
public class SavingsPlan extends PaymentOption {

    // Constructor
    public SavingsPlan(Purchase purchase) {
        super(purchase);
    }

    @Override
    public String getName() {
        return "Savings Plan";
    }

    @Override
    public double calculateTotalCost() {
        return purchase.getPrice();
    }

    // Nothing is paid now
    @Override
    public double getUpfrontPayment() {
        return 0;
    }

    // Saving is voluntary, so there is no fixed monthly payment
    @Override
    public double getMonthlyCommitment() {
        return 0;
    }

    // Amount still needed after using current savings
    public double getAmountNeeded(double availableSavings) {
        return Math.max(0, purchase.getPrice() - availableSavings);
    }

    // Number of months needed to save the remaining amount
    // Returns -1 if the user cannot save any money each month
    public int getMonthsToSave(double availableSavings,
                               double monthlyAvailableFunds) {

        double amountNeeded = getAmountNeeded(availableSavings);

        if (amountNeeded == 0) {
            return 0;
        }

        if (monthlyAvailableFunds <= 0) {
            return -1;
        }

        return (int) Math.ceil(amountNeeded / monthlyAvailableFunds);
    }

    // Affordable if the user can save something every month
    @Override
    public boolean isAffordable(double availableSavings,
                                double monthlyAvailableFunds) {
        return getMonthsToSave(availableSavings, monthlyAvailableFunds) >= 0;
    }

    @Override
    public String getSummary(double availableSavings,
                             double monthlyAvailableFunds) {

        int months = getMonthsToSave(availableSavings, monthlyAvailableFunds);

        if (months == 0) {
            return "You already have enough savings. No need to wait.";
        }

        if (months < 0) {
            return "Not possible right now. You have no money left to save each month.";
        }

        return String.format(
            "Save RM %.2f per month for %d month(s) to cover the remaining RM %.2f.",
            monthlyAvailableFunds, months, getAmountNeeded(availableSavings));
    }
}