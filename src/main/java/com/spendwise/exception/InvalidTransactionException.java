/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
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
