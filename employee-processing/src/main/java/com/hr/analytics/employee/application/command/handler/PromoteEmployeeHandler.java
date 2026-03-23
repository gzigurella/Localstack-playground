package com.hr.analytics.employee.application.command.handler;

import com.hr.analytics.employee.application.command.CommandHandler;
import com.hr.analytics.employee.domain.command.PromoteEmployee;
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
 * Command handler for promoting employees.
 * 
 * <p>This handler processes {@link PromoteEmployee} commands by:</p>
 * <ol>
 *   <li>Loading the existing Employee aggregate from the repository</li>
 *   <li>Executing the promotion on the aggregate</li>
 *   <li>Persisting the updated employee</li>
 *   <li>Publishing any domain events</li>
 * </ol>
 * 
 * <p>Business rules enforced by the domain model:</p>
 * <ul>
 *   <li>Cannot skip levels (must be sequential)</li>
 *   <li>Cannot promote a terminated employee</li>
 *   <li>Target level must be higher than current level</li>
 * </ul>
 * 
 * <p>Usage:</p>
 * <pre>{@code
 * @Inject
 * CommandBus commandBus;
 * 
 * PromoteEmployee command = PromoteEmployee.builder()
 *     .employeeId(employeeId)
 *     .targetLevel(Level.MID)
 *     .newTitle("Senior Software Engineer")
 *     .reason("Exceeded performance expectations")
 *     .build();
 * 
 * commandBus.dispatch(command);
 * }</pre>
 * 
 * @see PromoteEmployee
 * @see Employee#promote(com.hr.analytics.employee.domain.model.Level, String)
 */
@ApplicationScoped
public class PromoteEmployeeHandler implements CommandHandler<PromoteEmployee> {

    private static final Logger LOGGER = Logger.getLogger(PromoteEmployeeHandler.class.getName());

    private final EmployeeRepository repository;
    private final EventPublisher eventPublisher;

    /**
     * Creates a new PromoteEmployeeHandler.
     * 
     * @param repository the employee repository
     * @param eventPublisher the event publisher
     */
    @Inject
    public PromoteEmployeeHandler(EmployeeRepository repository, EventPublisher eventPublisher) {
        this.repository = repository;
        this.eventPublisher = eventPublisher;
    }

    /**
     * Handles the PromoteEmployee command.
     * 
     * <p>This method loads the employee, validates and applies the promotion,
     * persists the changes, and publishes domain events.</p>
     * 
     * @param command the command to handle
     * @throws NullPointerException if command is null
     * @throws EmployeeNotFoundException if the employee doesn't exist
     * @throws com.hr.analytics.employee.domain.exception.PromotionNotAllowedException if promotion rules are violated
     */
    @Override
    @Transactional
    public void handle(PromoteEmployee command) {
        if (command == null) {
            throw new NullPointerException("PromoteEmployee command cannot be null");
        }

        var employeeId = command.getEmployeeId();
        var targetLevel = command.getTargetLevel();
        
        LOGGER.log(Level.INFO, "Processing promotion for employee {0} to level {1}", 
            new Object[]{employeeId.asString(), targetLevel});

        // Load the employee aggregate
        Employee employee = repository.findById(employeeId)
            .orElseThrow(() -> new EmployeeNotFoundException(employeeId));

        // Execute the promotion (business rules are enforced by the aggregate)
        employee.promote(targetLevel, command.getNewTitle());

        // Persist the changes
        repository.save(employee);

        // Pull and publish domain events
        List<DomainEvent> events = employee.pullPendingEvents();
        if (!events.isEmpty()) {
            eventPublisher.publishAll(events);
            LOGGER.log(Level.INFO, "Published {0} event(s) for promotion of employee {1}", 
                new Object[]{events.size(), employeeId.asString()});
        }

        LOGGER.log(Level.INFO, "Successfully promoted employee {0} to {1}", 
            new Object[]{employeeId.asString(), employee.getLevel()});
    }
}
