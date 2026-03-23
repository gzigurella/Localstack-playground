package com.hr.analytics.employee.application.event;

import com.hr.analytics.employee.domain.event.DomainEvent;

/**
 * Interface for event handlers that react to domain events.
 * 
 * <p>Event handlers are invoked after domain events have been published.
 * They can perform side effects such as:</p>
 * <ul>
 *   <li>Updating read models/projections</li>
 *   <li>Sending notifications</li>
 *   <li>Triggering external integrations</li>
 *   <li>Logging and auditing</li>
 * </ul>
 * 
 * <p>Event handlers should:</p>
 * <ul>
 *   <li>Be idempotent - handle duplicate events gracefully</li>
 *   <li>Be asynchronous when appropriate</li>
 *   <li>Not throw exceptions that could affect the main transaction</li>
 *   <li>Handle failures with appropriate retry mechanisms</li>
 * </ul>
 * 
 * <p>Implementation example:</p>
 * <pre>{@code
 * @ApplicationScoped
 * public class EmployeeCreatedHandler implements EventHandler<EmployeeCreated> {
 *     
 *     @Inject
 *     NotificationService notificationService;
 *     
 *     @Override
 *     public void onEvent(EmployeeCreated event) {
 *         notificationService.sendWelcomeEmail(event.getEmail());
 *     }
 *     
 *     @Override
 *     public Class<EmployeeCreated> getEventType() {
 *         return EmployeeCreated.class;
 *     }
 * }
 * }</pre>
 * 
 * @param <E> the type of domain event this handler processes
 * @see DomainEvent
 */
public interface EventHandler<E extends DomainEvent> {
    
    /**
     * Handles the given domain event.
     * 
     * <p>This method is called when an event of the registered type
     * is published. Implementations should handle the event appropriately
     * and ensure idempotency.</p>
     * 
     * @param event the domain event to handle
     * @throws NullPointerException if event is null
     */
    void onEvent(E event);
    
    /**
     * Returns the type of event this handler processes.
     * 
     * <p>This method is used by the event dispatcher to route events
     * to the correct handlers.</p>
     * 
     * @return the event type class
     */
    Class<E> getEventType();
    
    /**
     * Returns the priority of this handler.
     * 
     * <p>Handlers with lower priority values are executed first.
     * The default priority is 100.</p>
     * 
     * @return the priority value
     */
    default int getPriority() {
        return 100;
    }
    
    /**
     * Checks if this handler should handle the given event.
     * 
     * <p>This can be used for filtering events based on additional
     * criteria beyond the event type.</p>
     * 
     * @param event the event to check
     * @return true if the event should be handled
     */
    default boolean shouldHandle(E event) {
        return true;
    }
}
