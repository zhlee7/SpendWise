package com.spendwise.purchase;

/**
 * Abstract parent class for the different ways to pay for a purchase.
 * @author irene
 */
public abstract class PaymentOption {

    protected final Purchase purchase;

    // Constructor
    public PaymentOption(Purchase purchase) {
        this.purchase = purchase;
    }

    public Purchase getPurchase() {
        return purchase;
    }

    // Abstract methods: each payment option calculates these differently
    public abstract String getName();

    // Total amount the user pays in the end
    public abstract double calculateTotalCost();

    // Money that leaves the user's balance right now
    public abstract double getUpfrontPayment();

    // Fixed amount the user must pay or save every month
    public abstract double getMonthlyCommitment();

    // Check whether this option is affordable for the user
    public abstract boolean isAffordable(double availableSavings,
                                         double monthlyAvailableFunds);

    // Short explanation of the result
    public abstract String getSummary(double availableSavings,
                                      double monthlyAvailableFunds);

    // Shared method: extra money paid compared with the original price
    public double getExtraCost() {
        return calculateTotalCost() - purchase.getPrice();
    }
}