package com.hr.analytics.employee.domain.command;

/**
 * Base sealed interface for all commands in the employee module.
 * 
 * <p>Commands represent an intent to change the state of the system. Unlike
 * events (which describe something that has happened), commands describe
 * something that should happen.</p>
 * 
 * <p>Commands are:</p>
 * <ul>
 *   <li>Named in imperative mood (e.g., CreateEmployee, ChangeSalary)</li>
 *   <li>Validated at construction time</li>
 *   <li>Immutable once created</li>
 *   <li>May be rejected if business rules are violated</li>
 * </ul>
 * 
 * <p>This follows the Command Query Responsibility Segregation (CQRS) pattern
 * where commands handle state mutations and are processed by command handlers.</p>
 */
public sealed interface Command 
    permits CreateEmployee, 
            ChangeSalary, 
            PromoteEmployee, 
            TerminateEmployee {
    
    /**
     * Returns the timestamp when this command was created.
     * 
     * <p>This can be used for auditing, timeout handling, and ordering.</p>
     * 
     * @return the command creation timestamp
     */
    java.time.Instant createdAt();
    
    /**
     * Returns the ID of the user or system that initiated this command.
     * 
     * <p>This is used for auditing and authorization purposes.</p>
     * 
     * @return the initiator ID, or null if system-initiated
     */
    default String initiatedBy() {
        return null;
    }
    
    /**
     * Returns a correlation ID for tracing this command through the system.
     * 
     * @return the correlation ID, or a generated one if not set
     */
    default String correlationId() {
        return java.util.UUID.randomUUID().toString();
    }
    
    /**
     * Returns the type name of this command.
     * 
     * @return the command type name
     */
    default String commandType() {
        return this.getClass().getSimpleName();
    }
}
