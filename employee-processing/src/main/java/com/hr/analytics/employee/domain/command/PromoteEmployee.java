package com.hr.analytics.employee.domain.command;

import com.hr.analytics.employee.domain.model.EmployeeId;
import com.hr.analytics.employee.domain.model.Level;

import java.time.Instant;
import java.util.Objects;

/**
 * Command to promote an employee to a higher level.
 * 
 * <p>This command validates that:</p>
 * <ul>
 *   <li>The employee ID is not null</li>
 *   <li>The target level is not null</li>
 * </ul>
 * 
 * <p>Business rules enforced by the aggregate:</p>
 * <ul>
 *   <li>Cannot skip levels (must be sequential)</li>
 *   <li>Cannot promote terminated employee</li>
 *   <li>Target level must be higher than current</li>
 * </ul>
 */
public final class PromoteEmployee implements Command {
    
    private static final long serialVersionUID = 1L;
    
    private final EmployeeId employeeId;
    private final Level targetLevel;
    private final String newTitle;
    private final String reason;
    private final Instant createdAt;
    private final String initiatedBy;
    private final String correlationId;
    
    /**
     * Private constructor - use factory methods or Builder.
     */
    private PromoteEmployee(Builder builder) {
        this.employeeId = Objects.requireNonNull(builder.employeeId, "Employee ID cannot be null");
        this.targetLevel = Objects.requireNonNull(builder.targetLevel, "Target level cannot be null");
        this.newTitle = builder.newTitle;
        this.reason = builder.reason;
        this.createdAt = builder.createdAt != null ? builder.createdAt : Instant.now();
        this.initiatedBy = builder.initiatedBy;
        this.correlationId = builder.correlationId != null ? 
            builder.correlationId : java.util.UUID.randomUUID().toString();
    }
    
    // Factory methods
    
    /**
     * Creates a PromoteEmployee command.
     * 
     * @param employeeId the employee ID
     * @param targetLevel the target level
     * @return a new PromoteEmployee command
     */
    public static PromoteEmployee of(EmployeeId employeeId, Level targetLevel) {
        return builder()
            .employeeId(employeeId)
            .targetLevel(targetLevel)
            .build();
    }
    
    /**
     * Creates a PromoteEmployee command with a new title.
     * 
     * @param employeeId the employee ID
     * @param targetLevel the target level
     * @param newTitle the new job title
     * @return a new PromoteEmployee command
     */
    public static PromoteEmployee of(EmployeeId employeeId, Level targetLevel, String newTitle) {
        return builder()
            .employeeId(employeeId)
            .targetLevel(targetLevel)
            .newTitle(newTitle)
            .build();
    }
    
    // Getters
    
    public EmployeeId getEmployeeId() {
        return employeeId;
    }
    
    public Level getTargetLevel() {
        return targetLevel;
    }
    
    public String getNewTitle() {
        return newTitle;
    }
    
    public String getReason() {
        return reason;
    }
    
    @Override
    public Instant createdAt() {
        return createdAt;
    }
    
    @Override
    public String initiatedBy() {
        return initiatedBy;
    }
    
    @Override
    public String correlationId() {
        return correlationId;
    }
    
    /**
     * Creates a new builder for PromoteEmployee.
     * 
     * @return a new builder instance
     */
    public static Builder builder() {
        return new Builder();
    }
    
    /**
     * Builder for PromoteEmployee command.
     */
    public static final class Builder {
        private EmployeeId employeeId;
        private Level targetLevel;
        private String newTitle;
        private String reason;
        private Instant createdAt;
        private String initiatedBy;
        private String correlationId;
        
        public Builder employeeId(EmployeeId employeeId) {
            this.employeeId = employeeId;
            return this;
        }
        
        public Builder targetLevel(Level targetLevel) {
            this.targetLevel = targetLevel;
            return this;
        }
        
        public Builder newTitle(String newTitle) {
            this.newTitle = newTitle;
            return this;
        }
        
        public Builder reason(String reason) {
            this.reason = reason;
            return this;
        }
        
        public Builder createdAt(Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }
        
        public Builder initiatedBy(String initiatedBy) {
            this.initiatedBy = initiatedBy;
            return this;
        }
        
        public Builder correlationId(String correlationId) {
            this.correlationId = correlationId;
            return this;
        }
        
        /**
         * Builds the PromoteEmployee command.
         * 
         * @return a new PromoteEmployee instance
         */
        public PromoteEmployee build() {
            return new PromoteEmployee(this);
        }
    }
    
    @Override
    public String toString() {
        return String.format(
            "PromoteEmployee{employeeId=%s, targetLevel=%s, newTitle='%s'}",
            employeeId.asString(), targetLevel, newTitle);
    }
}
