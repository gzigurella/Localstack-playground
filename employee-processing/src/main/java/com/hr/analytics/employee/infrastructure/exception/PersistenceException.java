package com.hr.analytics.employee.infrastructure.exception;

/**
 * Base exception for persistence-related failures.
 * 
 * <p>This exception is thrown when there are issues with
 * storing or loading domain events.</p>
 */
public class PersistenceException extends InfrastructureException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates a new PersistenceException.
     * 
     * @param message the error message
     */
    public PersistenceException(String message) {
        super(message);
    }

    /**
     * Creates a new PersistenceException with a cause.
     * 
     * @param message the error message
     * @param cause the cause of the exception
     */
    public PersistenceException(String message, Throwable cause) {
        super(message, cause);
    }
}
