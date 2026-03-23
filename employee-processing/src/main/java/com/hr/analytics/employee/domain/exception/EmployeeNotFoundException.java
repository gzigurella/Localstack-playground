package com.hr.analytics.employee.domain.exception;

import com.hr.analytics.employee.domain.model.EmployeeId;

/**
 * Exception thrown when an employee cannot be found in the system.
 * 
 * <p>This exception is thrown by repositories or services when attempting
 * to retrieve, update, or perform operations on an employee that does not
 * exist in the system.</p>
 */
public final class EmployeeNotFoundException extends DomainException {
    
    private static final long serialVersionUID = 1L;
    private static final String ERROR_CODE = "EMPLOYEE_NOT_FOUND";
    
    private final transient EmployeeId employeeId;
    
    /**
     * Constructs a new EmployeeNotFoundException for the specified employee ID.
     * 
     * @param employeeId the ID of the employee that was not found
     */
    public EmployeeNotFoundException(EmployeeId employeeId) {
        super(String.format("Employee not found with ID: %s", employeeId.asString()), ERROR_CODE);
        this.employeeId = employeeId;
    }
    
    /**
     * Constructs a new EmployeeNotFoundException with a custom message.
     * 
     * @param employeeId the ID of the employee that was not found
     * @param message the custom error message
     */
    public EmployeeNotFoundException(EmployeeId employeeId, String message) {
        super(message, ERROR_CODE);
        this.employeeId = employeeId;
    }
    
    /**
     * Returns the employee ID that was not found.
     * 
     * @return the employee ID
     */
    public EmployeeId getEmployeeId() {
        return employeeId;
    }
}
