package com.spendwise.purchase;

/**
 * Pay the full price immediately.
 * @author irene
 */
public class CashPayment extends PaymentOption {

    // Constructor
    public CashPayment(Purchase purchase) {
        super(purchase);
    }

    @Override
    public String getName() {
        return "Cash Payment";
    }

    @Override
    public double calculateTotalCost() {
        return purchase.getPrice();
    }

    @Override
    public double getUpfrontPayment() {
        return purchase.getPrice();
    }

    @Override
    public double getMonthlyCommitment() {
        return 0;
    }

    // Affordable only if savings (after protecting the emergency reserve)
    // can cover the full price
    @Override
    public boolean isAffordable(double availableSavings,
                                double monthlyAvailableFunds) {
        return availableSavings >= purchase.getPrice();
    }

    @Override
    public String getSummary(double availableSavings,
                             double monthlyAvailableFunds) {

        if (isAffordable(availableSavings, monthlyAvailableFunds)) {
            return String.format(
                "Affordable. You can pay RM %.2f now and keep RM %.2f in savings.",
                purchase.getPrice(), availableSavings - purchase.getPrice());
        }

        return String.format(
            "Not affordable. You only have RM %.2f available, RM %.2f short.",
            availableSavings, purchase.getPrice() - availableSavings);
    }
}