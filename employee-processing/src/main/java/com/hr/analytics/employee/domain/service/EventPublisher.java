package com.hr.analytics.employee.domain.service;

import com.hr.analytics.employee.domain.event.DomainEvent;

import java.util.List;

/**
 * Event publisher interface for domain events.
 * 
 * <p>This is a Port in the hexagonal architecture pattern. It defines the
 * contract for publishing domain events without depending on any specific
 * messaging or event infrastructure.</p>
 * 
 * <p>The implementation (Adapter) will be provided by the infrastructure layer,
 * allowing the domain to remain independent of event distribution concerns.
 * Possible implementations include:</p>
 * <ul>
 *   <li>In-memory event bus for synchronous processing</li>
 *   <li>Message queue (Kafka, RabbitMQ, etc.) for async processing</li>
 *   <li>Event store for event sourcing</li>
 *   <li>Combination of the above</li>
 * </ul>
 * 
 * <p>Events should be published after the aggregate has been successfully
 * persisted to ensure consistency. The application layer is responsible
 * for coordinating persistence and event publishing.</p>
 * 
 * <p>Implementations should consider:</p>
 * <ul>
 *   <li>Idempotency - handling duplicate event deliveries</li>
 *   <li>Ordering - preserving event order when required</li>
 *   <li>Reliability - ensuring events are not lost</li>
 *   <li>Error handling - dealing with publishing failures</li>
 * </ul>
 */
public interface EventPublisher {
    
    /**
     * Publishes a single domain event.
     * 
     * <p>The event will be delivered to all subscribed handlers.
     * The publisher should not block the calling thread for extended
     * periods, but the exact behavior depends on the implementation.</p>
     * 
     * @param event the domain event to publish
     * @throws NullPointerException if event is null
     * @throws com.hr.analytics.employee.domain.exception.DomainException if publishing fails
     */
    void publish(DomainEvent event);
    
    /**
     * Publishes multiple domain events.
     * 
     * <p>This method should be preferred when multiple events need to be
     * published together, as it allows implementations to optimize
     * batch publishing and maintain ordering guarantees.</p>
     * 
     * <p>Events are published in the order they appear in the list.
     * Implementations should strive for atomicity - either all events
     * are published, or none are.</p>
     * 
     * @param events the list of domain events to publish
     * @throws NullPointerException if events is null or contains null elements
     * @throws com.hr.analytics.employee.domain.exception.DomainException if publishing fails
     */
    void publishAll(List<DomainEvent> events);
    
    /**
     * Publishes multiple domain events as varargs.
     * 
     * <p>Convenience method for publishing a small number of events.</p>
     * 
     * @param events the domain events to publish
     * @throws NullPointerException if events is null or contains null elements
     */
    default void publish(DomainEvent... events) {
        if (events == null) {
            throw new NullPointerException("Events array cannot be null");
        }
        publishAll(List.of(events));
    }
}
