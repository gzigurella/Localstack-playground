package com.hr.analytics.employee.testdata;

import com.hr.analytics.employee.domain.model.DepartmentId;
import com.hr.analytics.employee.domain.model.Employee;
import com.hr.analytics.employee.domain.model.Level;
import com.hr.analytics.employee.domain.model.Money;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Utility class for generating bulk test data for employees.
 * 
 * <p>This class provides static factory methods for generating collections
 * of test data, useful for integration tests, performance tests, or
 * scenarios requiring multiple employees.</p>
 * 
 * <h2>Features:</h2>
 * <ul>
 *   <li>Bulk employee generation with customizable counts</li>
 *   <li>Salary range generation with even distribution</li>
 *   <li>Employees distributed across different levels</li>
 *   <li>Various department distribution strategies</li>
 * </ul>
 * 
 * <h2>Usage examples:</h2>
 * <pre>{@code
 * // Generate 10 employees with default settings
 * List<Employee> employees = TestDataGenerator.generateEmployees(10);
 * 
 * // Generate salaries in a range
 * List<Money> salaries = TestDataGenerator.generateSalaries(5, 50000, 100000);
 * 
 * // Generate employees at different levels
 * List<Employee> mixedTeam = TestDataGenerator.generateMixedLevelTeam(20);
 * 
 * // Generate employees across departments
 * List<Employee> distributed = TestDataGenerator.generateEmployeesAcrossDepartments(50, 5);
 * }</pre>
 * 
 * @see EmployeeBuilder
 * @see Employee
 */
public final class TestDataGenerator {
    
    // Default department IDs for testing
    private static final String DEFAULT_DEPARTMENT_ID = "00000000-0000-0000-0000-000000000001";
    
    // Private constructor - utility class
    private TestDataGenerator() {
    }
    
    /**
     * Generates a list of employees with sequential naming and salaries.
     * 
     * <p>Each employee is named "Employee{i} Test{i}" with email "employee{i}@test.com"
     * and a salary starting at $50,000 plus $1,000 for each employee index.</p>
     * 
     * @param count the number of employees to generate
     * @return a list of generated employees
     * @throws IllegalArgumentException if count is negative
     */
    public static List<Employee> generateEmployees(int count) {
        return generateEmployees(count, DEFAULT_DEPARTMENT_ID);
    }
    
