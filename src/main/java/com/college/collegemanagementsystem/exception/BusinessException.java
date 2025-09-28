package com.college.collegemanagementsystem.exception;

/**
 * Exception thrown when business rules are violated
 */
public class BusinessException extends Exception {
    private static final long serialVersionUID = 1L;

    public BusinessException(String message) {
        super(message);
    }

    public BusinessException(String message, Throwable cause) {
        super(message, cause);
    }
}