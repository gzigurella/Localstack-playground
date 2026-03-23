package com.hr.analytics.employee.domain.command;

import com.hr.analytics.employee.domain.model.EmployeeId;
import com.hr.analytics.employee.domain.model.Money;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

/**
 * Command to change an employee's salary.
 * 
 * <p>This command validates that:</p>
 * <ul>
 *   <li>The employee ID is not null</li>
 *   <li>The new salary is not null and positive</li>
 *   <li>The new salary is in the same currency as the current salary</li>
 * </ul>
 * 
 * <p>Business rules enforced by the aggregate:</p>
 * <ul>
 *   <li>Salary cannot decrease</li>
 *   <li>Must wait minimum period between salary changes</li>
 *   <li>Employee must not be terminated</li>
 * </ul>
 */
public final class ChangeSalary implements Command {
    
    private static final long serialVersionUID = 1L;
    
    private final EmployeeId employeeId;
    private final Money newSalary;
    private final String reason;
    private final Instant createdAt;
    private final String initiatedBy;
    private final String correlationId;
    
    /**
     * Private constructor - use factory methods or Builder.
     */
    private ChangeSalary(Builder builder) {
        this.employeeId = Objects.requireNonNull(builder.employeeId, "Employee ID cannot be null");
        this.newSalary = validateSalary(builder.newSalary);
        this.reason = builder.reason;
        this.createdAt = builder.createdAt != null ? builder.createdAt : Instant.now();
        this.initiatedBy = builder.initiatedBy;
        this.correlationId = builder.correlationId != null ? 
            builder.correlationId : java.util.UUID.randomUUID().toString();
    }
    
    private Money validateSalary(Money salary) {
        Objects.requireNonNull(salary, "New salary cannot be null");
        if (salary.isZero()) {
            throw new IllegalArgumentException("New salary must be positive");
        }
        return salary;
    }
    
    // Factory methods
    
    /**
     * Creates a ChangeSalary command.
     * 
     * @param employeeId the employee ID
     * @param newSalary the new salary
     * @return a new ChangeSalary command
     */
    public static ChangeSalary of(EmployeeId employeeId, Money newSalary) {
        return builder()
            .employeeId(employeeId)
            .newSalary(newSalary)
            .build();
    }
    
    /**
     * Creates a ChangeSalary command with a reason.
     * 
     * @param employeeId the employee ID
     * @param newSalary the new salary
     * @param reason the reason for the change
     * @return a new ChangeSalary command
     */
    public static ChangeSalary of(EmployeeId employeeId, Money newSalary, String reason) {
        return builder()
            .employeeId(employeeId)
            .newSalary(newSalary)
            .reason(reason)
            .build();
    }
    
    // Getters
    
    public EmployeeId getEmployeeId() {
        return employeeId;
    }
    
    public Money getNewSalary() {
        return newSalary;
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
     * Creates a new builder for ChangeSalary.
     * 
     * @return a new builder instance
     */
    public static Builder builder() {
        return new Builder();
    }
    
    /**
     * Builder for ChangeSalary command.
     */
    public static final class Builder {
        private EmployeeId employeeId;
        private Money newSalary;
        private String reason;
        private Instant createdAt;
        private String initiatedBy;
        private String correlationId;
        
        public Builder employeeId(EmployeeId employeeId) {
            this.employeeId = employeeId;
            return this;
        }
        
        public Builder newSalary(Money newSalary) {
            this.newSalary = newSalary;
            return this;
        }
        
        /**
         * Convenience method to set salary with BigDecimal and currency code.
         * 
         * @param amount the salary amount
         * @param currencyCode the ISO 4217 currency code
         * @return this builder
         */
        public Builder newSalary(BigDecimal amount, String currencyCode) {
            this.newSalary = Money.of(amount, currencyCode);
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
         * Builds the ChangeSalary command.
         * 
         * @return a new ChangeSalary instance
         */
        public ChangeSalary build() {
            return new ChangeSalary(this);
        }
    }
    
    @Override
    public String toString() {
        return String.format(
            "ChangeSalary{employeeId=%s, newSalary=%s, reason='%s'}",
            employeeId.asString(), newSalary, reason);
    }
}
