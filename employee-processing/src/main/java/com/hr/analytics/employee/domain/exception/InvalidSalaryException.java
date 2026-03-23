package com.hr.analytics.employee.domain.exception;

import com.hr.analytics.employee.domain.model.EmployeeId;
import com.hr.analytics.employee.domain.model.Money;

import java.math.BigDecimal;

/**
 * Exception thrown when an invalid salary operation is attempted.
 * 
 * <p>This exception is thrown when:</p>
 * <ul>
 *   <li>Attempting to decrease an employee's salary</li>
 *   <li>Attempting to change salary before the minimum waiting period</li>
 *   <li>Providing a negative salary amount</li>
 * </ul>
 */
public final class InvalidSalaryException extends DomainException {
    
    private static final long serialVersionUID = 1L;
    private static final String ERROR_CODE = "INVALID_SALARY_OPERATION";
    
    private final transient EmployeeId employeeId;
    private final String violationType;
    
    /**
     * Constructs an exception for salary decrease attempts.
     * 
     * @param employeeId the employee ID
     * @param currentSalary the current salary
     * @param proposedSalary the proposed (lower) salary
     */
    public InvalidSalaryException(EmployeeId employeeId, Money currentSalary, Money proposedSalary) {
        super(String.format(
            "Cannot decrease salary for employee %s. Current: %s, Proposed: %s",
            employeeId.asString(), currentSalary, proposedSalary),
            ERROR_CODE);
        this.employeeId = employeeId;
        this.violationType = "SALARY_DECREASE";
    }
    
    /**
     * Constructs an exception for minimum waiting period violations.
     * 
     * @param employeeId the employee ID
     * @param monthsSinceLastChange months since last salary change
     * @param requiredMonths required minimum months
     */
    public InvalidSalaryException(EmployeeId employeeId, long monthsSinceLastChange, int requiredMonths) {
        super(String.format(
            "Cannot change salary for employee %s. Only %d months since last change, minimum required: %d months",
            employeeId.asString(), monthsSinceLastChange, requiredMonths),
            ERROR_CODE);
        this.employeeId = employeeId;
        this.violationType = "MINIMUM_PERIOD_NOT_MET";
    }
    
    /**
     * Constructs an exception for terminated employees.
     * 
     * @param employeeId the employee ID
     */
    public static InvalidSalaryException forTerminatedEmployee(EmployeeId employeeId) {
        return new InvalidSalaryException(
            employeeId,
            "Cannot change salary for terminated employee: " + employeeId.asString(),
            "TERMINATED_EMPLOYEE"
        );
    }
    
    /**
     * Constructs a generic invalid salary exception.
     * 
     * @param employeeId the employee ID
     * @param message the error message
     * @param violationType the type of violation
     */
    private InvalidSalaryException(EmployeeId employeeId, String message, String violationType) {
        super(message, ERROR_CODE);
        this.employeeId = employeeId;
        this.violationType = violationType;
    }
    
    /**
     * Returns the employee ID associated with this exception.
     * 
     * @return the employee ID
     */
    public EmployeeId getEmployeeId() {
        return employeeId;
    }
    
    /**
     * Returns the type of salary violation.
     * 
     * @return the violation type
     */
    public String getViolationType() {
        return violationType;
    }
}
