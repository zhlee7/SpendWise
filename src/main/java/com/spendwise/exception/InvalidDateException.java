package com.spendwise.exception;

/**
 * @author eeling
 */
public class InvalidDateException extends InvalidTransactionException {
    
    public InvalidDateException (String message){
        super(message);
    }
}
