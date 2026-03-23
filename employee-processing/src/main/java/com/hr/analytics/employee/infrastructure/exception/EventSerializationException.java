package com.hr.analytics.employee.infrastructure.exception;

/**
 * Exception thrown when event serialization fails.
 * 
 * <p>This exception is thrown when domain events cannot be serialized
 * or deserialized. the for storage or messaging.</p>
 */
public class EventSerializationException extends InfrastructureException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates a new EventSerializationException.
     * 
     * @param message the error message
     */
    public EventSerializationException(String message) {
        super(message);
    }

    /**
     * Creates a new EventSerializationException with a cause.
     * 
     * @param message the error message
     * @param cause the cause of the exception
     */
    public EventSerializationException(String message, Throwable cause) {
        super(message, cause);
    }
}
