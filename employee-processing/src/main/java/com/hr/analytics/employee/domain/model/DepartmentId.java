package com.hr.analytics.employee.domain.model;

import java.util.Objects;
import java.util.UUID;

/**
 * Value Object representing a unique department identifier.
 * 
 * <p>This is an immutable value object that encapsulates a UUID-based identifier
 * for departments in the organization. It provides type safety and distinguishes
 * department identifiers from other UUID-based IDs in the system.</p>
 * 
 * <p>Invariants:</p>
 * <ul>
 *   <li>The underlying UUID must not be null</li>
 * </ul>
 */
public final class DepartmentId {
    
    private final UUID value;
    
    /**
     * Private constructor - use factory methods.
     * 
     * @param value the UUID value
     * @throws NullPointerException if value is null
     */
    private DepartmentId(UUID value) {
        this.value = Objects.requireNonNull(value, "Department ID value cannot be null");
    }
    
    /**
     * Creates a new DepartmentId with a randomly generated UUID.
     * 
     * @return a new DepartmentId instance
     */
    public static DepartmentId generate() {
        return new DepartmentId(UUID.randomUUID());
    }
    
    /**
     * Creates a DepartmentId from an existing UUID.
     * 
     * @param value the UUID value
     * @return a new DepartmentId instance
     * @throws NullPointerException if value is null
     */
    public static DepartmentId of(UUID value) {
        return new DepartmentId(value);
    }
    
    /**
     * Creates a DepartmentId from a string representation of a UUID.
     * 
     * @param value the string representation of the UUID
     * @return a new DepartmentId instance
     * @throws NullPointerException if value is null
     * @throws IllegalArgumentException if the string is not a valid UUID
     */
    public static DepartmentId of(String value) {
        Objects.requireNonNull(value, "Department ID string cannot be null");
        try {
            return new DepartmentId(UUID.fromString(value));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                "Invalid Department ID format: '" + value + "'. Expected UUID format.", e);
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
     * Returns the string representation of the department ID.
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
        DepartmentId that = (DepartmentId) o;
        return Objects.equals(value, that.value);
    }
    
    @Override
    public int hashCode() {
        return Objects.hash(value);
    }
    
    @Override
    public String toString() {
        return "DepartmentId{" + value + '}';
    }
}