    /**
     * Generates a list of employees with sequential naming and salaries
     * in a specific department.
     * 
     * @param count the number of employees to generate
     * @param departmentId the department ID for all employees
     * @return a list of generated employees
     * @throws IllegalArgumentException if count is negative
     */
    public static List<Employee> generateEmployees(int count, String departmentId) {
        if (count < 0) {
            throw new IllegalArgumentException("Count cannot be negative: " + count);
        }
        
        List<Employee> employees = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            employees.add(
                EmployeeBuilder.anEmployee()
                    .withFirstName("Employee" + i)
                    .withLastName("Test" + i)
                    .withEmail("employee" + i + "@test.com")
                    .withSalary(50000 + (i * 1000))
                    .withDepartment(departmentId)
                    .build()
            );
        }
        return employees;
    }
    
    /**
     * Generates a list of salaries evenly distributed across a range.
     * 
     * @param count the number of salaries to generate
     * @param min the minimum salary amount
     * @param max the maximum salary amount
     * @return a list of Money instances in USD
     * @throws IllegalArgumentException if count is negative or min > max
     */
    public static List<Money> generateSalaries(int count, double min, double max) {
        if (count < 0) {
            throw new IllegalArgumentException("Count cannot be negative: " + count);
        }
        if (min > max) {
            throw new IllegalArgumentException("Min cannot be greater than max: " + min + " > " + max);
        }
        
        List<Money> salaries = new ArrayList<>(count);
        if (count == 0) {
            return salaries;
        }
        
        if (count == 1) {
            salaries.add(Money.ofUSD(BigDecimal.valueOf(min)));
            return salaries;
        }
        
        double step = (max - min) / (count - 1);
        for (int i = 0; i < count; i++) {
            salaries.add(Money.ofUSD(BigDecimal.valueOf(min + (step * i))));
        }
        return salaries;
    }
    
    /**
     * Generates a list of salaries evenly distributed across a range
     * with specified currency.
     * 
     * @param count the number of salaries to generate
     * @param min the minimum salary amount
     * @param max the maximum salary amount
     * @param currencyCode the ISO 4217 currency code (e.g., "USD", "EUR")
     * @return a list of Money instances
     * @throws IllegalArgumentException if count is negative or min > max
     */
    public static List<Money> generateSalaries(int count, double min, double max, String currencyCode) {
        if (count < 0) {
            throw new IllegalArgumentException("Count cannot be negative: " + count);
        }
        if (min > max) {
            throw new IllegalArgumentException("Min cannot be greater than max: " + min + " > " + max);
        }
        
        List<Money> salaries = new ArrayList<>(count);
        if (count == 0) {
            return salaries;
        }
        
        if (count == 1) {
            salaries.add(Money.of(BigDecimal.valueOf(min), currencyCode));
            return salaries;
        }
        
        double step = (max - min) / (count - 1);
        for (int i = 0; i < count; i++) {
            salaries.add(Money.of(BigDecimal.valueOf(min + (step * i)), currencyCode));
        }
        return salaries;
    }
    
    /**
     * Generates a team of employees distributed across different levels.
     * 
     * <p>Distribution: ~40% Junior, ~30% Mid, ~20% Senior, ~10% Principal</p>
     * 
     * @param count the total number of employees to generate
     * @return a list of employees with varied levels
     */
    public static List<Employee> generateMixedLevelTeam(int count) {
        return generateMixedLevelTeam(count, DEFAULT_DEPARTMENT_ID);
    }
    
    /**
     * Generates a team of employees distributed across different levels
     * in a specific department.
     * 
     * @param count the total number of employees to generate
     * @param departmentId the department ID for all employees
     * @return a list of employees with varied levels
     */
    public static List<Employee> generateMixedLevelTeam(int count, String departmentId) {
        if (count < 0) {
            throw new IllegalArgumentException("Count cannot be negative: " + count);
        }
        
        List<Employee> employees = new ArrayList<>(count);
        Level[] levels = {Level.JUNIOR, Level.MID, Level.SENIOR, Level.PRINCIPAL};
        String[] titles = {"Junior Engineer", "Software Engineer", "Senior Engineer", "Principal Engineer"};
        double[] baseSalaries = {55000, 75000, 100000, 140000};
        
        for (int i = 0; i < count; i++) {
            // Distribute across levels: 40% Junior, 30% Mid, 20% Senior, 10% Principal
            int levelIndex;
            int mod = i % 10;
            if (mod < 4) {
                levelIndex = 0; // Junior
            } else if (mod < 7) {
                levelIndex = 1; // Mid
            } else if (mod < 9) {
                levelIndex = 2; // Senior
            } else {
                levelIndex = 3; // Principal
            }
            
            double salary = baseSalaries[levelIndex] + (i * 500);
            
            employees.add(
                EmployeeBuilder.anEmployee()
                    .withFirstName("Employee" + i)
                    .withLastName("Test" + i)
                    .withEmail("employee" + i + "@test.com")
                    .withPosition(titles[levelIndex], levels[levelIndex], departmentId)
                    .withSalary(salary)
                    .build()
            );
        }
        return employees;
    }
    
    /**
     * Generates employees evenly distributed across multiple departments.
     * 
     * @param totalEmployees the total number of employees to generate
     * @param departmentCount the number of departments to distribute across
     * @return a list of employees distributed across departments
     */
    public static List<Employee> generateEmployeesAcrossDepartments(int totalEmployees, int departmentCount) {
        if (totalEmployees < 0) {
            throw new IllegalArgumentException("Total employees cannot be negative: " + totalEmployees);
        }
        if (departmentCount <= 0) {
            throw new IllegalArgumentException("Department count must be positive: " + departmentCount);
        }
        
        // Generate department IDs
        List<String> departmentIds = new ArrayList<>(departmentCount);
        for (int i = 0; i < departmentCount; i++) {
            departmentIds.add(UUID.randomUUID().toString());
        }
        
        List<Employee> employees = new ArrayList<>(totalEmployees);
        for (int i = 0; i < totalEmployees; i++) {
            String departmentId = departmentIds.get(i % departmentCount);
            employees.add(
                EmployeeBuilder.anEmployee()
                    .withFirstName("Employee" + i)
                    .withLastName("Dept" + (i % departmentCount))
                    .withEmail("employee" + i + "@test.com")
                    .withSalary(50000 + ((i % departmentCount) * 10000L))
                    .withDepartment(departmentId)
                    .build()
            );
        }
        return employees;
    }
    
    /**
     * Generates a list of unique department IDs.
     * 
     * @param count the number of department IDs to generate
     * @return a list of department ID strings
     */
    public static List<String> generateDepartmentIds(int count) {
        if (count < 0) {
            throw new IllegalArgumentException("Count cannot be negative: " + count);
        }
        
        List<String> ids = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            ids.add(UUID.randomUUID().toString());
        }
        return ids;
    }
    
    /**
     * Generates employees with salaries following a normal distribution.
     * 
     * <p>Uses a pseudo-normal distribution centered around the mean salary.</p>
     * 
     * @param count the number of employees to generate
     * @param meanSalary the mean salary
     * @param stdDev the standard deviation from the mean
     * @return a list of employees with varied salaries
     */
    public static List<Employee> generateWithNormalSalaryDistribution(
            int count, double meanSalary, double stdDev) {
        if (count < 0) {
            throw new IllegalArgumentException("Count cannot be negative: " + count);
        }
        
        List<Employee> employees = new ArrayList<>(count);
        java.util.Random random = new java.util.Random(42); // Fixed seed for reproducibility
        
        for (int i = 0; i < count; i++) {
            // Box-Muller transform for normal distribution
            double u1 = random.nextDouble();
            double u2 = random.nextDouble();
            double z = Math.sqrt(-2 * Math.log(u1)) * Math.cos(2 * Math.PI * u2);
            
            double salary = meanSalary + (z * stdDev);
            // Ensure salary is positive and reasonable
            salary = Math.max(40000, Math.min(salary, 300000));
            salary = Math.round(salary / 1000.0) * 1000; // Round to nearest thousand
            
            employees.add(
                EmployeeBuilder.anEmployee()
                    .withFirstName("Employee" + i)
                    .withLastName("Test" + i)
                    .withEmail("employee" + i + "@test.com")
                    .withSalary(salary)
                    .build()
            );
        }
        return employees;
    }
    
    /**
     * Calculates the average salary from a list of employees.
     * 
     * @param employees the list of employees
     * @return the average salary as BigDecimal
     */
    public static BigDecimal calculateAverageSalary(List<Employee> employees) {
        if (employees == null || employees.isEmpty()) {
            return BigDecimal.ZERO;
        }
        
        BigDecimal total = employees.stream()
            .map(e -> e.getSalary().getAmount())
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        return total.divide(BigDecimal.valueOf(employees.size()), 2, RoundingMode.HALF_UP);
    }
}
