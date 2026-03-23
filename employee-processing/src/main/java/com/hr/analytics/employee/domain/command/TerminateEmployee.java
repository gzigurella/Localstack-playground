package com.hr.analytics.employee.domain.command;

import com.hr.analytics.employee.domain.model.EmployeeId;

import java.time.Instant;
import java.util.Objects;

/**
 * Command to terminate an employee.
 * 
 * <p>This is a terminal operation - once terminated, an employee cannot
 * be modified further.</p>
 * 
 * <p>This command validates that:</p>
 * <ul>
 *   <li>The employee ID is not null</li>
 *   <li>The termination date is not null</li>
 * </ul>
 * 
 * <p>Business rules enforced by the aggregate:</p>
 * <ul>
 *   <li>Cannot terminate an already terminated employee</li>
 * </ul>
 */
public final class TerminateEmployee implements Command {
    
    private static final long serialVersionUID = 1L;
    
    private final EmployeeId employeeId;
    private final Instant terminationDate;
    private final String reason;
    private final boolean eligibleForRehire;
    private final Instant createdAt;
    private final String initiatedBy;
    private final String correlationId;
    
    /**
     * Private constructor - use factory methods or Builder.
     */
    private TerminateEmployee(Builder builder) {
        this.employeeId = Objects.requireNonNull(builder.employeeId, "Employee ID cannot be null");
        this.terminationDate = Objects.requireNonNull(builder.terminationDate, "Termination date cannot be null");
        this.reason = builder.reason;
        this.eligibleForRehire = builder.eligibleForRehire;
        this.createdAt = builder.createdAt != null ? builder.createdAt : Instant.now();
        this.initiatedBy = builder.initiatedBy;
        this.correlationId = builder.correlationId != null ? 
            builder.correlationId : java.util.UUID.randomUUID().toString();
    }
    
    // Factory methods
    
    /**
     * Creates a TerminateEmployee command with immediate effect.
     * 
     * @param employeeId the employee ID
     * @param reason the reason for termination
     * @return a new TerminateEmployee command
     */
    public static TerminateEmployee now(EmployeeId employeeId, String reason) {
        return builder()
            .employeeId(employeeId)
            .terminationDate(Instant.now())
            .reason(reason)
            .build();
    }
    
    /**
     * Creates a TerminateEmployee command with a specific date.
     * 
     * @param employeeId the employee ID
     * @param terminationDate the termination date
     * @param reason the reason for termination
     * @return a new TerminateEmployee command
     */
    public static TerminateEmployee of(EmployeeId employeeId, Instant terminationDate, String reason) {
        return builder()
            .employeeId(employeeId)
            .terminationDate(terminationDate)
            .reason(reason)
            .build();
    }
    
    // Getters
    
    public EmployeeId getEmployeeId() {
        return employeeId;
    }
    
    public Instant getTerminationDate() {
        return terminationDate;
    }
    
    public String getReason() {
        return reason;
    }
    
    public boolean isEligibleForRehire() {
        return eligibleForRehire;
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
     * Checks if the termination is effective immediately.
     * 
     * @return true if termination date is now or in the past
     */
    public boolean isEffectiveImmediately() {
        return !terminationDate.isAfter(Instant.now());
    }
    
    /**
     * Creates a new builder for TerminateEmployee.
     * 
     * @return a new builder instance
     */
    public static Builder builder() {
        return new Builder();
    }
    
    /**
     * Builder for TerminateEmployee command.
     */
    public static final class Builder {
        private EmployeeId employeeId;
        private Instant terminationDate;
        private String reason;
        private boolean eligibleForRehire = true; // Default to eligible
        private Instant createdAt;
        private String initiatedBy;
        private String correlationId;
        
        public Builder employeeId(EmployeeId employeeId) {
            this.employeeId = employeeId;
            return this;
        }
        
        public Builder terminationDate(Instant terminationDate) {
            this.terminationDate = terminationDate;
            return this;
        }
        
        /**
         * Sets the termination date to now (immediate termination).
         * 
         * @return this builder
         */
        public Builder terminateNow() {
            this.terminationDate = Instant.now();
            return this;
        }
        
        public Builder reason(String reason) {
            this.reason = reason;
            return this;
        }
        
        public Builder eligibleForRehire(boolean eligibleForRehire) {
            this.eligibleForRehire = eligibleForRehire;
            return this;
        }
        
        /**
         * Marks the employee as not eligible for rehire.
         * 
         * @return this builder
         */
        public Builder notEligibleForRehire() {
            this.eligibleForRehire = false;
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
         * Builds the TerminateEmployee command.
         * 
         * @return a new TerminateEmployee instance
         */
        public TerminateEmployee build() {
            return new TerminateEmployee(this);
        }
    }
    
    @Override
    public String toString() {
        return String.format(
            "TerminateEmployee{employeeId=%s, terminationDate=%s, reason='%s', eligibleForRehire=%s}",
            employeeId.asString(), terminationDate, reason, eligibleForRehire);
    }
}
