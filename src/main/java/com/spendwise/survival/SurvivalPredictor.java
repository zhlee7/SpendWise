/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.spendwise.survival;

import com.spendwise.transaction.TransactionManager;
import com.spendwise.exception.InvalidAmountException;
import java.time.LocalDate;

public class SurvivalPredictor {

    private final TransactionManager transactionManager;

    public SurvivalPredictor(TransactionManager transactionManager) {
        this.transactionManager = transactionManager;
    }

    // Get current balance
    public double getBalance() {
        return transactionManager.getBalance();
    }

    // Get average daily spending
    public double getAverageDailySpending() {
        return transactionManager.getAverageDailySpending();
    }

    // Check if there is spending data for this month
    public boolean hasSpendingData() {
        return getAverageDailySpending() > 0;
    }

    // Calculate remaining days of the month
    public int getDaysRemaining() {
        LocalDate today = LocalDate.now();

        return today.lengthOfMonth() - today.getDayOfMonth();
    }

    // Calculate spendable balance
    public double getSpendableBalance(double emergencyReserve)
            throws InvalidAmountException {

        return getSpendableBalance(getBalance(), emergencyReserve);
    }

    // Calculate spendable balance for a given balance
    public double getSpendableBalance(double balance, double emergencyReserve)
            throws InvalidAmountException {

        validateBalance(balance);
        validateEmergencyReserve(emergencyReserve);

        return Math.max(0, balance - emergencyReserve);
    }

    // Calculate recommended daily spending limit
    public double getRecommendedDailyLimit(double emergencyReserve)
            throws InvalidAmountException {

        return getRecommendedDailyLimit(getBalance(), emergencyReserve);
    }

    public double getRecommendedDailyLimit(double balance, double emergencyReserve)
            throws InvalidAmountException {

        double spendableBalance = getSpendableBalance(balance, emergencyReserve);
        int daysRemaining = getDaysRemaining();

        if (daysRemaining == 0) {
            return 0;
        }

        return spendableBalance / daysRemaining;
    }

    // Calculate estimated survival days
    public double getSurvivalDays(double emergencyReserve)
            throws InvalidAmountException {

        return getSurvivalDays(getBalance(), emergencyReserve);
    }

    public double getSurvivalDays(double balance, double emergencyReserve)
            throws InvalidAmountException {

        double spendableBalance = getSpendableBalance(balance, emergencyReserve);
        double averageSpending = getAverageDailySpending();

        if (spendableBalance <= 0) {
            return 0;
        }

        if (averageSpending == 0) {
            return Double.NaN;
        }

        return spendableBalance / averageSpending;
    }

    // Calculate estimated survival date
    public LocalDate getSurvivalDate(double emergencyReserve)
            throws InvalidAmountException {

        return getSurvivalDate(getBalance(), emergencyReserve);
    }

    public LocalDate getSurvivalDate(double balance, double emergencyReserve)
            throws InvalidAmountException {

        double survivalDays = getSurvivalDays(balance, emergencyReserve);
        LocalDate today = LocalDate.now();

        if (!Double.isFinite(survivalDays)) {
            return null;
        }

        if (survivalDays > LocalDate.MAX.toEpochDay() - today.toEpochDay()) {
            return null;
        }

        return today.plusDays((long) survivalDays);
    }

    // Calculate projected balance at the end of the month
    public double getProjectedEndMonthBalance() throws InvalidAmountException {

        return getProjectedEndMonthBalance(getBalance());
    }

    public double getProjectedEndMonthBalance(double balance)
            throws InvalidAmountException {

        validateBalance(balance);
        int daysRemaining = getDaysRemaining();

        if (daysRemaining == 0) {
            return balance;
        }

        if (!hasSpendingData()) {
            return Double.NaN;
        }

        return balance - (getAverageDailySpending() * daysRemaining);
    }

    // Calculate projected financial shortfall
    public double getProjectedShortfall() throws InvalidAmountException {

        return getProjectedShortfall(getBalance());
    }

    public double getProjectedShortfall(double balance)
            throws InvalidAmountException {

        return Math.max(0, -getProjectedEndMonthBalance(balance));
    }

    // Determine financial risk status
    public String getFinancialStatus(double emergencyReserve)
            throws InvalidAmountException {

        return getFinancialStatus(getBalance(), emergencyReserve);
    }

    public String getFinancialStatus(double balance, double emergencyReserve)
            throws InvalidAmountException {

        validateBalance(balance);
        validateEmergencyReserve(emergencyReserve);

        int daysRemaining = getDaysRemaining();
        double projectedBalance = getProjectedEndMonthBalance(balance);

        if (balance < 0 || (balance == 0 && daysRemaining > 0)) {
            return "Critical";
        } else if (projectedBalance < 0) {
            return "High Risk";
        } else if (balance < emergencyReserve || projectedBalance < emergencyReserve) {
            return "At Risk";
        } else if (Double.isNaN(projectedBalance)) {
            return "Insufficient Data";
        } else if (daysRemaining > 0
                && projectedBalance - emergencyReserve <= getAverageDailySpending()) {
            return "Tight Budget";
        } else {
            return "On Track";
        }
    }

    // Validate emergency reserve
    private void validateEmergencyReserve(double emergencyReserve)
            throws InvalidAmountException {

        if (Double.isNaN(emergencyReserve)) {
            throw new InvalidAmountException(
                    "Please enter a valid monetary amount.");
        }

        if (Double.isInfinite(emergencyReserve)) {
            throw new InvalidAmountException(
                    "Please enter a finite amount.");
        }

        if (emergencyReserve < 0) {
            throw new InvalidAmountException(
                    "Emergency reserve cannot be negative. Enter RM0 or above.");
        }
    }

    // Validate balance (negative balance is allowed for simulation)
    private void validateBalance(double balance) throws InvalidAmountException {

        if (!Double.isFinite(balance)) {
            throw new InvalidAmountException("Please enter a finite balance.");
        }
    }
}
