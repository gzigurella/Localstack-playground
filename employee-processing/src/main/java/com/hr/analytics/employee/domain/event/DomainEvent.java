package com.hr.analytics.employee.domain.event;

import java.time.Instant;
import java.util.Map;

/**
 * Base sealed interface for all domain events in the employee module.
 * 
 * <p>Domain events represent something that happened in the domain that is
 * relevant to other parts of the system. They are named in past tense to
 * indicate that something has already occurred.</p>
 * 
 * <p>This interface follows the Domain-Driven Design pattern where events
 * capture state changes that other bounded contexts might need to react to.</p>
 * 
 * <p>Events are immutable and contain all necessary information for handlers
 * to process them without needing to query additional data.</p>
 */
public sealed interface DomainEvent 
    permits EmployeeCreated, 
            SalaryChanged, 
            EmployeePromoted, 
            PositionChanged, 
            EmployeeTerminated {
    
    /**
     * Returns the unique identifier for this event.
     * 
     * <p>Event IDs are used for idempotency and event deduplication.</p>
     * 
     * @return the event ID
     */
    String eventId();
    
    /**
     * Returns the timestamp when this event occurred.
     * 
     * @return the occurrence timestamp
     */
    Instant occurredAt();
    
    /**
     * Returns the type of aggregate that emitted this event.
     * 
     * @return the aggregate type (e.g., "Employee")
     */
    String aggregateType();
    
    /**
     * Returns the ID of the aggregate instance that emitted this event.
     * 
     * @return the aggregate ID
     */
    String aggregateId();
    
    /**
     * Returns the version of the aggregate after this event was applied.
     * 
     * <p>This is used for optimistic concurrency control in event sourcing.</p>
     * 
     * @return the aggregate version
     */
    long version();
    
    /**
     * Returns the event data as a map.
     * 
     * <p>This provides a structured representation of the event payload
     * that can be easily serialized or logged.</p>
     * 
     * @return the event data
     */
    Map<String, Object> eventData();
    
    /**
     * Returns the type name of this event.
     * 
     * @return the event type name
     */
    default String eventType() {
        return this.getClass().getSimpleName();
    }
}
