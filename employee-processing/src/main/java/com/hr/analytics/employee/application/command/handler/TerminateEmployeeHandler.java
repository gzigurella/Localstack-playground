package com.hr.analytics.employee.application.command.handler;

import com.hr.analytics.employee.application.command.CommandHandler;
import com.hr.analytics.employee.domain.command.TerminateEmployee;
import com.hr.analytics.employee.domain.event.DomainEvent;
import com.hr.analytics.employee.domain.exception.EmployeeNotFoundException;
import com.hr.analytics.employee.domain.model.Employee;
import com.hr.analytics.employee.domain.service.EmployeeRepository;
import com.hr.analytics.employee.domain.service.EventPublisher;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Command handler for terminating employees.
 * 
 * <p>This handler processes {@link TerminateEmployee} commands by:</p>
 * <ol>
 *   <li>Loading the existing Employee aggregate from the repository</li>
 *   <li>Executing the termination on the aggregate</li>
 *   <li>Persisting the updated employee</li>
 *   <li>Publishing any domain events</li>
 * </ol>
 * 
 * <p>Business rules enforced by the domain model:</p>
 * <ul>
 *   <li>Cannot terminate an already terminated employee</li>
 *   <li>Termination is a terminal operation - no further modifications allowed</li>
 * </ul>
 * 
 * <p>Usage:</p>
 * <pre>{@code
 * @Inject
 * CommandBus commandBus;
 * 
 * TerminateEmployee command = TerminateEmployee.builder()
 *     .employeeId(employeeId)
 *     .terminationDate(Instant.now())
 *     .reason("Resignation - voluntary")
 *     .eligibleForRehire(true)
 *     .build();
 * 
 * commandBus.dispatch(command);
 * }</pre>
 * 
 * @see TerminateEmployee
 * @see Employee#terminate(java.time.Instant, String, boolean)
 */
@ApplicationScoped
public class TerminateEmployeeHandler implements CommandHandler<TerminateEmployee> {

    private static final Logger LOGGER = Logger.getLogger(TerminateEmployeeHandler.class.getName());

    private final EmployeeRepository repository;
    private final EventPublisher eventPublisher;

    /**
     * Creates a new TerminateEmployeeHandler.
     * 
     * @param repository the employee repository
     * @param eventPublisher the event publisher
     */
    @Inject
    public TerminateEmployeeHandler(EmployeeRepository repository, EventPublisher eventPublisher) {
        this.repository = repository;
        this.eventPublisher = eventPublisher;
    }

    /**
     * Handles the TerminateEmployee command.
     * 
     * <p>This method loads the employee, validates and applies the termination,
     * persists the changes, and publishes domain events.</p>
     * 
     * @param command the command to handle
     * @throws NullPointerException if command is null
     * @throws EmployeeNotFoundException if the employee doesn't exist
     * @throws IllegalStateException if the employee is already terminated
     */
    @Override
    @Transactional
    public void handle(TerminateEmployee command) {
        if (command == null) {
            throw new NullPointerException("TerminateEmployee command cannot be null");
        }

        var employeeId = command.getEmployeeId();
        var terminationDate = command.getTerminationDate();
        
        LOGGER.log(Level.INFO, "Processing termination for employee {0} effective {1}", 
            new Object[]{employeeId.asString(), terminationDate});

        // Load the employee aggregate
        Employee employee = repository.findById(employeeId)
            .orElseThrow(() -> new EmployeeNotFoundException(employeeId));

        // Execute the termination (business rules are enforced by the aggregate)
        employee.terminate(
            terminationDate,
            command.getReason(),
            command.isEligibleForRehire()
        );

        // Persist the changes
        repository.save(employee);

        // Pull and publish domain events
        List<DomainEvent> events = employee.pullPendingEvents();
        if (!events.isEmpty()) {
            eventPublisher.publishAll(events);
            LOGGER.log(Level.INFO, "Published {0} event(s) for termination of employee {1}", 
                new Object[]{events.size(), employeeId.asString()});
        }

        LOGGER.log(Level.WARNING, "Successfully terminated employee: {0}. Eligible for rehire: {1}", 
            new Object[]{employeeId.asString(), command.isEligibleForRehire()});
    }
}
