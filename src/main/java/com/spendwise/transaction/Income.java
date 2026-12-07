package com.spendwise.transaction;

import java.time.LocalDate;
/**
 * Represents income received by a user.
 * @author ziaho
 */
public class Income extends Transaction {
    
    Income(int id, LocalDate date,
            String category, double amount,
            String description) {
        
        super(id, date, category, amount, description);
    }
    
    @Override
    public String getType(){
        return "INCOME";
    }
    
    @Override
    public double getSignedAmount(){
        return getAmount();
    }
}
