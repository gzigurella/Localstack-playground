package com.hr.analytics.employee.domain.model;

import com.hr.analytics.employee.domain.event.DomainEvent;
import com.hr.analytics.employee.domain.event.EmployeeCreated;
import com.hr.analytics.employee.domain.event.EmployeePromoted;
import com.hr.analytics.employee.domain.event.EmployeeTerminated;
import com.hr.analytics.employee.domain.event.PositionChanged;
import com.hr.analytics.employee.domain.event.SalaryChanged;
import com.hr.analytics.employee.domain.exception.InvalidSalaryException;
import com.hr.analytics.employee.domain.exception.PromotionNotAllowedException;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Employee Aggregate Root.
 * 
 * <p>This is the central entity in the employee domain model. As an Aggregate Root,
 * it is the only entry point to the Employee aggregate and ensures that all
 * business rules and invariants are maintained.</p>
 * 
 * <h2>Invariants enforced by this aggregate:</h2>
 * <ul>
 *   <li>Salary cannot decrease - only increases are allowed</li>
 *   <li>Minimum 6 months between salary changes</li>
 *   <li>Promotions must be sequential (no level skipping)</li>
 *   <li>Cannot modify a terminated employee</li>
 *   <li>Email must be unique (enforced at repository level)</li>
 * </ul>
 * 
 * <h2>Domain Events:</h2>
 * <p>This aggregate emits domain events for all state changes:</p>
 * <ul>
 *   <li>{@link EmployeeCreated} - when a new employee is created</li>
 *   <li>{@link SalaryChanged} - when salary is changed</li>
 *   <li>{@link EmployeePromoted} - when employee is promoted</li>
 *   <li>{@link PositionChanged} - when position changes (not promotion)</li>
 *   <li>{@link EmployeeTerminated} - when employee is terminated</li>
 * </ul>
 * 
 * <h2>Usage:</h2>
 * <pre>{@code
 * // Create new employee
 * Employee employee = Employee.create(
 *     "John", "Doe", "john.doe@company.com",
 *     Position.of("Software Engineer", Level.JUNIOR, departmentId),
 *     Money.ofUSD(new BigDecimal("75000"))
 * );
 * 
 * // Change salary
 * employee.changeSalary(Money.ofUSD(new BigDecimal("80000")));
 * 
 * // Promote
 * employee.promote(Level.MID, "Software Engineer II");
 * 
 * // Get pending events for publishing
 * List<DomainEvent> events = employee.pullPendingEvents();
 * }</pre>
 */
public final class Employee {
    
    /** Minimum months required between salary changes */
    private static final int MINIMUM_MONTHS_BETWEEN_SALARY_CHANGES = 6;
    
    // Identity
    private final EmployeeId id;
    
    // Personal Information
    private String firstName;
    private String lastName;
    private String email;
    
    // Employment Details
    private Position position;
    private Money salary;
    private Instant hireDate;
    private Instant lastSalaryChangeDate;
    private boolean terminated;
    private Instant terminationDate;
    
    // Version for optimistic locking
    private long version;
    
    // Pending domain events
    private final List<DomainEvent> pendingEvents;
    
    /**
     * Private constructor - use factory method {@link #create}.
     */
    private Employee(
            EmployeeId id,
            String firstName,
            String lastName,
            String email,
            Position position,
            Money salary,
            Instant hireDate) {
        this.id = Objects.requireNonNull(id, "Employee ID cannot be null");
        this.firstName = validateNotBlank(firstName, "First name");
        this.lastName = validateNotBlank(lastName, "Last name");
        this.email = validateEmail(email);
        this.position = Objects.requireNonNull(position, "Position cannot be null");
        this.salary = Objects.requireNonNull(salary, "Salary cannot be null");
        this.hireDate = Objects.requireNonNull(hireDate, "Hire date cannot be null");
        this.lastSalaryChangeDate = hireDate; // Initial salary is set at hire
        this.terminated = false;
        this.terminationDate = null;
        this.version = 0L;
        this.pendingEvents = new ArrayList<>();
    }
    
    // ==================== Factory Methods ====================
    
