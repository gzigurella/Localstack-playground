package com.hr.analytics.employee.domain.event;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Domain event emitted when an employee's position is changed.
 * 
 * <p>This event captures position changes (lateral moves, title changes,
 * department transfers) that don't involve a level change. For promotions,
 * use {@link EmployeePromoted}.</p>
 * 
 * <p>This event can be used for:</p>
 * <ul>
 *   <li>Organization chart updates</li>
 *   <li>Department headcount tracking</li>
 *   <li>Team assignment notifications</li>
 *   <li>Reporting structure changes</li>
 * </ul>
 * 
 * @param eventId unique identifier for this event
 * @param occurredAt timestamp when the event occurred
 * @param aggregateId the employee ID
 * @param version the aggregate version after this event
 * @param previousTitle the previous job title
 * @param newTitle the new job title
 * @param previousDepartmentId the previous department ID
 * @param newDepartmentId the new department ID
 * @param changeReason the reason for the position change
 */
public record PositionChanged(
    String eventId,
    Instant occurredAt,
    String aggregateId,
    long version,
    String previousTitle,
    String newTitle,
    String previousDepartmentId,
    String newDepartmentId,
    String changeReason
) implements DomainEvent {
    
    /**
     * Creates a new PositionChanged event.
     * 
     * @param aggregateId the employee ID
     * @param version the aggregate version
     * @param previousTitle the previous job title
     * @param newTitle the new job title
     * @param previousDepartmentId the previous department ID
     * @param newDepartmentId the new department ID
     * @param changeReason the reason for the change
     * @return a new PositionChanged event
     */
    public static PositionChanged of(
            String aggregateId,
            long version,
            String previousTitle,
            String newTitle,
            String previousDepartmentId,
            String newDepartmentId,
            String changeReason) {
        return new PositionChanged(
            UUID.randomUUID().toString(),
            Instant.now(),
            aggregateId,
            version,
            previousTitle,
            newTitle,
            previousDepartmentId,
            newDepartmentId,
            changeReason != null ? changeReason : "Not specified"
        );
    }
    
    @Override
    public String aggregateType() {
        return "Employee";
    }
    
    @Override
    public Map<String, Object> eventData() {
        return Map.of(
            "previousTitle", previousTitle,
            "newTitle", newTitle,
            "previousDepartmentId", previousDepartmentId,
            "newDepartmentId", newDepartmentId,
            "changeReason", changeReason
        );
    }
    
    /**
     * Checks if this was a department transfer.
     * 
     * @return true if the department changed
     */
    public boolean isDepartmentTransfer() {
        return !previousDepartmentId.equals(newDepartmentId);
    }
    
    /**
     * Checks if this was just a title change within the same department.
     * 
     * @return true if only the title changed
     */
    public boolean isTitleOnlyChange() {
        return previousDepartmentId.equals(newDepartmentId) && 
               !previousTitle.equals(newTitle);
    }
}
