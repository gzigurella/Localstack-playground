package com.hr.analytics.employee.testdata;

import com.hr.analytics.employee.domain.model.DepartmentId;
import com.hr.analytics.employee.domain.model.Employee;
import com.hr.analytics.employee.domain.model.Level;
import com.hr.analytics.employee.domain.model.Money;
import com.hr.analytics.employee.domain.model.Position;

import java.math.BigDecimal;

/**
 * Test data builder for creating Employee instances with a fluent API.
 * 
 * <p>This builder follows the Builder pattern and provides a convenient way
 * to create Employee test data with sensible defaults. It can be extended
 * with additional customization methods as needed.</p>
 * 
 * <h2>Default values:</h2>
 * <ul>
 *   <li>First name: "John"</li>
 *   <li>Last name: "Doe"</li>
 *   <li>Email: "john.doe@test.com"</li>
 *   <li>Salary: $75,000 USD</li>
 *   <li>Position: Software Engineer, Junior level, Department DEPT-001</li>
 * </ul>
 * 
 * <h2>Usage examples:</h2>
 * <pre>{@code
 * // Create employee with defaults
 * Employee employee = EmployeeBuilder.anEmployee().build();
 * 
 * // Create employee with custom salary
 * Employee employee = EmployeeBuilder.anEmployee()
 *     .withSalary(100000)
 *     .build();
 * 
 * // Create senior employee
 * Employee employee = EmployeeBuilder.anEmployee()
 *     .asSenior()
 *     .rich()
 *     .build();
 * 
 * // Create employee with specific position
 * Employee employee = EmployeeBuilder.anEmployee()
 *     .withPosition("Tech Lead", Level.PRINCIPAL, "DEPT-002")
 *     .withSalary(Money.ofUSD(new BigDecimal("150000")))
 *     .build();
 * }</pre>
 * 
 * @see Employee
 * @see TestDataGenerator
 */
public class EmployeeBuilder {
    
    // Default values
    private String firstName = "John";
    private String lastName = "Doe";
    private String email = "john.doe@test.com";
    private Money salary = Money.ofUSD(new BigDecimal("75000"));
    private Position position = Position.of(
        "Software Engineer", 
        Level.JUNIOR, 
        DepartmentId.of("00000000-0000-0000-0000-000000000001")
    );
    
    /**
     * Private constructor - use {@link #anEmployee()} factory method.
     */
    private EmployeeBuilder() {
    }
    
    /**
     * Creates a new EmployeeBuilder instance with default values.
     * 
     * @return a new EmployeeBuilder
     */
    public static EmployeeBuilder anEmployee() {
        return new EmployeeBuilder();
    }
    
    /**
     * Sets the first name of the employee.
     * 
     * @param firstName the first name
     * @return this builder for method chaining
     */
    public EmployeeBuilder withFirstName(String firstName) {
        this.firstName = firstName;
        return this;
    }
    
    /**
     * Sets the last name of the employee.
     * 
     * @param lastName the last name
     * @return this builder for method chaining
     */
    public EmployeeBuilder withLastName(String lastName) {
        this.lastName = lastName;
        return this;
    }
    
    /**
     * Sets the full name by splitting on the first space.
     * 
     * @param fullName the full name (e.g., "Jane Smith")
     * @return this builder for method chaining
     */
    public EmployeeBuilder withFullName(String fullName) {
        int spaceIndex = fullName.indexOf(' ');
        if (spaceIndex > 0) {
            this.firstName = fullName.substring(0, spaceIndex);
            this.lastName = fullName.substring(spaceIndex + 1);
        } else {
            this.firstName = fullName;
            this.lastName = "";
        }
        return this;
    }
    
    /**
     * Sets the email address of the employee.
     * 
     * @param email the email address
     * @return this builder for method chaining
     */
    public EmployeeBuilder withEmail(String email) {
        this.email = email;
        return this;
    }
    
    /**
     * Sets the salary as a Money value object.
     * 
     * @param salary the salary as Money
     * @return this builder for method chaining
     */
    public EmployeeBuilder withSalary(Money salary) {
        this.salary = salary;
        return this;
    }
    
    /**
     * Sets the salary in USD as a double.
     * 
     * @param amount the salary amount in USD
     * @return this builder for method chaining
     */
    public EmployeeBuilder withSalary(double amount) {
        this.salary = Money.ofUSD(BigDecimal.valueOf(amount));
        return this;
    }
    
