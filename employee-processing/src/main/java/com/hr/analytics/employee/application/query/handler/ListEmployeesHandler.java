package com.hr.analytics.employee.application.query.handler;

import com.hr.analytics.employee.application.query.QueryHandler;
import com.hr.analytics.employee.domain.model.Employee;
import com.hr.analytics.employee.domain.service.EmployeeRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Query handler for listing employees.
 * 
 * <p>This handler processes {@link ListEmployeesQuery} queries and supports
 * filtering by department. For large datasets, consider implementing
 * pagination in a future version.</p>
 * 
 * @see ListEmployeesQuery
 * @see EmployeeRepository
 */
@ApplicationScoped
public class ListEmployeesHandler implements QueryHandler<ListEmployeesQuery, List<Employee>> {

    private static final Logger LOGGER = Logger.getLogger(ListEmployeesHandler.class.getName());

    private final EmployeeRepository repository;

    /**
     * Creates a new ListEmployeesHandler.
     * 
     * @param repository the employee repository
     */
    @Inject
    public ListEmployeesHandler(EmployeeRepository repository) {
        this.repository = repository;
    }

    /**
     * Handles the ListEmployeesQuery.
     * 
     * @param query the query to handle
     * @return a list of employees matching the query criteria
     * @throws NullPointerException if query is null
     */
    @Override
    public List<Employee> handle(ListEmployeesQuery query) {
        if (query == null) {
            throw new NullPointerException("ListEmployeesQuery cannot be null");
        }

        List<Employee> employees;
        
        if (query.hasDepartmentFilter()) {
            var departmentId = query.getDepartmentId().orElseThrow();
            LOGGER.log(Level.FINE, "Listing employees for department: {0}", departmentId.asString());
            employees = repository.findByDepartment(departmentId);
        } else {
            LOGGER.log(Level.FINE, "Listing all employees");
            employees = repository.findAll();
        }

        LOGGER.log(Level.FINE, "Found {0} employee(s)", employees.size());
        return employees;
    }
}
