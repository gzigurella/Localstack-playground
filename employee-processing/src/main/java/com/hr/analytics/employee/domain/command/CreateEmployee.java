package com.hr.analytics.employee.domain.command;

import com.hr.analytics.employee.domain.model.DepartmentId;
import com.hr.analytics.employee.domain.model.Level;
import com.hr.analytics.employee.domain.model.Money;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Currency;
import java.util.Objects;

/**
 * Command to create a new employee in the system.
 * 
 * <p>This command encapsulates all the data required to create a new employee
 * and validates the input at construction time.</p>
 * 
 * <p>Required fields:</p>
 * <ul>
 *   <li>firstName - must not be blank</li>
 *   <li>lastName - must not be blank</li>
 *   <li>email - must be a valid email format</li>
 *   <li>positionTitle - must not be blank</li>
 *   <li>level - must not be null</li>
 *   <li>departmentId - must not be null</li>
 *   <li>salary - must not be null and must be positive</li>
 * </ul>
 */
public final class CreateEmployee implements Command {
    
    private static final long serialVersionUID = 1L;
    
    private final String firstName;
    private final String lastName;
    private final String email;
    private final String positionTitle;
    private final Level level;
    private final DepartmentId departmentId;
    private final Money salary;
    private final Instant createdAt;
    private final String initiatedBy;
    private final String correlationId;
    
    /**
     * Private constructor - use Builder.
     */
    private CreateEmployee(Builder builder) {
        this.firstName = validateNotBlank(builder.firstName, "First name");
        this.lastName = validateNotBlank(builder.lastName, "Last name");
        this.email = validateEmail(builder.email);
        this.positionTitle = validateNotBlank(builder.positionTitle, "Position title");
        this.level = Objects.requireNonNull(builder.level, "Level cannot be null");
        this.departmentId = Objects.requireNonNull(builder.departmentId, "Department ID cannot be null");
        this.salary = validateSalary(builder.salary);
        this.createdAt = builder.createdAt != null ? builder.createdAt : Instant.now();
        this.initiatedBy = builder.initiatedBy;
        this.correlationId = builder.correlationId != null ? 
            builder.correlationId : java.util.UUID.randomUUID().toString();
    }
    
    private String validateNotBlank(String value, String fieldName) {
        Objects.requireNonNull(value, fieldName + " cannot be null");
        if (value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " cannot be blank");
        }
        return value.trim();
    }
    
    private String validateEmail(String email) {
        String trimmed = validateNotBlank(email, "Email");
        if (!trimmed.contains("@") || trimmed.length() < 5) {
            throw new IllegalArgumentException("Invalid email format: " + email);
        }
        return trimmed.toLowerCase();
    }
    
    private Money validateSalary(Money salary) {
        Objects.requireNonNull(salary, "Salary cannot be null");
        if (salary.isZero()) {
            throw new IllegalArgumentException("Salary must be positive");
        }
        return salary;
    }
    
    // Getters
    
    public String getFirstName() {
        return firstName;
    }
    
    public String getLastName() {
        return lastName;
    }
    
    public String getEmail() {
        return email;
    }
    
    public String getPositionTitle() {
        return positionTitle;
    }
    
    public Level getLevel() {
        return level;
    }
    
    public DepartmentId getDepartmentId() {
        return departmentId;
    }
    
    public Money getSalary() {
        return salary;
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
     * Returns the employee's full name.
     * 
     * @return first name + last name
     */
    public String getFullName() {
        return firstName + " " + lastName;
    }
    
    /**
     * Creates a new builder for CreateEmployee.
     * 
     * @return a new builder instance
     */
    public static Builder builder() {
        return new Builder();
    }
    
    /**
     * Builder for CreateEmployee command.
     */
    public static final class Builder {
        private String firstName;
        private String lastName;
        private String email;
        private String positionTitle;
        private Level level;
        private DepartmentId departmentId;
        private Money salary;
        private Instant createdAt;
        private String initiatedBy;
        private String correlationId;
        
        public Builder firstName(String firstName) {
            this.firstName = firstName;
            return this;
        }
        
        public Builder lastName(String lastName) {
            this.lastName = lastName;
            return this;
        }
        
        public Builder email(String email) {
            this.email = email;
            return this;
        }
        
        public Builder positionTitle(String positionTitle) {
            this.positionTitle = positionTitle;
            return this;
        }
        
        public Builder level(Level level) {
            this.level = level;
            return this;
        }
        
        public Builder departmentId(DepartmentId departmentId) {
            this.departmentId = departmentId;
            return this;
        }
        
        public Builder salary(Money salary) {
            this.salary = salary;
            return this;
        }
        
        /**
         * Convenience method to set salary with BigDecimal and currency code.
         * 
         * @param amount the salary amount
         * @param currencyCode the ISO 4217 currency code
         * @return this builder
         */
        public Builder salary(BigDecimal amount, String currencyCode) {
            this.salary = Money.of(amount, currencyCode);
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
         * Builds the CreateEmployee command.
         * 
         * @return a new CreateEmployee instance
         * @throws NullPointerException if required fields are null
         * @throws IllegalArgumentException if field validation fails
         */
        public CreateEmployee build() {
            return new CreateEmployee(this);
        }
    }
    
    @Override
    public String toString() {
        return String.format(
            "CreateEmployee{email='%s', level=%s, departmentId=%s, salary=%s}",
            email, level, departmentId.asString(), salary);
    }
}
