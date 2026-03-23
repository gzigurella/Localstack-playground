package com.hr.analytics.employee.application.command.handler;

import com.hr.analytics.employee.application.command.CommandHandler;
import com.hr.analytics.employee.domain.command.CreateEmployee;
import com.hr.analytics.employee.domain.event.DomainEvent;
import com.hr.analytics.employee.domain.model.Employee;
import com.hr.analytics.employee.domain.model.Position;
import com.hr.analytics.employee.domain.service.EmployeeRepository;
import com.hr.analytics.employee.domain.service.EventPublisher;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Command handler for creating new employees.
 * 
 * <p>This handler processes {@link CreateEmployee} commands by:</p>
 * <ol>
 *   <li>Creating a new Employee aggregate using the domain factory method</li>
 *   <li>Persisting the employee to the repository</li>
 *   <li>Publishing any domain events emitted during creation</li>
 * </ol>
 * 
 * <p>The handler ensures that all business rules are enforced by the domain
 * model and that events are published atomically after persistence.</p>
 * 
 * <p>Usage:</p>
 * <pre>{@code
 * @Inject
 * CommandBus commandBus;
 * 
 * CreateEmployee command = CreateEmployee.builder()
 *     .firstName("John")
 *     .lastName("Doe")
 *     .email("john.doe@company.com")
 *     .positionTitle("Software Engineer")
 *     .level(Level.JUNIOR)
 *     .departmentId(DepartmentId.of("engineering"))
 *     .salary(Money.ofUSD(new BigDecimal("75000")))
 *     .build();
 * 
 * commandBus.dispatch(command);
 * }</pre>
 * 
 * @see CreateEmployee
 * @see Employee
 */
@ApplicationScoped
public class CreateEmployeeHandler implements CommandHandler<CreateEmployee> {

    private static final Logger LOGGER = Logger.getLogger(CreateEmployeeHandler.class.getName());

    private final EmployeeRepository repository;
    private final EventPublisher eventPublisher;

    /**
     * Creates a new CreateEmployeeHandler.
     * 
     * @param repository the employee repository
     * @param eventPublisher the event publisher
     */
    @Inject
    public CreateEmployeeHandler(EmployeeRepository repository, EventPublisher eventPublisher) {
        this.repository = repository;
        this.eventPublisher = eventPublisher;
    }

    /**
     * Handles the CreateEmployee command.
     * 
     * <p>This method creates a new Employee aggregate from the command data,
     * persists it, and publishes any resulting domain events.</p>
     * 
     * @param command the command to handle
     * @throws NullPointerException if command is null
     * @throws com.hr.analytics.employee.domain.exception.DomainException if creation fails
     */
    @Override
    @Transactional
    public void handle(CreateEmployee command) {
        if (command == null) {
            throw new NullPointerException("CreateEmployee command cannot be null");
        }

        LOGGER.log(Level.INFO, "Creating employee: {0} ({1})", 
            new Object[]{command.getFullName(), command.getEmail()});

        // Create the position value object
        Position position = Position.of(
            command.getPositionTitle(),
            command.getLevel(),
            command.getDepartmentId()
        );

        // Create the employee aggregate using the domain factory method
        // This ensures all business rules are enforced
        Employee employee = Employee.create(
            command.getFirstName(),
            command.getLastName(),
            command.getEmail(),
            position,
            command.getSalary()
        );

        // Persist the employee
        repository.save(employee);

        // Pull and publish domain events
        List<DomainEvent> events = employee.pullPendingEvents();
        if (!events.isEmpty()) {
            eventPublisher.publishAll(events);
            LOGGER.log(Level.INFO, "Published {0} event(s) for employee {1}", 
                new Object[]{events.size(), employee.getId().asString()});
        }

        LOGGER.log(Level.INFO, "Successfully created employee with ID: {0}", 
            employee.getId().asString());
    }
}