    /**
     * Creates a new Employee aggregate.
     * 
     * <p>This factory method creates a new employee with the given details
     * and emits an {@link EmployeeCreated} domain event.</p>
     * 
     * @param firstName the employee's first name
     * @param lastName the employee's last name
     * @param email the employee's email address
     * @param position the employee's position
     * @param salary the initial salary
     * @return a new Employee instance
     * @throws NullPointerException if any required parameter is null
     * @throws IllegalArgumentException if any string parameter is blank
     */
    public static Employee create(
            String firstName,
            String lastName,
            String email,
            Position position,
            Money salary) {
        
        EmployeeId id = EmployeeId.generate();
        Instant now = Instant.now();
        
        Employee employee = new Employee(id, firstName, lastName, email, position, salary, now);
        employee.version = 1L;
        
        // Emit domain event
        EmployeeCreated event = EmployeeCreated.of(
            id.asString(),
            employee.firstName,
            employee.lastName,
            employee.email,
            position.getTitle(),
            position.getLevel().name(),
            position.getDepartmentId().asString(),
            salary.getAmount().toString(),
            salary.getCurrencyCode()
        );
        employee.registerEvent(event);
        
        return employee;
    }
    
    /**
     * Reconstitutes an Employee from persisted state.
     * 
     * <p>This method is used by repositories to reconstruct an Employee
     * aggregate from storage. It does not emit events.</p>
     * 
     * @param id the employee ID
     * @param firstName the first name
     * @param lastName the last name
     * @param email the email
     * @param position the position
     * @param salary the current salary
     * @param hireDate the hire date
     * @param lastSalaryChangeDate the date of last salary change
     * @param terminated whether the employee is terminated
     * @param terminationDate the termination date (if terminated)
     * @param version the aggregate version
     * @return the reconstituted Employee
     */
    public static Employee reconstitute(
            EmployeeId id,
            String firstName,
            String lastName,
            String email,
            Position position,
            Money salary,
            Instant hireDate,
            Instant lastSalaryChangeDate,
            boolean terminated,
            Instant terminationDate,
            long version) {
        
        Employee employee = new Employee(id, firstName, lastName, email, position, salary, hireDate);
        employee.lastSalaryChangeDate = lastSalaryChangeDate != null ? lastSalaryChangeDate : hireDate;
        employee.terminated = terminated;
        employee.terminationDate = terminationDate;
        employee.version = version;
        
        return employee;
    }
    
    // ==================== Business Methods ====================
    
    /**
     * Changes the employee's salary.
     * 
     * <p>Business rules:</p>
     * <ul>
     *   <li>Salary cannot decrease</li>
     *   <li>Must wait at least 6 months since last salary change</li>
     *   <li>Employee must not be terminated</li>
     * </ul>
     * 
     * @param newSalary the new salary amount
     * @throws InvalidSalaryException if business rules are violated
     * @throws NullPointerException if newSalary is null
     */
    public void changeSalary(Money newSalary) {
        Objects.requireNonNull(newSalary, "New salary cannot be null");
        
        // Check if terminated
        if (terminated) {
            throw InvalidSalaryException.forTerminatedEmployee(this.id);
        }
        
        // Check for salary decrease
        if (newSalary.isLessThan(this.salary)) {
            throw new InvalidSalaryException(this.id, this.salary, newSalary);
        }
        
        // No change needed
        if (newSalary.equals(this.salary)) {
            return;
        }
        
        // Check minimum period between changes
        long monthsSinceLastChange = ChronoUnit.MONTHS.between(
            this.lastSalaryChangeDate.atZone(java.time.ZoneOffset.UTC),
            Instant.now().atZone(java.time.ZoneOffset.UTC)
        );
        
        if (monthsSinceLastChange < MINIMUM_MONTHS_BETWEEN_SALARY_CHANGES) {
            throw new InvalidSalaryException(this.id, monthsSinceLastChange, MINIMUM_MONTHS_BETWEEN_SALARY_CHANGES);
        }
        
        // Store previous values for event
        Money previousSalary = this.salary;
        Instant previousChangeDate = this.lastSalaryChangeDate;
        
        // Apply change
        this.salary = newSalary;
        this.lastSalaryChangeDate = Instant.now();
        this.version++;
        
        // Emit event
        SalaryChanged event = SalaryChanged.of(
            this.id.asString(),
            this.version,
            previousSalary.getAmount().toString(),
            newSalary.getAmount().toString(),
            newSalary.getCurrencyCode(),
            previousChangeDate
        );
        registerEvent(event);
    }
    
