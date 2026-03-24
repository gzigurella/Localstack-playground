package com.hr.analytics.employee.infrastructure.persistence.postgresql;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Base class for PostgreSQL integration tests using TestContainers.
 * 
 * <p>This abstract class provides a reusable PostgreSQL test container configuration
 * that can be extended by any test class requiring PostgreSQL database integration.</p>
 * 
 * <h2>Features:</h2>
 * <ul>
 *   <li>Automatic PostgreSQL container lifecycle management</li>
 *   <li>JDBC connection initialization</li>
 *   <li>Automatic truncation of all tables after each test</li>
 *   <li>System property configuration for test configuration</li>
 * </ul>
 * 
 * <h2>Usage:</h2>
 * <pre>{@code
 * class MyRepositoryTest extends AbstractPostgreSQLTest {
 *     
 *     @Test
 *     void shouldSaveEmployee() throws SQLException {
 *         Connection conn = getConnection();
 *         // ... test code
 *     }
 * }
 * }</pre>
 * 
 * @see PostgreSQLContainer
 * @see Testcontainers
 */
@Testcontainers
public abstract class AbstractPostgreSQLTest {
    
    private static final String POSTGRES_IMAGE = "postgres:16-alpine";
    private static final String TEST_DATABASE_NAME = "hr_analytics_test";
    private static final String TEST_USERNAME = "test";
    private static final String TEST_PASSWORD = "test";
    
    /**
     * PostgreSQL container instance shared across all test classes.
     * Uses the postgres:16-alpine Docker image for lightweight testing.
     */
    @Container
    protected static final PostgreSQLContainer<?> postgresContainer = 
        new PostgreSQLContainer<>(DockerImageName.parse(POSTGRES_IMAGE))
            .withDatabaseName(TEST_DATABASE_NAME)
            .withUsername(TEST_USERNAME)
            .withPassword(TEST_PASSWORD);
    
    protected static Connection connection;
    
    /**
     * Initializes the PostgreSQL connection.
     * Sets system properties for configuration injection.
     */
    @BeforeAll
    static void setupPostgreSQL() throws SQLException {
        postgresContainer.start();
        
        // Set system properties for configuration
        System.setProperty("postgres.url", postgresContainer.getJdbcUrl());
        System.setProperty("postgres.username", postgresContainer.getUsername());
        System.setProperty("postgres.password", postgresContainer.getPassword());
        System.setProperty("postgres.database", TEST_DATABASE_NAME);
        
        // Initialize JDBC connection
        connection = DriverManager.getConnection(
            postgresContainer.getJdbcUrl(),
            postgresContainer.getUsername(),
            postgresContainer.getPassword()
        );
        
        // Initialize schema if needed
        initializeSchema();
    }
    
    /**
     * Initializes the database schema with required tables.
     * This method creates the basic schema structure for testing.
     */
    private static void initializeSchema() throws SQLException {
        try (Statement statement = connection.createStatement()) {
            // Create employees table for read model
            statement.execute("""
                CREATE TABLE IF NOT EXISTS employees (
                    id VARCHAR(36) PRIMARY KEY,
                    first_name VARCHAR(100) NOT NULL,
                    last_name VARCHAR(100) NOT NULL,
                    email VARCHAR(255) NOT NULL UNIQUE,
                    title VARCHAR(200),
                    level VARCHAR(50),
                    department_id VARCHAR(36),
                    salary_amount DECIMAL(19, 2),
                    salary_currency VARCHAR(3),
                    hire_date TIMESTAMP WITH TIME ZONE,
                    last_salary_change_date TIMESTAMP WITH TIME ZONE,
                    terminated BOOLEAN DEFAULT FALSE,
                    termination_date TIMESTAMP WITH TIME ZONE,
                    version BIGINT DEFAULT 0,
                    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
                    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
                )
                """);
            
            // Create index on email for faster lookups
            statement.execute("""
                CREATE INDEX IF NOT EXISTS idx_employees_email ON employees(email)
                """);
            
            // Create index on department for filtering
            statement.execute("""
                CREATE INDEX IF NOT EXISTS idx_employees_department ON employees(department_id)
                """);
        }
    }
    
    /**
     * Cleans up all tables in the test database after each test.
     * This ensures test isolation by truncating all data.
     */
    @AfterEach
    void cleanup() throws SQLException {
        if (connection != null && !connection.isClosed()) {
            // Get all user tables
            List<String> tables = new ArrayList<>();
            try (Statement statement = connection.createStatement();
                 ResultSet rs = statement.executeQuery("""
                     SELECT tablename FROM pg_tables 
                     WHERE schemaname = 'public'
                     """)) {
                while (rs.next()) {
                    tables.add(rs.getString("tablename"));
                }
            }
            
            // Truncate all tables (restart identity to reset sequences)
            try (Statement statement = connection.createStatement()) {
                statement.execute("SET CONSTRAINTS ALL DEFERRED");
                for (String table : tables) {
                    statement.execute("TRUNCATE TABLE " + table + " RESTART IDENTITY CASCADE");
                }
            }
        }
    }
    
    /**
     * Returns the JDBC connection for the test database.
     * 
     * @return the JDBC connection
     */
    protected Connection getConnection() {
        return connection;
    }
    
    /**
     * Returns the JDBC URL for the test database.
     * 
     * @return the JDBC URL
     */
    protected String getJdbcUrl() {
        return postgresContainer.getJdbcUrl();
    }
    
    /**
     * Returns the username for the test database.
     * 
     * @return the username
     */
    protected String getUsername() {
        return postgresContainer.getUsername();
    }
    
    /**
     * Returns the password for the test database.
     * 
     * @return the password
     */
    protected String getPassword() {
        return postgresContainer.getPassword();
    }
    
    /**
     * Returns the database name.
     * 
     * @return the database name
     */
    protected String getDatabaseName() {
        return TEST_DATABASE_NAME;
    }
    
    /**
     * Executes a SQL query and returns the result.
     * 
     * @param sql the SQL query to execute
     * @return the ResultSet
     * @throws SQLException if query execution fails
     */
    protected ResultSet executeQuery(String sql) throws SQLException {
        return connection.createStatement().executeQuery(sql);
    }
    
    /**
     * Executes a SQL update statement.
     * 
     * @param sql the SQL statement to execute
     * @return the number of rows affected
     * @throws SQLException if execution fails
     */
    protected int executeUpdate(String sql) throws SQLException {
        return connection.createStatement().executeUpdate(sql);
    }
}
