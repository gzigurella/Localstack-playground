package com.hr.analytics.employee.infrastructure.exception;

/**
 * Exception thrown when a connection to an external resource fails.
 * 
 * <p>This exception is thrown when the infrastructure cannot establish a connection
 * to MongoDB, PostgreSQL, or AWS SQS.</p>
 */
public class ConnectionException extends InfrastructureException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates a new ConnectionException.
     * 
     * @param message the error message
     * @param resource the name of the resource that failed (e.g., "MongoDB", "PostgreSQL", "SQS")
     */
    public ConnectionException(String message, String resource) {
        super(message);
        this.resource = resource;
    }

    /**
     * Creates a new ConnectionException with a cause.
     * 
     * @param message the error message
     * @param cause the cause of the exception
     * @param resource the name of the resource that failed
     */
    public ConnectionException(String message, Throwable cause, String resource) {
        super(message, cause);
        this.resource = resource;
    }
}
