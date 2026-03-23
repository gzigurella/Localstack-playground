package com.hr.analytics.employee.domain.model;

import java.util.Objects;

/**
 * Value Object representing an employee's position in the organization.
 * 
 * <p>This is an immutable value object that encapsulates the job title,
 * seniority level, and department association for an employee's position.</p>
 * 
 * <p>Invariants:</p>
 * <ul>
 *   <li>Title must not be null or blank</li>
 *   <li>Level must not be null</li>
 *   <li>DepartmentId must not be null</li>
 * </ul>
 */
public final class Position {
    
    private final String title;
    private final Level level;
    private final DepartmentId departmentId;
    
    /**
     * Private constructor - use factory method.
     * 
     * @param title the job title
     * @param level the seniority level
     * @param departmentId the department identifier
     */
    private Position(String title, Level level, DepartmentId departmentId) {
        Objects.requireNonNull(title, "Title cannot be null");
        Objects.requireNonNull(level, "Level cannot be null");
        Objects.requireNonNull(departmentId, "DepartmentId cannot be null");
        
        if (title.isBlank()) {
            throw new IllegalArgumentException("Title cannot be blank");
        }
        
        this.title = title.trim();
        this.level = level;
        this.departmentId = departmentId;
    }
    
    /**
     * Creates a new Position instance.
     * 
     * @param title the job title
     * @param level the seniority level
     * @param departmentId the department identifier
     * @return a new Position instance
     * @throws NullPointerException if any parameter is null
     * @throws IllegalArgumentException if title is blank
     */
    public static Position of(String title, Level level, DepartmentId departmentId) {
        return new Position(title, level, departmentId);
    }
    
    /**
     * Returns the job title.
     * 
     * @return the title
     */
    public String getTitle() {
        return title;
    }
    
    /**
     * Returns the seniority level.
     * 
     * @return the level
     */
    public Level getLevel() {
        return level;
    }
    
    /**
     * Returns the department identifier.
     * 
     * @return the departmentId
     */
    public DepartmentId getDepartmentId() {
        return departmentId;
    }
    
    /**
     * Creates a new Position with a different title.
     * 
     * @param newTitle the new title
     * @return a new Position instance
     */
    public Position withTitle(String newTitle) {
        return new Position(newTitle, this.level, this.departmentId);
    }
    
    /**
     * Creates a new Position with a different level.
     * 
     * @param newLevel the new level
     * @return a new Position instance
     */
    public Position withLevel(Level newLevel) {
        return new Position(this.title, newLevel, this.departmentId);
    }
    
    /**
     * Creates a new Position with a different department.
     * 
     * @param newDepartmentId the new department ID
     * @return a new Position instance
     */
    public Position withDepartment(DepartmentId newDepartmentId) {
        return new Position(this.title, this.level, newDepartmentId);
    }
    
    /**
     * Checks if this position is in a specific department.
     * 
     * @param departmentId the department to check
     * @return true if the position is in the department
     */
    public boolean isInDepartment(DepartmentId departmentId) {
        return this.departmentId.equals(departmentId);
    }
    
    /**
     * Checks if this position is on the technical track.
     * 
     * @return true if technical track
     */
    public boolean isTechnicalTrack() {
        return level.isTechnicalTrack();
    }
    
    /**
     * Checks if this position is on the management track.
     * 
     * @return true if management track
     */
    public boolean isManagementTrack() {
        return level.isManagementTrack();
    }
    
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Position position = (Position) o;
        return Objects.equals(title, position.title) &&
               level == position.level &&
               Objects.equals(departmentId, position.departmentId);
    }
    
    @Override
    public int hashCode() {
        return Objects.hash(title, level, departmentId);
    }
    
    @Override
    public String toString() {
        return String.format("Position{title='%s', level=%s, departmentId=%s}",
            title, level, departmentId.asString());
    }
}
