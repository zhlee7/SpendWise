/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.spendwise.survival;

import com.spendwise.transaction.TransactionManager;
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

    // Calculate remaining days of the month
    public int getDaysRemaining() {
        LocalDate today = LocalDate.now();

        return today.lengthOfMonth() - today.getDayOfMonth();
    }

    // Calculate spendable balance
    public double getSpendableBalance(double emergencyReserve) {

        validateEmergencyReserve(emergencyReserve);

        return Math.max(0, getBalance() - emergencyReserve);
    }

    // Calculate recommended daily spending limit
    public double getRecommendedDailyLimit(double emergencyReserve) {
        validateEmergencyReserve(emergencyReserve);
        int daysRemaining = getDaysRemaining();

        if (daysRemaining == 0) {
            return 0;
        }

        return getSpendableBalance(emergencyReserve) / daysRemaining;
    }

    // Calculate estimated survival days
    public double getSurvivalDays(double emergencyReserve) {

        double spendableBalance = getSpendableBalance(emergencyReserve);
        double averageSpending = getAverageDailySpending();

        if (spendableBalance <= 0) {
            return 0;
        }

        if (averageSpending == 0) {
            return Double.POSITIVE_INFINITY;
        }

        return spendableBalance / averageSpending;
    }

    // Calculate estimated survival date
    public LocalDate getSurvivalDate(double emergencyReserve) {

        double survivalDays = getSurvivalDays(emergencyReserve);
        LocalDate today = LocalDate.now();

        if (Double.isInfinite(survivalDays)) {
            return null;
        }

        return today.plusDays((long) survivalDays);
    }

    // Calculate projected balance at the end of the month
    public double getProjectedEndMonthBalance() {

        return getBalance() - (getAverageDailySpending() * getDaysRemaining());
    }

    // Calculate projected financial shortfall
    public double getProjectedShortfall() {

        return Math.max(0, -getProjectedEndMonthBalance());
    }

    // Determine financial risk status
    public String getFinancialStatus(double emergencyReserve) {

        validateEmergencyReserve(emergencyReserve);

        double projectedBalance = getProjectedEndMonthBalance();

        if (projectedBalance < 0) {
            return "High Risk";
        } else if (projectedBalance < emergencyReserve) {
            return "At Risk";
        } else {
            return "On Track";
        }
    }

    // Validate emergency reserve
    private void validateEmergencyReserve(double emergencyReserve) {

        if (Double.isNaN(emergencyReserve)) {
            throw new IllegalArgumentException(
                    "Please enter a valid monetary amount.");
        }

        if (Double.isInfinite(emergencyReserve)) {
            throw new IllegalArgumentException(
                    "Please enter a finite amount.");
        }

        if (emergencyReserve < 0) {
            throw new IllegalArgumentException(
                    "Emergency reserve cannot be negative. Enter RM0 or above.");
        }
    }
}
