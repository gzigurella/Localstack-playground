package com.hr.analytics.employee.infrastructure.exception;

/**
 * Exception thrown when optimistic concurrency control fails.
 * 
 * <p>This exception indicates that an aggregate version does changed between
 * when it was loaded and when it was saved. This helps prevent
 * lost updates and overwriting each other's changes.</p>
 * 
 * <p>The exception includes the aggregate ID, expected version, and actual version
 * to provide context for error handling and logging.</p>
 */
public class OptimisticConcurrencyException extends InfrastructureException {

    private static final long serialVersionUID = 1L;

    private final String aggregateId;
    private final long expectedVersion;
    private final long actualVersion;

    /**
     * Creates a new OptimisticConcurrencyException.
     * 
     * @param aggregateId the ID of the aggregate
     * @param expectedVersion the version expected by the client
     * @param actualVersion the version found in the event store
     */
    public OptimisticConcurrencyException(String aggregateId, long expectedVersion, long actualVersion) {
        super(String.format(
            "Optimistic concurrency check failed for aggregate '%s'. Expected version: %d, actual version: %d",
            aggregateId, expectedVersion, actualVersion));
        this.aggregateId = aggregateId;
        this.expectedVersion = expectedVersion;
        this.actualVersion = actualVersion;
    }

    /**
     * Creates a new OptimisticConcurrencyException with a message.
     * 
     * @param message the error message
     */
    public OptimisticConcurrencyException(String message) {
        super(message);
    }

    /**
     * Creates a new OptimisticConcurrencyException with message and cause.
     * 
     * @param message the error message
     * @param cause the underlying cause
     */
    public OptimisticConcurrencyException(String message, Throwable cause) {
        super(message, cause);
    }

    public String getAggregateId() {
        return aggregateId;
    }

    public long getExpectedVersion() {
        return expectedVersion;
    }

    public long getActualVersion() {
        return actualVersion;
    }
}
