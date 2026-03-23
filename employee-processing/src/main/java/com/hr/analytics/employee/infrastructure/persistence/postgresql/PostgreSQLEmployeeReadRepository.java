package com.hr.analytics.employee.infrastructure.persistence.postgresql;

import com.hr.analytics.employee.domain.model.DepartmentId;
import com.hr.analytics.employee.domain.model.Employee;
import com.hr.analytics.employee.domain.model.EmployeeId;
import com.hr.analytics.employee.domain.model.Level;
import com.hr.analytics.employee.domain.model.Money;
import com.hr.analytics.employee.domain.model.Position;
import com.hr.analytics.employee.infrastructure.config.InfrastructureProperties;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.logging.Logger;

@ApplicationScoped
public class PostgreSQLEmployeeReadRepository {

    private static final Logger LOGGER = Logger.getLogger(PostgreSQLEmployeeReadRepository.class.getName());
    private final InfrastructureProperties properties;

    @Inject
    public PostgreSQLEmployeeReadRepository(InfrastructureProperties properties) {
        this.properties = properties;
        initializeSchema();
    }

    private void initializeSchema() {
        try (Connection conn = getConnection()) {
            String sql = """
                CREATE TABLE IF NOT EXISTS employee_read_model (
                    id VARCHAR(36) PRIMARY KEY,
                    first_name VARCHAR(100) NOT NULL,
                    last_name VARCHAR(100) NOT NULL,
                    email VARCHAR(255) NOT NULL UNIQUE,
                    position_title VARCHAR(100) NOT NULL,
                    level VARCHAR(20) NOT NULL,
                    department_id VARCHAR(36) NOT NULL,
                    salary_amount DECIMAL(12,2) NOT NULL,
                    salary_currency VARCHAR(3) NOT NULL,
                    hire_date TIMESTAMP NOT NULL,
                    last_salary_change_date TIMESTAMP NOT NULL,
                    terminated BOOLEAN NOT NULL DEFAULT FALSE,
                    termination_date TIMESTAMP,
                    version BIGINT NOT NULL,
                    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
                )
                """;
            conn.createStatement().execute(sql);
            LOGGER.info("Initialized employee_read_model table");
        } catch (SQLException e) {
            LOGGER.severe("Failed to initialize schema: " + e.getMessage());
        }
    }

    private Connection getConnection() throws SQLException {
        String url = properties.getPostgresUrl();
        String username = properties.getPostgresUsername();
        String password = properties.getPostgresPassword();
        return DriverManager.getConnection(url, username, password);
    }

    public Optional<Employee> findById(EmployeeId employeeId) {
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                 "SELECT * FROM employee_read_model WHERE id = ?")) {
            
            stmt.setString(1, employeeId.asString());
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                return Optional.of(mapToEmployee(rs));
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find employee: " + employeeId, e);
        }
    }

    public List<Employee> findByDepartment(DepartmentId departmentId) {
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                 "SELECT * FROM employee_read_model WHERE department_id = ? ORDER BY last_name, first_name")) {
            
            stmt.setString(1, departmentId.asString());
            ResultSet rs = stmt.executeQuery();
            
            List<Employee> employees = new ArrayList<>();
            while (rs.next()) {
                employees.add(mapToEmployee(rs));
            }
            return employees;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find employees by department: " + departmentId, e);
        }
    }

    public List<Employee> findAll() {
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                 "SELECT * FROM employee_read_model ORDER BY last_name, first_name")) {
            
            ResultSet rs = stmt.executeQuery();
            
            List<Employee> employees = new ArrayList<>();
            while (rs.next()) {
                employees.add(mapToEmployee(rs));
            }
            return employees;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find all employees", e);
        }
    }

    public void upsert(Employee employee) {
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement("""
                 INSERT INTO employee_read_model (
                     id, first_name, last_name, email, position_title, level,
                     department_id, salary_amount, salary_currency, hire_date,
                     last_salary_change_date, terminated, termination_date, version, updated_at
                 ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP)
                 ON CONFLICT (id) DO UPDATE SET
                     first_name = EXCLUDED.first_name,
                     last_name = EXCLUDED.last_name,
                     email = EXCLUDED.email,
                     position_title = EXCLUDED.position_title,
                     level = EXCLUDED.level,
                     department_id = EXCLUDED.department_id,
                     salary_amount = EXCLUDED.salary_amount,
                     salary_currency = EXCLUDED.salary_currency,
                     last_salary_change_date = EXCLUDED.last_salary_change_date,
                     terminated = EXCLUDED.terminated,
                     termination_date = EXCLUDED.termination_date,
                     version = EXCLUDED.version,
                     updated_at = CURRENT_TIMESTAMP
                 """)) {
            
            stmt.setString(1, employee.getId().asString());
            stmt.setString(2, employee.getFirstName());
            stmt.setString(3, employee.getLastName());
            stmt.setString(4, employee.getEmail());
            stmt.setString(5, employee.getTitle());
            stmt.setString(6, employee.getLevel().name());
            stmt.setString(7, employee.getDepartmentId().asString());
            stmt.setBigDecimal(8, employee.getSalary().getAmount());
            stmt.setString(9, employee.getSalary().getCurrencyCode());
            stmt.setTimestamp(10, java.sql.Timestamp.from(employee.getHireDate()));
            stmt.setTimestamp(11, java.sql.Timestamp.from(employee.getLastSalaryChangeDate()));
            stmt.setBoolean(12, employee.isTerminated());
            stmt.setTimestamp(13, employee.getTerminationDate() != null ? 
                java.sql.Timestamp.from(employee.getTerminationDate()) : null);
            stmt.setLong(14, employee.getVersion());
            
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to upsert employee: " + employee.getId(), e);
        }
    }

    private Employee mapToEmployee(ResultSet rs) throws SQLException {
        EmployeeId id = EmployeeId.of(rs.getString("id"));
        String firstName = rs.getString("first_name");
        String lastName = rs.getString("last_name");
        String email = rs.getString("email");
        String positionTitle = rs.getString("position_title");
        Level level = Level.valueOf(rs.getString("level"));
        DepartmentId departmentId = DepartmentId.of(rs.getString("department_id"));
        Position position = Position.of(positionTitle, level, departmentId);
        Money salary = Money.of(rs.getBigDecimal("salary_amount"), rs.getString("salary_currency"));
        Instant hireDate = rs.getTimestamp("hire_date").toInstant();
        Instant lastSalaryChangeDate = rs.getTimestamp("last_salary_change_date").toInstant();
        boolean terminated = rs.getBoolean("terminated");
        java.sql.Timestamp terminationDateTs = rs.getTimestamp("termination_date");
        Instant terminationDate = terminationDateTs != null ? terminationDateTs.toInstant() : null;
        long version = rs.getLong("version");

        return Employee.reconstitute(id, firstName, lastName, email, position, salary, 
            hireDate, lastSalaryChangeDate, terminated, terminationDate, version);
    }
}
