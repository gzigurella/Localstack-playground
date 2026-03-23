package com.hr.analytics.employee.application.command;

import com.hr.analytics.employee.domain.command.Command;

/**
 * Interface for command handlers in the CQRS pattern.
 * 
 * <p>Each command type has exactly one handler that knows how to process it.
 * Handlers are responsible for:</p>
 * <ul>
 *   <li>Loading the necessary aggregates from the repository</li>
 *   <li>Executing the command on the aggregate</li>
 *   <li>Persisting changes</li>
 *   <li>Publishing domain events</li>
 * </ul>
 * 
 * <p>Handlers should be stateless and thread-safe. They are typically
 * registered with the {@link CommandBus} at application startup.</p>
 * 
 * <p>Implementation example:</p>
 * <pre>{@code
 * @ApplicationScoped
 * public class CreateEmployeeHandler implements CommandHandler<CreateEmployee> {
 *     
 *     @Inject
 *     EmployeeRepository repository;
 *     
 *     @Inject
 *     EventPublisher eventPublisher;
 *     
 *     @Override
 *     public void handle(CreateEmployee command) {
 *         Employee employee = Employee.create(
 *             command.getFirstName(),
 *             command.getLastName(),
 *             command.getEmail(),
 *             Position.of(command.getPositionTitle(), command.getLevel(), command.getDepartmentId()),
 *             command.getSalary()
 *         );
 *         repository.save(employee);
 *         eventPublisher.publishAll(employee.pullPendingEvents());
 *     }
 * }
 * }</pre>
 * 
 * @param <C> the type of command this handler processes
 * @see CommandBus
 * @see Command
 */
@FunctionalInterface
public interface CommandHandler<C extends Command> {
    
    /**
     * Handles the given command.
     * 
     * <p>This method should:</p>
     * <ol>
     *   <li>Validate the command (if not already done)</li>
     *   <li>Load the aggregate from the repository (if applicable)</li>
     *   <li>Execute the command on the aggregate</li>
     *   <li>Save the aggregate</li>
     *   <li>Publish any pending domain events</li>
     * </ol>
     * 
     * <p>Implementations should be idempotent where possible and handle
     * concurrent modifications appropriately.</p>
     * 
     * @param command the command to handle
     * @throws NullPointerException if command is null
     * @throws com.hr.analytics.employee.domain.exception.DomainException if domain rules are violated
     */
    void handle(C command);
}
