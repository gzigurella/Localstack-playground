package com.hr.analytics.employee.domain.event;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Domain event emitted when an employee's salary is changed.
 * 
 * <p>This event captures salary changes and can be used for:</p>
 * <ul>
 *   <li>Payroll system updates</li>
 *   <li>Compensation analytics</li>
 *   <li>Audit logging</li>
 *   <li>Employee notifications</li>
 * </ul>
 * 
 * @param eventId unique identifier for this event
 * @param occurredAt timestamp when the event occurred
 * @param aggregateId the employee ID
 * @param version the aggregate version after this event
 * @param previousAmount the previous salary amount
 * @param newAmount the new salary amount
 * @param currency the salary currency
 * @param previousChangeDate the date of the previous salary change (may be null for first change)
 */
public record SalaryChanged(
    String eventId,
    Instant occurredAt,
    String aggregateId,
    long version,
    String previousAmount,
    String newAmount,
    String currency,
    Instant previousChangeDate
) implements DomainEvent {
    
    /**
     * Creates a new SalaryChanged event.
     * 
     * @param aggregateId the employee ID
     * @param version the aggregate version
     * @param previousAmount the previous salary amount
     * @param newAmount the new salary amount
     * @param currency the salary currency
     * @param previousChangeDate the date of the previous salary change
     * @return a new SalaryChanged event
     */
    public static SalaryChanged of(
            String aggregateId,
            long version,
            String previousAmount,
            String newAmount,
            String currency,
            Instant previousChangeDate) {
        return new SalaryChanged(
            UUID.randomUUID().toString(),
            Instant.now(),
            aggregateId,
            version,
            previousAmount,
            newAmount,
            currency,
            previousChangeDate
        );
    }
    
    @Override
    public String aggregateType() {
        return "Employee";
    }
    
    @Override
    public Map<String, Object> eventData() {
        return Map.of(
            "previousAmount", previousAmount,
            "newAmount", newAmount,
            "currency", currency,
            "previousChangeDate", previousChangeDate != null ? previousChangeDate.toString() : "null"
        );
    }
    
    /**
     * Calculates the absolute difference between old and new salary.
     * 
     * @return the difference as a string
     */
    public String difference() {
        var prev = new java.math.BigDecimal(previousAmount);
        var current = new java.math.BigDecimal(newAmount);
        return current.subtract(prev).toString();
    }
    
    /**
     * Checks if this was a salary increase.
     * 
     * @return true if the new salary is higher
     */
    public boolean isIncrease() {
        var prev = new java.math.BigDecimal(previousAmount);
        var current = new java.math.BigDecimal(newAmount);
        return current.compareTo(prev) > 0;
    }
}
