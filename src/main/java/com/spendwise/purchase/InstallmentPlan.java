package com.spendwise.purchase;

import com.spendwise.exception.InvalidPaymentPlanException;

/**
 * Pay for the item in fixed monthly instalments.
 * @author irene
 */
public class InstallmentPlan extends PaymentOption {

    private final int months;
    private final double monthlyPayment;

    // Constructor
    public InstallmentPlan(Purchase purchase, int months, double monthlyPayment)
            throws InvalidPaymentPlanException {

        super(purchase);

        // Validate number of months
        if (months <= 0 || months > 60) {
            throw new InvalidPaymentPlanException(
                "Instalment duration must be between 1 and 60 months.");
        }

        // Validate monthly payment
        if (!Double.isFinite(monthlyPayment) || monthlyPayment <= 0) {
            throw new InvalidPaymentPlanException(
                "Monthly payment must be greater than RM0.");
        }

        // Total instalments cannot be less than the item price
        // (0.01 allows for rounding)
        if (monthlyPayment * months < purchase.getPrice() - 0.01) {
            throw new InvalidPaymentPlanException(
                "Total instalments cannot be lower than the item price.");
        }

        this.months = months;
        this.monthlyPayment = monthlyPayment;
    }

    // Getter methods
    public int getMonths() {
        return months;
    }

    public double getMonthlyPayment() {
        return monthlyPayment;
    }

    @Override
    public String getName() {
        return "Instalment Plan";
    }

    @Override
    public double calculateTotalCost() {
        return monthlyPayment * months;
    }

    // The first instalment is paid now
    @Override
    public double getUpfrontPayment() {
        return monthlyPayment;
    }

    @Override
    public double getMonthlyCommitment() {
        return monthlyPayment;
    }

    // Affordable only if the first payment can be paid now
    // and every monthly payment fits the monthly budget
    @Override
    public boolean isAffordable(double availableSavings,
                                double monthlyAvailableFunds) {
        return monthlyPayment <= availableSavings
                && monthlyPayment <= monthlyAvailableFunds;
    }

    @Override
    public String getSummary(double availableSavings,
                             double monthlyAvailableFunds) {

        String costText = String.format(
            "RM%,.2f x %d months = RM%,.2f (RM%,.2f extra).",
            monthlyPayment, months, calculateTotalCost(), getExtraCost());

        if (isAffordable(availableSavings, monthlyAvailableFunds)) {
            return "Affordable. " + costText;
        }

        if (monthlyPayment > availableSavings) {
            return String.format(
                "Not affordable. %s You need RM%,.2f more now for the first payment.",
                costText, monthlyPayment - availableSavings);
        }

        return String.format(
            "Not affordable. %s Each payment is RM%,.2f over your monthly budget.",
            costText, monthlyPayment - monthlyAvailableFunds);
    }
}