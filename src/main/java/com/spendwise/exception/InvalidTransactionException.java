package com.spendwise.exception;

/**
 * Handles invalid transaction operations
 * @author ziaho
 */
public class InvalidTransactionException extends Exception{
    
    public InvalidTransactionException(String message){
        super(message);
    }
    
    
}
