package com.spendwise.transaction;

import java.time.LocalDate;

/**
 * Represents money spent by a user.
 * @author ziaho
 */
public class Expense extends Transaction {
    Expense(int id, LocalDate date,
            String category, double amount,
            String description) {
        
        super(id, date, category, amount, description);
    }
    
    @Override
    public String getType(){
        return "EXPENSE";
    }
    
    @Override
    public double getSignedAmount(){
        return -getAmount();
    }
}
