package com.hr.analytics.employee.domain.service;

import com.hr.analytics.employee.domain.model.DepartmentId;
import com.hr.analytics.employee.domain.model.Employee;
import com.hr.analytics.employee.domain.model.EmployeeId;

import java.util.List;
import java.util.Optional;

/**
 * Repository interface for Employee aggregate persistence.
 * 
 * <p>This is a Port in the hexagonal architecture pattern. It defines the
 * contract for employee persistence without depending on any specific
 * persistence technology.</p>
 * 
 * <p>The implementation (Adapter) will be provided by the infrastructure layer,
 * allowing the domain to remain independent of persistence concerns.</p>
 * 
 * <p>This repository follows the Collection-oriented pattern where:</p>
 * <ul>
 *   <li>save() handles both insert and update</li>
 *   <li>Deletion is explicit</li>
 *   <li>Queries return domain objects, not data transfer objects</li>
 * </ul>
 * 
 * <p>All methods are designed to work with the domain model directly,
 * ensuring that business rules and invariants are preserved.</p>
 */
public interface EmployeeRepository {
    
    /**
     * Finds an employee by their unique identifier.
     * 
     * <p>Returns an Optional to handle the case where the employee
     * doesn't exist without throwing an exception.</p>
     * 
     * @param employeeId the employee identifier
     * @return an Optional containing the employee, or empty if not found
     * @throws NullPointerException if employeeId is null
     */
    Optional<Employee> findById(EmployeeId employeeId);
    
    /**
     * Finds all employees in a specific department.
     * 
     * <p>This query is useful for department-level operations and reporting.</p>
     * 
     * @param departmentId the department identifier
     * @return a list of employees in the department, never null
     * @throws NullPointerException if departmentId is null
     */
    List<Employee> findByDepartment(DepartmentId departmentId);
    
    /**
     * Saves an employee to the repository.
     * 
     * <p>This method handles both creation and update based on whether
     * the employee already exists. The implementation should ensure
     * that all domain events are properly handled after persistence.</p>
     * 
     * <p>Implementations should:</p>
     * <ul>
     *   <li>Validate optimistic locking if applicable</li>
     *   <li>Persist the employee state</li>
     *   <li>Not clear pending events (that's the application layer's responsibility)</li>
     * </ul>
     * 
     * @param employee the employee to save
     * @throws NullPointerException if employee is null
     * @throws com.hr.analytics.employee.domain.exception.DomainException if persistence fails
     */
    void save(Employee employee);
    
    /**
     * Deletes an employee from the repository.
     * 
     * <p>This is a hard delete. For soft delete scenarios, use the
     * {@code terminate()} method on the Employee aggregate instead.</p>
     * 
     * <p>Note: This method should be used with caution as it permanently
     * removes the employee record. In most cases, termination is preferred.</p>
     * 
     * @param employeeId the identifier of the employee to delete
     * @throws NullPointerException if employeeId is null
     */
    void delete(EmployeeId employeeId);
    
    /**
     * Checks if an employee exists with the given identifier.
     * 
     * <p>This is a lightweight alternative to findById when you only
     * need to check existence.</p>
     * 
     * @param employeeId the employee identifier
     * @return true if the employee exists
     * @throws NullPointerException if employeeId is null
     */
    default boolean existsById(EmployeeId employeeId) {
        return findById(employeeId).isPresent();
    }
    
    /**
     * Finds all employees in the repository.
     * 
     * <p>Use with caution for large datasets. Consider using paginated
     * queries in the application layer for production use.</p>
     * 
     * @return a list of all employees, never null
     */
    List<Employee> findAll();
    
    /**
     * Counts the total number of employees.
     * 
     * @return the total count of employees
     */
    long count();
    
    /**
     * Counts the number of employees in a specific department.
     * 
     * @param departmentId the department identifier
     * @return the count of employees in the department
     * @throws NullPointerException if departmentId is null
     */
    long countByDepartment(DepartmentId departmentId);
}
