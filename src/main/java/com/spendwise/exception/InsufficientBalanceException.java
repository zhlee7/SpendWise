package com.spendwise.exception;

public class InsufficientBalanceException extends Exception{
    
    public InsufficientBalanceException (String message){
        super(message);
    }
}
