package com.hr.analytics.employee.application.query.handler;

import com.hr.analytics.employee.application.query.QueryBus;
import com.hr.analytics.employee.application.query.QueryHandler;
import com.hr.analytics.employee.domain.model.Employee;
import com.hr.analytics.employee.domain.service.EmployeeRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Query handler for retrieving a single employee.
 * 
 * <p>This handler processes {@link GetEmployeeQuery} queries by delegating
 * to the employee repository. It returns the employee aggregate or an
 * empty optional if not found.</p>
 * 
 * <p>For production use with large datasets, consider using a dedicated
 * read model/projection instead of loading the full aggregate.</p>
 * 
 * <p>Usage:</p>
 * <pre>{@code
 * @Inject
 * QueryBus queryBus;
 * 
 * Optional<Employee> employee = queryBus.execute(new GetEmployeeQuery(employeeId));
 * if (employee.isPresent()) {
 *     // Process employee
 * }
 * }</pre>
 * 
 * @see GetEmployeeQuery
 * @see EmployeeRepository
 */
@ApplicationScoped
public class GetEmployeeHandler implements QueryHandler<GetEmployeeQuery, Optional<Employee>> {

    private static final Logger LOGGER = Logger.getLogger(GetEmployeeHandler.class.getName());

    private final EmployeeRepository repository;

    /**
     * Creates a new GetEmployeeHandler.
     * 
     * @param repository the employee repository
     */
    @Inject
    public GetEmployeeHandler(EmployeeRepository repository) {
        this.repository = repository;
    }

    /**
     * Handles the GetEmployeeQuery by looking up the employee.
     * 
     * @param query the query to handle
     * @return an Optional containing the employee, or empty if not found
     * @throws NullPointerException if query is null
     */
    @Override
    public Optional<Employee> handle(GetEmployeeQuery query) {
        if (query == null) {
            throw new NullPointerException("GetEmployeeQuery cannot be null");
        }

        var employeeId = query.getEmployeeId();
        LOGGER.log(Level.FINE, "Looking up employee: {0}", employeeId.asString());

        return repository.findById(employeeId);
    }
}
