package com.hr.analytics.career.domain.model;

/**
 * Interface for timeline repositories.
 * 
 * <p>This interface defines the contract for storing and retrieving
 * career timelines. Implementations can use different persistence mechanisms.</p>
 */
public interface TimelineRepository {
    
    /**
     * Finds a timeline by employee ID.
     * 
     * @param employeeId the employee ID
     * @return the timeline, or null if not found
     */
    CareerTimeline findByEmployeeId(String employeeId);
    
    /**
     * Saves a timeline.
     * 
     * @param timeline the timeline to save
     */
    void save(CareerTimeline timeline);
    
    /**
     * Checks if a timeline exists for an employee.
     * 
     * @param employeeId the employee ID
     * @return true if timeline exists
     */
    boolean exists(String employeeId);
    
    /**
     * Deletes a timeline.
     * 
     * @param employeeId the employee ID
     */
    void delete(String employeeId);
}
