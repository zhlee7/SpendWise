/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.spendwise.transaction;

import java.time.LocalDate;

/**
 * Abstract parent class for income an expense transactions.
 * @author ziaho
 */
public abstract class Transaction {
    
    private final int id;
    private final LocalDate date;
    private final String category;
    private final double amount;
    private final String description;
    
    // Constructor
    public Transaction(int id, LocalDate date, 
                       String category, double amount, 
                       String description){
        
        this.id = id;
        this.date = date;
        this.category = category;
        this.amount = amount;
        this.description = description;
    }
    
    // Getter methods
    public int getId(){
        return id;
    }
    
    public LocalDate getDate(){
        return date;
    }
    
    public String getCategory(){
        return category;
    }
    
    public double getAmount(){
        return amount;
    }
    
    public String getDescription(){
        return description;
    }
    
    // Abstract methods
    public abstract String getType();
    
    public abstract double getSignedAmount();
    
    // Display transaction information
    @Override
    public String toString(){
        return String.format(
            "%d | %s | %s | %s | RM %.2f | %s",
            id, date, getType(),
            category, amount, description
        );
    }
}
