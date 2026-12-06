package com.spendwise.purchase;

import com.spendwise.history.PurchaseRecord;
import java.time.LocalDate;

/**
 * Stores the full result of one purchase analysis.
 * @author irene
 */
public class PurchaseAnalysis {

    private final Purchase purchase;
    private final PaymentOption[] options;
    private final LocalDate[] survivalDates;
    private final int optionCount;
    private final double availableSavings;
    private final double monthlyAvailableFunds;
    private final LocalDate currentSurvivalDate;
    private final PaymentOption recommendedOption;
    private final LocalDate analysisDate;
    private final boolean enoughData;   // false = no spending data, no recommendation

    // Constructor
    public PurchaseAnalysis(Purchase purchase,
                            PaymentOption[] options,
                            LocalDate[] survivalDates,
                            int optionCount,
                            double availableSavings,
                            double monthlyAvailableFunds,
                            LocalDate currentSurvivalDate,
                            PaymentOption recommendedOption) {
        this(purchase, options, survivalDates, optionCount, availableSavings,
                monthlyAvailableFunds, currentSurvivalDate, recommendedOption, true);
    }

    public PurchaseAnalysis(Purchase purchase,
                            PaymentOption[] options,
                            LocalDate[] survivalDates,
                            int optionCount,
                            double availableSavings,
                            double monthlyAvailableFunds,
                            LocalDate currentSurvivalDate,
                            PaymentOption recommendedOption,
                            boolean enoughData) {

        this.enoughData = enoughData;
        this.purchase = purchase;
        this.options = options;
        this.survivalDates = survivalDates;
        this.optionCount = optionCount;
        this.availableSavings = availableSavings;
        this.monthlyAvailableFunds = monthlyAvailableFunds;
        this.currentSurvivalDate = currentSurvivalDate;
        this.recommendedOption = recommendedOption;
        this.analysisDate = LocalDate.now();
    }

    // Getter methods
    public boolean hasEnoughData() {
        return enoughData;
    }

    public Purchase getPurchase() {
        return purchase;
    }

    public int getOptionCount() {
        return optionCount;
    }

    public PaymentOption getOption(int index) {
        if (index < 0 || index >= optionCount) {
            throw new IndexOutOfBoundsException("Invalid option index.");
        }
        return options[index];
    }

    // Survival date after choosing this option (null = not enough data)
    public LocalDate getSurvivalDate(int index) {
        if (index < 0 || index >= optionCount) {
            throw new IndexOutOfBoundsException("Invalid option index.");
        }
        return survivalDates[index];
    }

    public double getAvailableSavings() {
        return availableSavings;
    }

    public double getMonthlyAvailableFunds() {
        return monthlyAvailableFunds;
    }

    public LocalDate getCurrentSurvivalDate() {
        return currentSurvivalDate;
    }

    public PaymentOption getRecommendedOption() {
        return recommendedOption;
    }

    public LocalDate getAnalysisDate() {
        return analysisDate;
    }

    // Find the result text of one option type, e.g. CashPayment
    private String getSummaryOf(String optionName) {
        for (int i = 0; i < optionCount; i++) {
            if (options[i].getName().equals(optionName)) {
                return options[i].getSummary(availableSavings, monthlyAvailableFunds)
                        + " Money lasts until: " + formatDate(survivalDates[i]);
            }
        }
        return "Not analysed.";
    }

    // Text shown for a survival date
    public static String formatDate(LocalDate date) {
        if (date == null) {
            return "not enough spending data";
        }
        return date.toString();
    }

    // Recommendation text
    public String getRecommendationText() {
        if (!enoughData) {
            return "No recommendation yet. Record a few expenses first so your spending can be predicted.";
        }
        if (recommendedOption == null) {
            return "Not recommended to buy now. None of the options fit your budget.";
        }
        return "Recommended: " + recommendedOption.getName();
    }

    // Convert to Member B's PurchaseRecord (no AI advice)
    public PurchaseRecord toPurchaseRecord() {
        return toPurchaseRecord("", "");
    }

    // Convert to Member B's PurchaseRecord, including the advice shown to the user
    public PurchaseRecord toPurchaseRecord(String aiAdvice, String advisorUsed) {
        return new PurchaseRecord(
            analysisDate.toString(),
            purchase.getItemName(),
            purchase.getPrice(),
            getSummaryOf("Cash Payment"),
            getSummaryOf("Savings Plan"),
            getSummaryOf("Instalment Plan"),
            getRecommendationText(),
            purchase.getCategory(),
            aiAdvice == null ? "" : aiAdvice,
            advisorUsed == null ? "" : advisorUsed
        );
    }
}
