/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.spendwise.budget;

import com.spendwise.exception.InvalidBudgetException;
import java.time.YearMonth;

/**
 * @author 24231510-sketch
 */
public class Budget {

    private final String category;
    private final YearMonth month;
    private double amount;
    private double carriedAmount;
    private boolean rollover;

    // Create a new budget
    public Budget(String category, YearMonth month, double amount)
            throws InvalidBudgetException {
        this(category, month, amount, 0, false);
    }

    // Create or restore a budget with carried-forward funds
    public Budget(String category, YearMonth month, double amount,
            double carriedAmount, boolean rollover) throws InvalidBudgetException {

        if (category == null || category.trim().isEmpty()
                || category.contains("|") || category.contains("\n")
                || category.contains("\r")) {
            throw new InvalidBudgetException("Please enter a valid budget category.");
        }

        if (month == null) {
            throw new InvalidBudgetException("Please select a budget month.");
        }

        validateAmount(amount);
        validateAmount(carriedAmount);

        if (!Double.isFinite(amount + carriedAmount)) {
            throw new InvalidBudgetException("Total budget must be a finite amount.");
        }

        this.category = category.trim();
        this.month = month;
        this.amount = amount;
        this.carriedAmount = carriedAmount;
        this.rollover = rollover;
    }

    public String getCategory() {
        return category;
    }

    public YearMonth getMonth() {
        return month;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) throws InvalidBudgetException {
        validateAmount(amount);

        if (!Double.isFinite(amount + carriedAmount)) {
            throw new InvalidBudgetException("Total budget must be a finite amount.");
        }

        this.amount = amount;
    }

    public double getCarriedAmount() {
        return carriedAmount;
    }

    // Update carried funds only when BudgetManager prepares a new month
    void setCarriedAmount(double carriedAmount) throws InvalidBudgetException {
        validateAmount(carriedAmount);
        if (!Double.isFinite(amount + carriedAmount)) {
            throw new InvalidBudgetException("Total budget must be a finite amount.");
        }
        this.carriedAmount = carriedAmount;
    }

    // Calculate the available budget for this month
    public double getTotalBudget() {
        return amount + carriedAmount;
    }

    public boolean isRollover() {
        return rollover;
    }

    public void setRollover(boolean rollover) {
        this.rollover = rollover;
    }

    // Validate budget amount
    private void validateAmount(double amount) throws InvalidBudgetException {
        if (!Double.isFinite(amount)) {
            throw new InvalidBudgetException("Please enter a finite budget amount.");
        }

        if (amount < 0) {
            throw new InvalidBudgetException("Budget cannot be negative. Enter RM0 or above.");
        }
    }
}