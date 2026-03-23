package com.hr.analytics.career.domain.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Value Object representing the state of an employee at a specific point in time.
 * 
 * <p>This immutable object captures the complete state of an employee that can be
 * reconstructed by replaying domain events up to a specific version or timestamp.</p>
 * 
 * <h2>State Components:</h2>
 * <ul>
 *   <li>Personal information (name, email)</li>
 *   <li>Position details (title, level, department)</li>
 *   <li>Compensation (salary, currency)</li>
 *   <li>Employment status (active, terminated)</li>
 *   <li>Temporal metadata (hire date, version, as-of timestamp)</li>
 * </ul>
 * 
 * <h2>Usage:</h2>
 * <pre>{@code
 * EmployeeState state = EmployeeState.builder()
 *     .employeeId("emp-123")
 *     .firstName("John")
 *     .lastName("Doe")
 *     .email("john.doe@company.com")
 *     .positionTitle("Software Engineer")
 *     .level("SENIOR")
 *     .departmentId("dept-456")
 *     .salaryAmount(new BigDecimal("120000"))
 *     .salaryCurrency("USD")
 *     .terminated(false)
 *     .version(15)
 *     .asOf(Instant.now())
 *     .build();
 * }</pre>
 */
public final class EmployeeState {

    private final String employeeId;
    private final String firstName;
    private final String lastName;
    private final String email;
    private final String positionTitle;
    private final String level;
    private final String departmentId;
    private final BigDecimal salaryAmount;
    private final String salaryCurrency;
    private final boolean terminated;
    private final Instant terminationDate;
    private final Instant hireDate;
    private final Instant lastSalaryChangeDate;
    private final long version;
    private final Instant asOf;

    private EmployeeState(Builder builder) {
        this.employeeId = Objects.requireNonNull(builder.employeeId, "Employee ID cannot be null");
        this.firstName = builder.firstName;
        this.lastName = builder.lastName;
        this.email = builder.email;
        this.positionTitle = builder.positionTitle;
        this.level = builder.level;
        this.departmentId = builder.departmentId;
        this.salaryAmount = builder.salaryAmount;
        this.salaryCurrency = builder.salaryCurrency;
        this.terminated = builder.terminated;
        this.terminationDate = builder.terminationDate;
        this.hireDate = builder.hireDate;
        this.lastSalaryChangeDate = builder.lastSalaryChangeDate;
        this.version = builder.version;
        this.asOf = Objects.requireNonNull(builder.asOf, "As-of timestamp cannot be null");
    }

    /**
     * Creates a new builder for constructing EmployeeState instances.
     * 
     * @return a new Builder instance
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Creates an empty/initial state for a new employee.
     * 
     * @param employeeId the employee ID
     * @param asOf the as-of timestamp
     * @return an empty EmployeeState
     */
    public static EmployeeState empty(String employeeId, Instant asOf) {
        return builder()
            .employeeId(employeeId)
            .asOf(asOf)
            .version(0)
            .terminated(false)
            .build();
    }

    /**
     * Returns the full name of the employee.
     * 
     * @return first name + last name, or empty string if not set
     */
    public String getFullName() {
        if (firstName == null && lastName == null) {
            return "";
        }
        return String.join(" ", 
            Optional.ofNullable(firstName).orElse(""),
            Optional.ofNullable(lastName).orElse("")
        ).trim();
    }

    /**
     * Checks if this state represents an active employee.
     * 
     * @return true if the employee is active (not terminated)
     */
    public boolean isActive() {
        return !terminated;
    }

    /**
     * Checks if this state has been initialized (has at least one event applied).
     * 
     * @return true if version > 0
     */
    public boolean isInitialized() {
        return version > 0;
    }

    /**
     * Checks if this state has salary information.
     * 
     * @return true if salary amount is set
     */
    public boolean hasSalary() {
        return salaryAmount != null;
    }

    /**
     * Returns the formatted salary string.
     * 
     * @return salary with currency, or empty string if not set
     */
    public String getFormattedSalary() {
        if (salaryAmount == null) {
            return "";
        }
        String currency = Optional.ofNullable(salaryCurrency).orElse("USD");
        return currency + " " + salaryAmount.toPlainString();
    }

    // Getters

    public String getEmployeeId() {
        return employeeId;
    }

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

    public String getLevel() {
        return level;
    }

    public String getDepartmentId() {
        return departmentId;
    }

    public BigDecimal getSalaryAmount() {
        return salaryAmount;
    }

    public String getSalaryCurrency() {
        return salaryCurrency;
    }

    public boolean isTerminated() {
        return terminated;
    }

    public Instant getTerminationDate() {
        return terminationDate;
    }

    public Instant getHireDate() {
        return hireDate;
    }

    public Instant getLastSalaryChangeDate() {
        return lastSalaryChangeDate;
    }

    public long getVersion() {
        return version;
    }

    public Instant getAsOf() {
        return asOf;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        EmployeeState that = (EmployeeState) o;
        return version == that.version &&
               terminated == that.terminated &&
               Objects.equals(employeeId, that.employeeId) &&
               Objects.equals(asOf, that.asOf);
    }

    @Override
    public int hashCode() {
        return Objects.hash(employeeId, version, asOf, terminated);
    }

    @Override
    public String toString() {
        return String.format(
            "EmployeeState{employeeId='%s', fullName='%s', level=%s, version=%d, asOf=%s}",
            employeeId, getFullName(), level, version, asOf
        );
    }

    /**
     * Builder for constructing EmployeeState instances.
     */
    public static final class Builder {
        private String employeeId;
        private String firstName;
        private String lastName;
        private String email;
        private String positionTitle;
        private String level;
        private String departmentId;
        private BigDecimal salaryAmount;
        private String salaryCurrency;
        private boolean terminated;
        private Instant terminationDate;
        private Instant hireDate;
        private Instant lastSalaryChangeDate;
        private long version;
        private Instant asOf;

        private Builder() {
        }

        public Builder employeeId(String employeeId) {
            this.employeeId = employeeId;
            return this;
        }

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

        public Builder level(String level) {
            this.level = level;
            return this;
        }

        public Builder departmentId(String departmentId) {
            this.departmentId = departmentId;
            return this;
        }

        public Builder salaryAmount(BigDecimal salaryAmount) {
            this.salaryAmount = salaryAmount;
            return this;
        }

        public Builder salaryCurrency(String salaryCurrency) {
            this.salaryCurrency = salaryCurrency;
            return this;
        }

        public Builder terminated(boolean terminated) {
            this.terminated = terminated;
            return this;
        }

        public Builder terminationDate(Instant terminationDate) {
            this.terminationDate = terminationDate;
            return this;
        }

        public Builder hireDate(Instant hireDate) {
            this.hireDate = hireDate;
            return this;
        }

        public Builder lastSalaryChangeDate(Instant lastSalaryChangeDate) {
            this.lastSalaryChangeDate = lastSalaryChangeDate;
            return this;
        }

        public Builder version(long version) {
            this.version = version;
            return this;
        }

        public Builder asOf(Instant asOf) {
            this.asOf = asOf;
            return this;
        }

        public EmployeeState build() {
            return new EmployeeState(this);
        }
    }
}
