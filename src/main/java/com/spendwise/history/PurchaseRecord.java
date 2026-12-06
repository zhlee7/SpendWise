package com.spendwise.history;

/**
 * @author eeling
 */
public class PurchaseRecord {

    // Instance variables
    private String date;
    private String itemName;
    private double price;
    private String cashResult;
    private String savingResult;
    private String installmentResult;
    private String recommendation;
    private String category;
    private String aiAdvice;
    private String advisorUsed;

    // Original constructor for backward compatibility
    public PurchaseRecord(
            String date,
            String itemName,
            double price,
            String cashResult,
            String savingResult,
            String installmentResult,
            String recommendation) {

        this(date, itemName, price,
                cashResult, savingResult,
                installmentResult, recommendation,
                "Unknown", "", "");
    }

    // New constructor
    public PurchaseRecord(
            String date,
            String itemName,
            double price,
            String cashResult,
            String savingResult,
            String installmentResult,
            String recommendation,
            String category,
            String aiAdvice,
            String advisorUsed) {

        this.date = date;
        this.itemName = itemName;
        this.price = price;
        this.cashResult = cashResult;
        this.savingResult = savingResult;
        this.installmentResult = installmentResult;
        this.recommendation = recommendation;
        this.category = category;
        this.aiAdvice = aiAdvice;
        this.advisorUsed = advisorUsed;
    }

    // Existing getter methods
    public String getDate() {
        return date;
    }

    public String getItemName() {
        return itemName;
    }

    public double getPrice() {
        return price;
    }

    public String cashResult() {
        return cashResult;
    }

    public String savingResult() {
        return savingResult;
    }

    public String installmentResult() {
        return installmentResult;
    }

    public String recommendation() {
        return recommendation;
    }

    public String getCategory() {
        return category;
    }

    public String getAiAdvice() {
        return aiAdvice;
    }

    public String getAdvisorUsed() {
        return advisorUsed;
    }
}
