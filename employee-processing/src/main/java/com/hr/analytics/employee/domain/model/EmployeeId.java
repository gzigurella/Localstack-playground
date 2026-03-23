package com.hr.analytics.employee.domain.model;

import java.util.Objects;
import java.util.UUID;

/**
 * Value Object representing a unique employee identifier.
 * 
 * <p>This is an immutable value object that encapsulates a UUID-based identifier
 * for employees in the system. It provides type safety and prevents primitive
 * obsession in the domain model.</p>
 * 
 * <p>Invariants:</p>
 * <ul>
 *   <li>The underlying UUID must not be null</li>
 * </ul>
 */
public final class EmployeeId {
    
    private final UUID value;
    
    /**
     * Private constructor - use factory methods.
     * 
     * @param value the UUID value
     * @throws NullPointerException if value is null
     */
    private EmployeeId(UUID value) {
        this.value = Objects.requireNonNull(value, "Employee ID value cannot be null");
    }
    
    /**
     * Creates a new EmployeeId with a randomly generated UUID.
     * 
     * @return a new EmployeeId instance
     */
    public static EmployeeId generate() {
        return new EmployeeId(UUID.randomUUID());
    }
    
    /**
     * Creates an EmployeeId from an existing UUID.
     * 
     * @param value the UUID value
     * @return a new EmployeeId instance
     * @throws NullPointerException if value is null
     */
    public static EmployeeId of(UUID value) {
        return new EmployeeId(value);
    }
    
    /**
     * Creates an EmployeeId from a string representation of a UUID.
     * 
     * @param value the string representation of the UUID
     * @return a new EmployeeId instance
     * @throws NullPointerException if value is null
     * @throws IllegalArgumentException if the string is not a valid UUID
     */
    public static EmployeeId of(String value) {
        Objects.requireNonNull(value, "Employee ID string cannot be null");
        try {
            return new EmployeeId(UUID.fromString(value));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                "Invalid Employee ID format: '" + value + "'. Expected UUID format.", e);
        }
    }
    
    /**
     * Returns the underlying UUID value.
     * 
     * @return the UUID value
     */
    public UUID getValue() {
        return value;
    }
    
    /**
     * Returns the string representation of the employee ID.
     * 
     * @return the UUID as a string
     */
    public String asString() {
        return value.toString();
    }
    
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        EmployeeId that = (EmployeeId) o;
        return Objects.equals(value, that.value);
    }
    
    @Override
    public int hashCode() {
        return Objects.hash(value);
    }
    
    @Override
    public String toString() {
        return "EmployeeId{" + value + '}';
    }
}