    /**
     * Sets the salary in USD as a BigDecimal.
     * 
     * @param amount the salary amount in USD
     * @return this builder for method chaining
     */
    public EmployeeBuilder withSalary(BigDecimal amount) {
        this.salary = Money.ofUSD(amount);
        return this;
    }
    
    /**
     * Sets the position of the employee.
     * 
     * @param position the position value object
     * @return this builder for method chaining
     */
    public EmployeeBuilder withPosition(Position position) {
        this.position = position;
        return this;
    }
    
    /**
     * Sets the position with individual components.
     * 
     * @param title the job title
     * @param level the seniority level
     * @param departmentId the department ID string (UUID format)
     * @return this builder for method chaining
     */
    public EmployeeBuilder withPosition(String title, Level level, String departmentId) {
        this.position = Position.of(title, level, DepartmentId.of(departmentId));
        return this;
    }
    
    /**
     * Sets the position with individual components.
     * 
     * @param title the job title
     * @param level the seniority level
     * @param departmentId the department ID
     * @return this builder for method chaining
     */
    public EmployeeBuilder withPosition(String title, Level level, DepartmentId departmentId) {
        this.position = Position.of(title, level, departmentId);
        return this;
    }
    
    /**
     * Sets only the job title, keeping existing level and department.
     * 
     * @param title the job title
     * @return this builder for method chaining
     */
    public EmployeeBuilder withTitle(String title) {
        this.position = position.withTitle(title);
        return this;
    }
    
    /**
     * Sets only the level, keeping existing title and department.
     * 
     * @param level the seniority level
     * @return this builder for method chaining
     */
    public EmployeeBuilder withLevel(Level level) {
        this.position = position.withLevel(level);
        return this;
    }
    
    /**
     * Sets only the department, keeping existing title and level.
     * 
     * @param departmentId the department ID
     * @return this builder for method chaining
     */
    public EmployeeBuilder withDepartment(DepartmentId departmentId) {
        this.position = position.withDepartment(departmentId);
        return this;
    }
    
    /**
     * Sets only the department, keeping existing title and level.
     * 
     * @param departmentId the department ID string (UUID format)
     * @return this builder for method chaining
     */
    public EmployeeBuilder withDepartment(String departmentId) {
        this.position = position.withDepartment(DepartmentId.of(departmentId));
        return this;
    }
    
    // ==================== Convenience Methods ====================
    
    /**
     * Makes the employee a Senior level with "Senior Engineer" title.
     * 
     * @return this builder for method chaining
     */
    public EmployeeBuilder asSenior() {
        this.position = Position.of("Senior Engineer", Level.SENIOR, position.getDepartmentId());
        return this;
    }
    
    /**
     * Makes the employee a Mid-level with "Software Engineer II" title.
     * 
     * @return this builder for method chaining
     */
    public EmployeeBuilder asMidLevel() {
        this.position = Position.of("Software Engineer II", Level.MID, position.getDepartmentId());
        return this;
    }
    
    /**
     * Makes the employee a Principal level with "Principal Engineer" title.
     * 
     * @return this builder for method chaining
     */
    public EmployeeBuilder asPrincipal() {
        this.position = Position.of("Principal Engineer", Level.PRINCIPAL, position.getDepartmentId());
        return this;
    }
    
    /**
     * Makes the employee a Manager with "Engineering Manager" title.
     * 
     * @return this builder for method chaining
     */
    public EmployeeBuilder asManager() {
        this.position = Position.of("Engineering Manager", Level.MANAGER, position.getDepartmentId());
        return this;
    }
    
    /**
     * Sets a high salary ($150,000 USD).
     * 
     * @return this builder for method chaining
     */
    public EmployeeBuilder rich() {
        this.salary = Money.ofUSD(new BigDecimal("150000"));
        return this;
    }
    
    /**
     * Sets a very high salary ($250,000 USD) for executives.
     * 
     * @return this builder for method chaining
     */
    public EmployeeBuilder executiveSalary() {
        this.salary = Money.ofUSD(new BigDecimal("250000"));
        return this;
    }
    
    /**
     * Sets an entry-level salary ($50,000 USD).
     * 
     * @return this builder for method chaining
     */
    public EmployeeBuilder entryLevelSalary() {
        this.salary = Money.ofUSD(new BigDecimal("50000"));
        return this;
    }
    
    /**
     * Builds and returns the Employee instance.
     * 
     * @return a new Employee with the configured values
     */
    public Employee build() {
        return Employee.create(firstName, lastName, email, position, salary);
    }
}
