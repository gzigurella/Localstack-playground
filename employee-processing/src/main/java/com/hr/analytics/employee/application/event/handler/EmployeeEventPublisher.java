package com.hr.analytics.employee.application.event.handler;

import com.hr.analytics.employee.application.event.EventHandler;
import com.hr.analytics.employee.domain.event.DomainEvent;
import com.hr.analytics.employee.domain.event.EmployeeCreated;
import com.hr.analytics.employee.domain.event.EmployeePromoted;
import com.hr.analytics.employee.domain.event.EmployeeTerminated;
import com.hr.analytics.employee.domain.event.PositionChanged;
import com.hr.analytics.employee.domain.event.SalaryChanged;
import com.hr.analytics.employee.domain.service.EventPublisher;
import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;

import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Event handler that listens to domain events and forwards them to the EventPublisher port.
 * 
 * <p>This handler acts as a bridge between the internal event system and the
 * external event publishing infrastructure. It observes CDI events and forwards
 * them to the configured EventPublisher implementation.</p>
 * 
 * <p>The handler has low priority (10) to ensure it runs early in the event
 * processing chain, allowing other handlers to react to events after they
 * have been successfully published.</p>
 * 
 * <p>Supported events:</p>
 * <ul>
 *   <li>{@link EmployeeCreated} - when a new employee is created</li>
 *   <li>{@link SalaryChanged} - when an employee's salary is changed</li>
 *   <li>{@link EmployeePromoted} - when an employee is promoted</li>
 *   <li>{@link PositionChanged} - when an employee's position changes</li>
 *   <li>{@link EmployeeTerminated} - when an employee is terminated</li>
 * </ul>
 * 
 * @see EventPublisher
 * @see EventHandler
 */
@ApplicationScoped
public class EmployeeEventPublisher {

    private static final Logger LOGGER = Logger.getLogger(EmployeeEventPublisher.class.getName());

    private final EventPublisher eventPublisher;

    /**
     * Creates a new EmployeeEventPublisher.
     * 
     * @param eventPublisher the event publisher to forward events to
     */
    @Inject
    public EmployeeEventPublisher(EventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    /**
     * Observes and forwards EmployeeCreated events.
     * 
     * @param event the employee created event
     */
    public void onEmployeeCreated(@Observes @Priority(10) EmployeeCreated event) {
        forwardEvent(event);
    }

    /**
     * Observes and forwards SalaryChanged events.
     * 
     * @param event the salary changed event
     */
    public void onSalaryChanged(@Observes @Priority(10) SalaryChanged event) {
        forwardEvent(event);
    }

    /**
     * Observes and forwards EmployeePromoted events.
     * 
     * @param event the employee promoted event
     */
    public void onEmployeePromoted(@Observes @Priority(10) EmployeePromoted event) {
        forwardEvent(event);
    }

    /**
     * Observes and forwards PositionChanged events.
     * 
     * @param event the position changed event
     */
    public void onPositionChanged(@Observes @Priority(10) PositionChanged event) {
        forwardEvent(event);
    }

    /**
     * Observes and forwards EmployeeTerminated events.
     * 
     * @param event the employee terminated event
     */
    public void onEmployeeTerminated(@Observes @Priority(10) EmployeeTerminated event) {
        forwardEvent(event);
    }

    /**
     * Forwards a domain event to the event publisher.
     * 
     * @param event the event to forward
     */
    private void forwardEvent(DomainEvent event) {
        try {
            LOGGER.log(Level.FINE, "Forwarding event: {0} for aggregate {1}", 
                new Object[]{event.eventType(), event.aggregateId()});
            
            eventPublisher.publish(event);
            
            LOGGER.log(Level.FINE, "Successfully forwarded event: {0}", event.eventId());
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Failed to forward event: " + event.eventId(), e);
            // Re-throw to ensure transaction rollback if applicable
            throw new EventForwardingException("Failed to forward event: " + event.eventId(), e);
        }
    }

    /**
     * Exception thrown when event forwarding fails.
     */
    public static final class EventForwardingException extends RuntimeException {
        
        private static final long serialVersionUID = 1L;

        public EventForwardingException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
