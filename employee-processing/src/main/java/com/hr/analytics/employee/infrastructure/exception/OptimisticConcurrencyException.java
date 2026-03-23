package com.hr.analytics.employee.infrastructure.exception;

public class OptimisticConcurrencyException extends InfrastructureException {

    private static final long serialVersionUID = 1L;

    private final String aggregateId;
    private final long expectedVersion;
    private final long actualVersion;

    public OptimisticConcurrencyException(String aggregateId, long expectedVersion, long actualVersion) {
        super(String.format(
            "Optimistic concurrency check failed for aggregate '%s'. Expected version: %d, actual version: %d",
            aggregateId, expectedVersion, actualVersion));
        this.aggregateId = aggregateId;
        this.expectedVersion = expectedVersion;
        this.actualVersion = actualVersion;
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
