/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.spendwise.budget;

import com.spendwise.exception.InvalidAmountException;

/**
 * @author 24231510-sketch
 */
public class FinancialSettings {

    private double emergencyReserve;
    private double savingsGoal;
    private boolean includeInAverage;

    public double getEmergencyReserve() {
        return emergencyReserve;
    }

    public void setEmergencyReserve(double emergencyReserve)
            throws InvalidAmountException {

        validateAmount(emergencyReserve);
        this.emergencyReserve = emergencyReserve;
    }

    public double getSavingsGoal() {
        return savingsGoal;
    }

    public void setSavingsGoal(double savingsGoal)
            throws InvalidAmountException {

        validateAmount(savingsGoal);
        this.savingsGoal = savingsGoal;
    }

    public boolean getIncludeInAverage() {
        return includeInAverage;
    }

    public void setIncludeInAverage(boolean includeInAverage) {
        this.includeInAverage = includeInAverage;
    }

    // Validate settings amount
    private void validateAmount(double amount) throws InvalidAmountException {

        if (!Double.isFinite(amount) || amount < 0) {
            throw new InvalidAmountException("Enter a finite amount of RM0 or above.");
        }
    }
}
