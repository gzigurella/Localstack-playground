package com.hr.analytics.employee.domain.event;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Domain event emitted when an employee is terminated.
 * 
 * <p>This is a terminal event - once an employee is terminated, no further
 * state changes are allowed. This event captures the termination details
 * and can be used for:</p>
 * <ul>
 *   <li>Account deprovisioning</li>
 *   <li>Access revocation</li>
 *   <li>Final payroll processing</li>
 *   <li>Exit interview scheduling</li>
 *   <li>Headcount analytics</li>
 * </ul>
 * 
 * @param eventId unique identifier for this event
 * @param occurredAt timestamp when the event occurred
 * @param aggregateId the employee ID
 * @param version the aggregate version after this event
 * @param terminationDate the effective termination date
 * @param reason the reason for termination
 * @param eligibleForRehire whether the employee is eligible for rehire
 */
public record EmployeeTerminated(
    String eventId,
    Instant occurredAt,
    String aggregateId,
    long version,
    Instant terminationDate,
    String reason,
    boolean eligibleForRehire
) implements DomainEvent {
    
    /**
     * Creates a new EmployeeTerminated event.
     * 
     * @param aggregateId the employee ID
     * @param version the aggregate version
     * @param terminationDate the effective termination date
     * @param reason the reason for termination
     * @param eligibleForRehire rehire eligibility flag
     * @return a new EmployeeTerminated event
     */
    public static EmployeeTerminated of(
            String aggregateId,
            long version,
            Instant terminationDate,
            String reason,
            boolean eligibleForRehire) {
        return new EmployeeTerminated(
            UUID.randomUUID().toString(),
            Instant.now(),
            aggregateId,
            version,
            terminationDate,
            reason != null ? reason : "Not specified",
            eligibleForRehire
        );
    }
    
    @Override
    public String aggregateType() {
        return "Employee";
    }
    
    @Override
    public Map<String, Object> eventData() {
        return Map.of(
            "terminationDate", terminationDate.toString(),
            "reason", reason,
            "eligibleForRehire", eligibleForRehire
        );
    }
    
    /**
     * Checks if the termination is effective immediately.
     * 
     * @return true if termination date is now or in the past
     */
    public boolean isEffectiveImmediately() {
        return !terminationDate.isAfter(occurredAt);
    }
    
    /**
     * Checks if the termination is scheduled for a future date.
     * 
     * @return true if termination date is in the future
     */
    public boolean isScheduled() {
        return terminationDate.isAfter(occurredAt);
    }
}