    /**
     * Promotes the employee to a higher level.
     * 
     * <p>Business rules:</p>
     * <ul>
     *   <li>Cannot skip levels (must be sequential)</li>
     *   <li>Employee must not be terminated</li>
     *   <li>Target level must be higher than current</li>
     * </ul>
     * 
     * @param newLevel the target level
     * @param newTitle the new job title (optional, keeps current if null)
     * @throws PromotionNotAllowedException if business rules are violated
     * @throws NullPointerException if newLevel is null
     */
    public void promote(Level newLevel, String newTitle) {
        Objects.requireNonNull(newLevel, "New level cannot be null");
        
        // Check if terminated
        if (terminated) {
            throw PromotionNotAllowedException.forTerminatedEmployee(this.id);
        }
        
        Level currentLevel = this.position.getLevel();
        
        // Check if already at target level
        if (currentLevel == newLevel) {
            return;
        }
        
        // Check if promotion is valid (no skipping)
        if (!currentLevel.canPromoteTo(newLevel)) {
            if (newLevel.getOrder() <= currentLevel.getOrder()) {
                throw PromotionNotAllowedException.invalidTransition(this.id, currentLevel, newLevel);
            }
            throw new PromotionNotAllowedException(this.id, currentLevel, newLevel);
        }
        
        // Store previous values for event
        String previousTitle = this.position.getTitle();
        
        // Apply promotion
        String title = newTitle != null ? newTitle : this.position.getTitle();
        this.position = this.position.withLevel(newLevel).withTitle(title);
        this.version++;
        
        // Emit event
        EmployeePromoted event = EmployeePromoted.of(
            this.id.asString(),
            this.version,
            currentLevel.name(),
            newLevel.name(),
            previousTitle,
            title
        );
        registerEvent(event);
    }
    
    /**
     * Promotes the employee to the next level in the technical track.
     * 
     * <p>Convenience method that automatically determines the next level.</p>
     * 
     * @param newTitle the new job title (optional)
     * @throws PromotionNotAllowedException if at maximum level or other rules violated
     */
    public void promote(String newTitle) {
        Level nextLevel = this.position.getLevel().nextTechnicalLevel();
        if (nextLevel == null) {
            throw PromotionNotAllowedException.alreadyAtMaximumLevel(this.id, this.position.getLevel());
        }
        promote(nextLevel, newTitle);
    }
    
    /**
     * Changes the employee's position (lateral move or title change).
     * 
     * <p>This method is for position changes that don't involve a level change.
     * For promotions, use {@link #promote(Level, String)}.</p>
     * 
     * @param newPosition the new position
     * @param reason the reason for the change
     * @throws IllegalStateException if employee is terminated
     * @throws NullPointerException if newPosition is null
     */
    public void changePosition(Position newPosition, String reason) {
        Objects.requireNonNull(newPosition, "New position cannot be null");
        
        if (terminated) {
            throw new IllegalStateException(
                "Cannot change position for terminated employee: " + id.asString());
        }
        
        // No change needed
        if (this.position.equals(newPosition)) {
            return;
        }
        
        // Store previous values for event
        String previousTitle = this.position.getTitle();
        String previousDepartmentId = this.position.getDepartmentId().asString();
        
        // Apply change
        this.position = newPosition;
        this.version++;
        
        // Emit event
        PositionChanged event = PositionChanged.of(
            this.id.asString(),
            this.version,
            previousTitle,
            newPosition.getTitle(),
            previousDepartmentId,
            newPosition.getDepartmentId().asString(),
            reason
        );
        registerEvent(event);
    }
    
    /**
     * Transfers the employee to a different department.
     * 
     * <p>Convenience method for department transfers that preserves
     * title and level.</p>
     * 
     * @param newDepartmentId the new department
     * @param reason the reason for the transfer
     */
    public void transferToDepartment(DepartmentId newDepartmentId, String reason) {
        changePosition(this.position.withDepartment(newDepartmentId), reason);
    }
    
    /**
     * Terminates the employee.
     * 
     * <p>This is a terminal operation - once terminated, no further
     * modifications are allowed.</p>
     * 
     * @param terminationDate the effective termination date
     * @param reason the reason for termination
     * @param eligibleForRehire whether the employee is eligible for rehire
     * @throws IllegalStateException if already terminated
     * @throws NullPointerException if terminationDate is null
     */
    public void terminate(Instant terminationDate, String reason, boolean eligibleForRehire) {
        Objects.requireNonNull(terminationDate, "Termination date cannot be null");
        
        if (terminated) {
            throw new IllegalStateException(
                "Employee is already terminated: " + id.asString());
        }
        
        this.terminated = true;
        this.terminationDate = terminationDate;
        this.version++;
        
        // Emit event
        EmployeeTerminated event = EmployeeTerminated.of(
            this.id.asString(),
            this.version,
            terminationDate,
            reason,
            eligibleForRehire
        );
        registerEvent(event);
    }
    
