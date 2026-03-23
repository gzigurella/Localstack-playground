package com.hr.analytics.employee.domain.exception;

/**
 * Base exception for all domain-level exceptions in the employee module.
 * 
 * <p>This exception serves as the root of the exception hierarchy for the
 * domain layer. All domain-specific exceptions should extend this class
 * to provide consistent exception handling across the application.</p>
 * 
 * <p>Domain exceptions represent violations of business rules or invariants
 * and should be used to communicate domain-specific error conditions.</p>
 */
public abstract class DomainException extends RuntimeException {
    
    private static final long serialVersionUID = 1L;
    
    private final String errorCode;
    
    /**
     * Constructs a new domain exception with the specified message.
     * 
     * @param message the error message
     */
    protected DomainException(String message) {
        super(message);
        this.errorCode = deriveErrorCodeFromClassName();
    }
    
    /**
     * Constructs a new domain exception with the specified message and cause.
     * 
     * @param message the error message
     * @param cause the cause of the exception
     */
    protected DomainException(String message, Throwable cause) {
        super(message, cause);
        this.errorCode = deriveErrorCodeFromClassName();
    }
    
    /**
     * Constructs a new domain exception with the specified message and error code.
     * 
     * @param message the error message
     * @param errorCode the error code for programmatic handling
     */
    protected DomainException(String message, String errorCode) {
        super(message);
        this.errorCode = errorCode;
    }
    
    /**
     * Constructs a new domain exception with the specified message, cause, and error code.
     * 
     * @param message the error message
     * @param cause the cause of the exception
     * @param errorCode the error code for programmatic handling
     */
    protected DomainException(String message, Throwable cause, String errorCode) {
        super(message, cause);
        this.errorCode = errorCode;
    }
    
    /**
     * Returns the error code for this exception.
     * 
     * <p>The error code can be used for programmatic error handling,
     * localization, or logging purposes.</p>
     * 
     * @return the error code
     */
    public String getErrorCode() {
        return errorCode;
    }
    
    /**
     * Derives an error code from the simple class name.
     * 
     * <p>Converts CamelCase to SCREAMING_SNAKE_CASE.</p>
     * 
     * @return the derived error code
     */
    private String deriveErrorCodeFromClassName() {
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
