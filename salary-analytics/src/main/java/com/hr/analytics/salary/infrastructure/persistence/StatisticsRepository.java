package com.hr.analytics.salary.infrastructure.persistence;

import com.hr.analytics.salary.domain.model.SalaryStatistics;
import com.hr.analytics.salary.domain.service.TrendAnalyzer.HistoricalStatistic;
import com.hr.analytics.salary.infrastructure.config.AnalyticsProperties;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.sql.*;
import java.time.Instant;
import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * PostgreSQL repository for salary statistics persistence.
 */
@ApplicationScoped
public class StatisticsRepository {

    private static final Logger LOG = LoggerFactory.getLogger(StatisticsRepository.class);

    private static final String CREATE_TABLES_SQL = """
            CREATE TABLE IF NOT EXISTS salary_statistics (
                id SERIAL PRIMARY KEY,
                group_type VARCHAR(50) NOT NULL,
                group_key VARCHAR(255) NOT NULL UNIQUE,
                average DECIMAL(15,2) NOT NULL,
                minimum DECIMAL(15,2) NOT NULL,
                maximum DECIMAL(15,2) NOT NULL,
                median DECIMAL(15,2) NOT NULL,
                p25 DECIMAL(15,2) NOT NULL,
                p75 DECIMAL(15,2) NOT NULL,
                p90 DECIMAL(15,2) NOT NULL,
                sample_size INTEGER NOT NULL,
                calculated_at TIMESTAMP NOT NULL,
                updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
            );
            
            CREATE INDEX IF NOT EXISTS idx_stats_group_type ON salary_statistics(group_type);
            CREATE INDEX IF NOT EXISTS idx_stats_group_key ON salary_statistics(group_key);
            
            CREATE TABLE IF NOT EXISTS salary_historical (
                id SERIAL PRIMARY KEY,
                group_type VARCHAR(50) NOT NULL,
                group_name VARCHAR(255) NOT NULL,
                average DECIMAL(15,2) NOT NULL,
                minimum DECIMAL(15,2) NOT NULL,
                maximum DECIMAL(15,2) NOT NULL,
                median DECIMAL(15,2) NOT NULL,
                p25 DECIMAL(15,2) NOT NULL,
                p75 DECIMAL(15,2) NOT NULL,
                p90 DECIMAL(15,2) NOT NULL,
                sample_size INTEGER NOT NULL,
                recorded_date DATE NOT NULL,
                created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                UNIQUE(group_type, group_name, recorded_date)
            );
            
            CREATE INDEX IF NOT EXISTS idx_hist_group_date ON salary_historical(group_type, group_name, recorded_date);
            
            CREATE TABLE IF NOT EXISTS employee_salaries (
                id SERIAL PRIMARY KEY,
                employee_id VARCHAR(100) NOT NULL UNIQUE,
                department VARCHAR(255),
                location VARCHAR(255),
                industry VARCHAR(255),
                title VARCHAR(255),
                salary DECIMAL(15,2) NOT NULL,
                created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
            );
            
            CREATE INDEX IF NOT EXISTS idx_salaries_dept ON employee_salaries(department);
            CREATE INDEX IF NOT EXISTS idx_salaries_location ON employee_salaries(location);
            CREATE INDEX IF NOT EXISTS idx_salaries_industry ON employee_salaries(industry);
            
            CREATE TABLE IF NOT EXISTS promotion_metrics (
                id SERIAL PRIMARY KEY,
                employee_id VARCHAR(100) NOT NULL,
                old_title VARCHAR(255),
                new_title VARCHAR(255),
                old_salary DECIMAL(15,2),
                new_salary DECIMAL(15,2),
                salary_increase DECIMAL(15,2),
                increase_percent DECIMAL(5,2),
                department VARCHAR(255),
                promoted_at TIMESTAMP NOT NULL,
                created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
            );
            
            CREATE INDEX IF NOT EXISTS idx_promo_employee ON promotion_metrics(employee_id);
            """;

    private final AnalyticsProperties properties;
    private HikariDataSource dataSource;

