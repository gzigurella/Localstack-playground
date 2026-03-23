package com.hr.analytics.employee.domain.event;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Domain event emitted when a new employee is created in the system.
 * 
 * <p>This event captures all the initial state of an employee at creation time,
 * allowing subscribers to react to new employee additions (e.g., provisioning
 * accounts, sending welcome emails, updating analytics).</p>
 * 
 * @param eventId unique identifier for this event
 * @param occurredAt timestamp when the event occurred
 * @param aggregateId the employee ID
 * @param version the aggregate version (always 1 for creation)
 * @param firstName the employee's first name
 * @param lastName the employee's last name
 * @param email the employee's email address
 * @param positionTitle the job title
 * @param level the seniority level
 * @param departmentId the department ID
 * @param salaryAmount the initial salary amount
 * @param salaryCurrency the salary currency
 */
public record EmployeeCreated(
    String eventId,
    Instant occurredAt,
    String aggregateId,
    long version,
    String firstName,
    String lastName,
    String email,
    String positionTitle,
    String level,
    String departmentId,
    String salaryAmount,
    String salaryCurrency
) implements DomainEvent {
    
    /**
     * Creates a new EmployeeCreated event.
     * 
     * @param aggregateId the employee ID
     * @param firstName the first name
     * @param lastName the last name
     * @param email the email address
     * @param positionTitle the job title
     * @param level the seniority level
     * @param departmentId the department ID
     * @param salaryAmount the salary amount
     * @param salaryCurrency the salary currency
     * @return a new EmployeeCreated event
     */
    public static EmployeeCreated of(
            String aggregateId,
            String firstName,
            String lastName,
            String email,
            String positionTitle,
            String level,
            String departmentId,
            String salaryAmount,
            String salaryCurrency) {
        return new EmployeeCreated(
            UUID.randomUUID().toString(),
            Instant.now(),
            aggregateId,
            1L,
            firstName,
            lastName,
            email,
            positionTitle,
            level,
            departmentId,
            salaryAmount,
            salaryCurrency
        );
    }
    
    @Override
    public String aggregateType() {
        return "Employee";
    }
    
    @Override
    public Map<String, Object> eventData() {
        return Map.of(
            "firstName", firstName,
            "lastName", lastName,
            "email", email,
            "positionTitle", positionTitle,
            "level", level,
            "departmentId", departmentId,
            "salaryAmount", salaryAmount,
            "salaryCurrency", salaryCurrency
        );
    }
    
    /**
     * Returns the full name of the employee.
     * 
     * @return first name + last name
     */
    public String fullName() {
        return firstName + " " + lastName;
    }
}
