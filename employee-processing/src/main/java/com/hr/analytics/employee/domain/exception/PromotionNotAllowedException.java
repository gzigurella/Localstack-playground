package com.hr.analytics.employee.domain.exception;

import com.hr.analytics.employee.domain.model.EmployeeId;
import com.hr.analytics.employee.domain.model.Level;

/**
 * Exception thrown when an invalid promotion is attempted.
 * 
 * <p>This exception is thrown when:</p>
 * <ul>
 *   <li>Attempting to skip levels in promotion (must go sequentially)</li>
 *   <li>Attempting to promote a terminated employee</li>
 *   <li>Attempting an invalid level transition (e.g., Director to Junior)</li>
 * </ul>
 */
public final class PromotionNotAllowedException extends DomainException {
    
    private static final long serialVersionUID = 1L;
    private static final String ERROR_CODE = "PROMOTION_NOT_ALLOWED";
    
    private final transient EmployeeId employeeId;
    private final Level currentLevel;
    private final Level targetLevel;
    private final String reason;
    
    /**
     * Constructs an exception for level skip attempts.
     * 
     * @param employeeId the employee ID
     * @param currentLevel the current level
     * @param targetLevel the attempted target level
     */
    public PromotionNotAllowedException(EmployeeId employeeId, Level currentLevel, Level targetLevel) {
        super(String.format(
            "Cannot promote employee %s from %s to %s. Level skipping is not allowed. " +
            "Promotions must be sequential in the technical track.",
            employeeId.asString(), currentLevel, targetLevel),
            ERROR_CODE);
        this.employeeId = employeeId;
        this.currentLevel = currentLevel;
        this.targetLevel = targetLevel;
        this.reason = "LEVEL_SKIP_NOT_ALLOWED";
    }
    
    /**
     * Creates an exception for terminated employee promotion attempts.
     * 
     * @param employeeId the employee ID
     * @return the exception instance
     */
    public static PromotionNotAllowedException forTerminatedEmployee(EmployeeId employeeId) {
        return new PromotionNotAllowedException(
            employeeId,
            null,
            null,
            "EMPLOYEE_TERMINATED",
            String.format("Cannot promote terminated employee: %s", employeeId.asString())
        );
    }
    
    /**
     * Creates an exception for invalid level transitions.
     * 
     * @param employeeId the employee ID
     * @param currentLevel the current level
     * @param targetLevel the attempted target level
     * @return the exception instance
     */
    public static PromotionNotAllowedException invalidTransition(
            EmployeeId employeeId, Level currentLevel, Level targetLevel) {
        return new PromotionNotAllowedException(
            employeeId,
            currentLevel,
            targetLevel,
            "INVALID_LEVEL_TRANSITION",
            String.format(
                "Invalid promotion from %s to %s for employee %s",
                currentLevel, targetLevel, employeeId.asString())
        );
    }
    
    /**
     * Creates an exception for employees already at maximum level.
     * 
     * @param employeeId the employee ID
     * @param currentLevel the current (maximum) level
     * @return the exception instance
     */
    public static PromotionNotAllowedException alreadyAtMaximumLevel(EmployeeId employeeId, Level currentLevel) {
        return new PromotionNotAllowedException(
            employeeId,
            currentLevel,
            null,
            "ALREADY_AT_MAXIMUM_LEVEL",
            String.format(
                "Employee %s is already at level %s with no higher level available",
                employeeId.asString(), currentLevel)
        );
    }
    
    /**
     * Private constructor for custom exception instances.
     */
    private PromotionNotAllowedException(
            EmployeeId employeeId, 
            Level currentLevel, 
            Level targetLevel,
            String reason,
            String message) {
        super(message, ERROR_CODE);
        this.employeeId = employeeId;
        this.currentLevel = currentLevel;
        this.targetLevel = targetLevel;
        this.reason = reason;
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
     * Returns the current level of the employee.
     * 
     * @return the current level, or null if not applicable
     */
    public Level getCurrentLevel() {
        return currentLevel;
    }
    
    /**
     * Returns the target level that was attempted.
     * 
     * @return the target level, or null if not applicable
     */
    public Level getTargetLevel() {
        return targetLevel;
    }
    
    /**
     * Returns the reason code for the promotion failure.
     * 
     * @return the reason code
     */
    public String getReason() {
        return reason;
    }
}