    @Inject
    public StatisticsRepository(AnalyticsProperties properties) {
        this.properties = properties;
    }

    @PostConstruct
    public void init() {
        LOG.info("Initializing PostgreSQL connection pool: {}", properties.getPostgresUrl());

        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(properties.getPostgresUrl());
        config.setUsername(properties.getPostgresUsername());
        config.setPassword(properties.getPostgresPassword());
        config.setMaximumPoolSize(properties.getPostgresPoolSize());
        config.setMinimumIdle(2);
        config.setConnectionTimeout(10000);
        config.setIdleTimeout(300000);
        config.setMaxLifetime(1800000);
        config.setPoolName("salary-analytics-pool");

        dataSource = new HikariDataSource(config);

        // Initialize tables
        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute(CREATE_TABLES_SQL);
            LOG.info("Database tables initialized successfully");
        } catch (SQLException e) {
            LOG.error("Failed to initialize database tables", e);
            throw new AnalyticsPersistenceException("Failed to initialize database", e);
        }

        LOG.info("PostgreSQL connection pool initialized");
    }

    @PreDestroy
    public void destroy() {
        if (dataSource != null && !dataSource.isClosed()) {
            LOG.info("Closing PostgreSQL connection pool");
            dataSource.close();
        }
    }

    /**
     * Save statistics for a group.
     */
    public void save(String groupKey, SalaryStatistics stats) {
        if (groupKey == null || stats == null) {
            return;
        }

        String[] parts = groupKey.split(":", 2);
        String groupType = parts.length > 0 ? parts[0] : "unknown";
        String groupName = parts.length > 1 ? parts[1] : groupKey;

        String sql = """
                INSERT INTO salary_statistics 
                    (group_type, group_key, average, minimum, maximum, median, p25, p75, p90, sample_size, calculated_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP)
                ON CONFLICT (group_key) DO UPDATE SET
                    average = EXCLUDED.average,
                    minimum = EXCLUDED.minimum,
                    maximum = EXCLUDED.maximum,
                    median = EXCLUDED.median,
                    p25 = EXCLUDED.p25,
                    p75 = EXCLUDED.p75,
                    p90 = EXCLUDED.p90,
                    sample_size = EXCLUDED.sample_size,
                    calculated_at = EXCLUDED.calculated_at,
                    updated_at = CURRENT_TIMESTAMP
                """;

        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, groupType);
            stmt.setString(2, groupKey);
            stmt.setBigDecimal(3, stats.getAverage());
            stmt.setBigDecimal(4, stats.getMinimum());
            stmt.setBigDecimal(5, stats.getMaximum());
            stmt.setBigDecimal(6, stats.getMedian());
            stmt.setBigDecimal(7, stats.getP25());
            stmt.setBigDecimal(8, stats.getP75());
            stmt.setBigDecimal(9, stats.getP90());
            stmt.setInt(10, stats.getSampleSize());
            stmt.setTimestamp(11, Timestamp.from(stats.getCalculatedAt()));

            stmt.executeUpdate();
            LOG.debug("Saved statistics for key: {}", groupKey);

        } catch (SQLException e) {
            LOG.error("Failed to save statistics for key: {}", groupKey, e);
            throw new AnalyticsPersistenceException("Failed to save statistics", e);
        }
    }

    /**
     * Find statistics by group key.
     */
    public Optional<SalaryStatistics> findByGroupKey(String groupKey) {
        if (groupKey == null) {
            return Optional.empty();
        }

        String sql = """
                SELECT average, minimum, maximum, median, p25, p75, p90, sample_size, calculated_at
                FROM salary_statistics WHERE group_key = ?
                """;

        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, groupKey);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    SalaryStatistics stats = new SalaryStatistics.Builder()
                            .average(rs.getBigDecimal("average"))
                            .minimum(rs.getBigDecimal("minimum"))
                            .maximum(rs.getBigDecimal("maximum"))
                            .median(rs.getBigDecimal("median"))
                            .p25(rs.getBigDecimal("p25"))
                            .p75(rs.getBigDecimal("p75"))
                            .p90(rs.getBigDecimal("p90"))
                            .sampleSize(rs.getInt("sample_size"))
                            .calculatedAt(rs.getTimestamp("calculated_at").toInstant())
                            .groupKey(groupKey)
                            .build();

                    return Optional.of(stats);
                }
            }

        } catch (SQLException e) {
            LOG.error("Failed to find statistics for key: {}", groupKey, e);
            throw new AnalyticsPersistenceException("Failed to find statistics", e);
        }

        return Optional.empty();
    }

    /**
     * Find all group keys by type.
     */
    public List<String> findAllGroupKeysByType(String groupType) {
        String sql = "SELECT group_key FROM salary_statistics WHERE group_type = ?";
        List<String> keys = new ArrayList<>();

        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, groupType);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    keys.add(rs.getString("group_key"));
                }
            }

        } catch (SQLException e) {
            LOG.error("Failed to find group keys for type: {}", groupType, e);
        }

        return keys;
    }

    /**
     * Find all salaries.
     */
    public List<BigDecimal> findAllSalaries() {
        String sql = "SELECT salary FROM employee_salaries";
        List<BigDecimal> salaries = new ArrayList<>();

        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                salaries.add(rs.getBigDecimal("salary"));
            }

        } catch (SQLException e) {
            LOG.error("Failed to find all salaries", e);
        }

        return salaries;
    }

    /**
     * Find salaries by department.
     */
    public List<BigDecimal> findSalariesByDepartment(String department) {
        String sql = "SELECT salary FROM employee_salaries WHERE department = ?";
        return findSalariesByField(sql, department);
    }

    /**
     * Find salaries by location.
     */
    public List<BigDecimal> findSalariesByLocation(String location) {
        String sql = "SELECT salary FROM employee_salaries WHERE location = ?";
        return findSalariesByField(sql, location);
    }

    /**
     * Find salaries by industry.
     */
    public List<BigDecimal> findSalariesByIndustry(String industry) {
        String sql = "SELECT salary FROM employee_salaries WHERE industry = ?";
        return findSalariesByField(sql, industry);
    }

    private List<BigDecimal> findSalariesByField(String sql, String value) {
        List<BigDecimal> salaries = new ArrayList<>();

        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, value);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    salaries.add(rs.getBigDecimal("salary"));
                }
            }

        } catch (SQLException e) {
            LOG.error("Failed to find salaries for value: {}", value, e);
        }

        return salaries;
    }

    /**
     * Save historical statistics.
     */
    public void saveHistorical(String groupType, String groupName, SalaryStatistics stats, LocalDate date) {
        String sql = """
                INSERT INTO salary_historical 
                    (group_type, group_name, average, minimum, maximum, median, p25, p75, p90, sample_size, recorded_date)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT (group_type, group_name, recorded_date) DO UPDATE SET
                    average = EXCLUDED.average,
                    minimum = EXCLUDED.minimum,
                    maximum = EXCLUDED.maximum,
                    median = EXCLUDED.median,
                    p25 = EXCLUDED.p25,
                    p75 = EXCLUDED.p75,
                    p90 = EXCLUDED.p90,
                    sample_size = EXCLUDED.sample_size
                """;

        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, groupType);
            stmt.setString(2, groupName);
            stmt.setBigDecimal(3, stats.getAverage());
            stmt.setBigDecimal(4, stats.getMinimum());
            stmt.setBigDecimal(5, stats.getMaximum());
            stmt.setBigDecimal(6, stats.getMedian());
            stmt.setBigDecimal(7, stats.getP25());
            stmt.setBigDecimal(8, stats.getP75());
            stmt.setBigDecimal(9, stats.getP90());
            stmt.setInt(10, stats.getSampleSize());
            stmt.setDate(11, Date.valueOf(date));

            stmt.executeUpdate();
            LOG.debug("Saved historical statistics for {}/{}", groupType, groupName);

        } catch (SQLException e) {
            LOG.error("Failed to save historical statistics", e);
        }
    }

    /**
     * Find historical statistics for a group.
     */
    public List<HistoricalStatistic> findHistoricalByGroup(String groupType, String groupName, Period period) {
        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minus(period);

        String sql = """
                SELECT average, minimum, maximum, median, p25, p75, p90, sample_size, recorded_date
                FROM salary_historical
                WHERE group_type = ? AND group_name = ? AND recorded_date >= ? AND recorded_date <= ?
                ORDER BY recorded_date ASC
                """;

        List<HistoricalStatistic> results = new ArrayList<>();

        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, groupType);
            stmt.setString(2, groupName);
            stmt.setDate(3, Date.valueOf(startDate));
            stmt.setDate(4, Date.valueOf(endDate));

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    SalaryStatistics stats = new SalaryStatistics.Builder()
                            .average(rs.getBigDecimal("average"))
                            .minimum(rs.getBigDecimal("minimum"))
                            .maximum(rs.getBigDecimal("maximum"))
                            .median(rs.getBigDecimal("median"))
                            .p25(rs.getBigDecimal("p25"))
                            .p75(rs.getBigDecimal("p75"))
                            .p90(rs.getBigDecimal("p90"))
                            .sampleSize(rs.getInt("sample_size"))
                            .build();

                    LocalDate date = rs.getDate("recorded_date").toLocalDate();
                    results.add(new HistoricalStatistic(date, stats));
                }
            }

        } catch (SQLException e) {
            LOG.error("Failed to find historical statistics for {}/{}", groupType, groupName, e);
        }

        return results;
    }

    /**
     * Save promotion metrics.
     */
    public void savePromotionMetric(String employeeId, String oldTitle, String newTitle,
                                    BigDecimal oldSalary, BigDecimal newSalary,
                                    BigDecimal salaryIncrease, BigDecimal increasePercent,
                                    String department, Instant promotedAt) {
        String sql = """
                INSERT INTO promotion_metrics 
                    (employee_id, old_title, new_title, old_salary, new_salary, 
                     salary_increase, increase_percent, department, promoted_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;

        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, employeeId);
            stmt.setString(2, oldTitle);
            stmt.setString(3, newTitle);
            stmt.setBigDecimal(4, oldSalary);
            stmt.setBigDecimal(5, newSalary);
            stmt.setBigDecimal(6, salaryIncrease);
            stmt.setBigDecimal(7, increasePercent);
            stmt.setString(8, department);
            stmt.setTimestamp(9, Timestamp.from(promotedAt));

            stmt.executeUpdate();
            LOG.debug("Saved promotion metrics for employee: {}", employeeId);

        } catch (SQLException e) {
            LOG.error("Failed to save promotion metrics", e);
        }
    }

    /**
     * Save or update employee salary.
     */
    public void saveEmployeeSalary(String employeeId, String department, String location,
                                   String industry, String title, BigDecimal salary) {
        String sql = """
                INSERT INTO employee_salaries 
                    (employee_id, department, location, industry, title, salary)
                VALUES (?, ?, ?, ?, ?, ?)
                ON CONFLICT (employee_id) DO UPDATE SET
                    department = EXCLUDED.department,
                    location = EXCLUDED.location,
                    industry = EXCLUDED.industry,
                    title = EXCLUDED.title,
                    salary = EXCLUDED.salary,
                    updated_at = CURRENT_TIMESTAMP
                """;

        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, employeeId);
            stmt.setString(2, department);
            stmt.setString(3, location);
            stmt.setString(4, industry);
            stmt.setString(5, title);
            stmt.setBigDecimal(6, salary);

            stmt.executeUpdate();
            LOG.debug("Saved employee salary for: {}", employeeId);

        } catch (SQLException e) {
            LOG.error("Failed to save employee salary", e);
        }
    }

    /**
     * Exception for persistence failures.
     */
    public static class AnalyticsPersistenceException extends RuntimeException {
        public AnalyticsPersistenceException(String message) {
            super(message);
        }

        public AnalyticsPersistenceException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
