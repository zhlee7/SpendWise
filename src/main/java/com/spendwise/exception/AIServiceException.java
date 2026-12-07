package com.spendwise.exception;

/**
 * Thrown when the AI service cannot give a response
 * (no internet, invalid API key, or unexpected reply).
 * @author irene
 */
public class AIServiceException extends Exception {

    public AIServiceException(String message) {
        super(message);
    }
}