    /**
     * Terminates the employee immediately.
     * 
     * @param reason the reason for termination
     * @param eligibleForRehire whether eligible for rehire
     */
    public void terminateNow(String reason, boolean eligibleForRehire) {
        terminate(Instant.now(), reason, eligibleForRehire);
    }
    
    // ==================== Event Management ====================
    
    /**
     * Registers a domain event to be published.
     */
    private void registerEvent(DomainEvent event) {
        this.pendingEvents.add(event);
    }
    
    /**
     * Returns all pending domain events and clears the list.
     * 
     * <p>This method should be called after the aggregate has been
     * successfully persisted. The events can then be published to
     * notify other parts of the system.</p>
     * 
     * @return a list of pending domain events
     */
    public List<DomainEvent> pullPendingEvents() {
        List<DomainEvent> events = new ArrayList<>(this.pendingEvents);
        this.pendingEvents.clear();
        return Collections.unmodifiableList(events);
    }
    
    /**
     * Returns all pending domain events without clearing.
     * 
     * @return an unmodifiable view of pending events
     */
    public List<DomainEvent> getPendingEvents() {
        return Collections.unmodifiableList(this.pendingEvents);
    }
    
    /**
     * Checks if there are pending domain events.
     * 
     * @return true if there are pending events
     */
    public boolean hasPendingEvents() {
        return !this.pendingEvents.isEmpty();
    }
    
    // ==================== Getters ====================
    
    public EmployeeId getId() {
        return id;
    }
    
    public String getFirstName() {
        return firstName;
    }
    
    public String getLastName() {
        return lastName;
    }
    
    public String getFullName() {
        return firstName + " " + lastName;
    }
    
    public String getEmail() {
        return email;
    }
    
    public Position getPosition() {
        return position;
    }
    
    public Money getSalary() {
        return salary;
    }
    
    public Instant getHireDate() {
        return hireDate;
    }
    
    public Instant getLastSalaryChangeDate() {
        return lastSalaryChangeDate;
    }
    
    public boolean isTerminated() {
        return terminated;
    }
    
    public Instant getTerminationDate() {
        return terminationDate;
    }
    
    public long getVersion() {
        return version;
    }
    
    /**
     * Returns the employee's current level.
     * 
     * @return the current level
     */
    public Level getLevel() {
        return position.getLevel();
    }
    
    /**
     * Returns the employee's current department ID.
     * 
     * @return the department ID
     */
    public DepartmentId getDepartmentId() {
        return position.getDepartmentId();
    }
    
    /**
     * Returns the employee's current job title.
     * 
     * @return the job title
     */
    public String getTitle() {
        return position.getTitle();
    }
    
    /**
     * Checks if the employee is currently active (not terminated).
     * 
     * @return true if active
     */
    public boolean isActive() {
        return !terminated;
    }
    
    /**
     * Calculates the tenure of the employee in years.
     * 
     * @return tenure in years
     */
    public long getTenureInYears() {
        return ChronoUnit.YEARS.between(
            hireDate.atZone(java.time.ZoneOffset.UTC),
            Instant.now().atZone(java.time.ZoneOffset.UTC)
        );
    }
    
    /**
     * Calculates the months since the last salary change.
     * 
     * @return months since last salary change
     */
    public long getMonthsSinceLastSalaryChange() {
        return ChronoUnit.MONTHS.between(
            lastSalaryChangeDate.atZone(java.time.ZoneOffset.UTC),
            Instant.now().atZone(java.time.ZoneOffset.UTC)
        );
    }
    
    // ==================== Validation Helpers ====================
    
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
    
    // ==================== Object Methods ====================
    
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Employee employee = (Employee) o;
        return Objects.equals(id, employee.id);
    }
    
    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
    
    @Override
    public String toString() {
        return String.format(
            "Employee{id=%s, name='%s', email='%s', level=%s, terminated=%s, version=%d}",
            id.asString(), getFullName(), email, position.getLevel(), terminated, version);
    }
}
