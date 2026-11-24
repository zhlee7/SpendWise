//Store one purchase analysis 
package com.spendwise.history;

public class PurchaseRecord {
    
    //Instance variables
    private String date;
    private String itemName;
    private double price;
    private String cashResult;
    private String savingResult;
    private String installmentResult;
    private String recommendation;
    
    //Constructor
    public PurchaseRecord(String date, String itemName, double price, String cashResult, String savingResult, String installmentResult, String recommendation){
        this.date = date;
        this.itemName = itemName;
        this.price = price;
        this.cashResult = cashResult;
        this.savingResult = savingResult;
        this.installmentResult = installmentResult;
        this.recommendation = recommendation;
    }
    
    //Getter methods 
    public String getDate(){
        return date;
    }
    
    public String getItemName(){
        return itemName;
    }
    
    public double getPrice(){
        return price;
    }
    
    public String cashResult(){
        return cashResult;
    }
    
    public String savingResult(){
        return savingResult;
    }
    
    public String installmentResult(){
        return installmentResult;
    }
    
    public String recommendation(){
        return recommendation;
    }
}
