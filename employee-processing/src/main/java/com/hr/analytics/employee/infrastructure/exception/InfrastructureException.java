package com.hr.analytics.employee.infrastructure.exception;

/**
 * Base exception for all infrastructure-level exceptions.
 * 
 * <p>This exception serves as the root of the infrastructure exception hierarchy.
 * All infrastructure-specific exceptions should extend this class to provide
 * consistent exception handling across the application.</p>
 * 
 * <p>Infrastructure exceptions represent technical failures (database connections,
 * messaging issues, etc.) as opposed to business rule violations which should
 * extend {@link com.hr.analytics.employee.domain.exception.DomainException}.</p>
 */
public abstract class InfrastructureException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final String errorCode;
    
    protected InfrastructureException(String message) {
        super(message);
        this.errorCode = deriveErrorCode();
    }
    
    protected InfrastructureException(String message, Throwable cause) {
        super(message, cause);
        this.errorCode = deriveErrorCode();
    }
    
    protected InfrastructureException(String message, String errorCode) {
        super(message);
        this.errorCode = errorCode;
    }
    
    protected InfrastructureException(String message, Throwable cause, String errorCode) {
        super(message, cause);
        this.errorCode = errorCode;
    }
    
    /**
     * Returns the error code for this exception.
     * 
     * @return the error code
     */
    public String getErrorCode() {
        return errorCode;
    }
    
    /**
     * Derives an error code from the simple class name.
     * Converts CamelCase to SCREAMING_SNAKE_CASE.
     * 
     * @return the derived error code
     */
    private String deriveErrorCode() {
        String className = this.getClass().getSimpleName();
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < className.length(); i++) {
            char c = className.charAt(i);
            if (Character.isUpperCase(c) && i > 0) {
                result.append('_');
            }
            result.append(Character.toUpperCase(c));
        }
        return result.toString();
    }
}
