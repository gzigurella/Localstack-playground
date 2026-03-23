package com.hr.analytics.employee.domain.event;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Domain event emitted when an employee is promoted to a new level.
 * 
 * <p>This event captures promotions and can be used for:</p>
 * <ul>
 *   <li>Organizational hierarchy updates</li>
 *   <li>Career progression analytics</li>
 *   <li>Access rights modifications</li>
 *   <li>Employee recognition notifications</li>
 * </ul>
 * 
 * @param eventId unique identifier for this event
 * @param occurredAt timestamp when the event occurred
 * @param aggregateId the employee ID
 * @param version the aggregate version after this event
 * @param previousLevel the previous level
 * @param newLevel the new level after promotion
 * @param previousTitle the previous job title
 * @param newTitle the new job title
 */
public record EmployeePromoted(
    String eventId,
    Instant occurredAt,
    String aggregateId,
    long version,
    String previousLevel,
    String newLevel,
    String previousTitle,
    String newTitle
) implements DomainEvent {
    
    /**
     * Creates a new EmployeePromoted event.
     * 
     * @param aggregateId the employee ID
     * @param version the aggregate version
     * @param previousLevel the previous level
     * @param newLevel the new level
     * @param previousTitle the previous job title
     * @param newTitle the new job title
     * @return a new EmployeePromoted event
     */
    public static EmployeePromoted of(
            String aggregateId,
            long version,
            String previousLevel,
            String newLevel,
            String previousTitle,
            String newTitle) {
        return new EmployeePromoted(
            UUID.randomUUID().toString(),
            Instant.now(),
            aggregateId,
            version,
            previousLevel,
            newLevel,
            previousTitle,
            newTitle
        );
    }
    
    @Override
    public String aggregateType() {
        return "Employee";
    }
    
    @Override
    public Map<String, Object> eventData() {
        return Map.of(
            "previousLevel", previousLevel,
            "newLevel", newLevel,
            "previousTitle", previousTitle,
            "newTitle", newTitle
        );
    }
    
    /**
     * Checks if this was a promotion to a management track.
     * 
     * @return true if new level is MANAGER or DIRECTOR
     */
    public boolean isManagementPromotion() {
        return "MANAGER".equals(newLevel) || "DIRECTOR".equals(newLevel);
    }
    
    /**
     * Checks if this was a promotion to technical track.
     * 
     * @return true if new level is a technical level
     */
    public boolean isTechnicalPromotion() {
        return !isManagementPromotion();
    }
}
