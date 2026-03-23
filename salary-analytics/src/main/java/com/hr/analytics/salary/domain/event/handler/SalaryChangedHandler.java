package com.hr.analytics.salary.domain.event.handler;

import com.hr.analytics.salary.application.projection.SalaryProjection;
import com.hr.analytics.salary.domain.model.SalaryStatistics;
import com.hr.analytics.salary.domain.service.StatisticsCalculator;
import com.hr.analytics.salary.domain.service.TrendAnalyzer;
import com.hr.analytics.salary.infrastructure.cache.RedisStatisticsCache;
import com.hr.analytics.salary.infrastructure.persistence.StatisticsRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Handles SalaryChanged events to recalculate statistics.
 * Triggers cache invalidation and statistics recalculation.
 */
@ApplicationScoped
public class SalaryChangedHandler {

    private static final Logger LOG = LoggerFactory.getLogger(SalaryChangedHandler.class);

    private final StatisticsCalculator calculator;
    private final TrendAnalyzer trendAnalyzer;
    private final SalaryProjection projection;
    private final StatisticsRepository repository;
    private final RedisStatisticsCache cache;

    @Inject
    public SalaryChangedHandler(
            StatisticsCalculator calculator,
            TrendAnalyzer trendAnalyzer,
            SalaryProjection projection,
            StatisticsRepository repository,
            RedisStatisticsCache cache) {
        this.calculator = calculator;
        this.trendAnalyzer = trendAnalyzer;
        this.projection = projection;
        this.repository = repository;
        this.cache = cache;
    }

    /**
     * Handle salary changed event.
     *
     * @param event The salary changed event payload
     */
    public void handle(SalaryChangedEvent event) {
        LOG.info("Handling SalaryChanged event for employee: {}, old={}, new={}",
                event.employeeId(), event.oldSalary(), event.newSalary());

        try {
            // Calculate salary delta
            BigDecimal delta = event.newSalary().subtract(event.oldSalary());
            BigDecimal changePercent = calculateChangePercent(event.oldSalary(), event.newSalary());

            LOG.debug("Salary change: delta={} ({}%)", delta, changePercent);

            // Invalidate affected caches
            invalidateCaches(event);

            // Update department statistics
            updateDepartmentStatistics(event);

            // Update location statistics
            updateLocationStatistics(event);

            // Update industry statistics
            updateIndustryStatistics(event);

            // Update company-wide statistics
            updateCompanyStatistics(event);

            // Save historical data for trend analysis
            saveHistoricalData(event);

            LOG.debug("Successfully processed SalaryChanged event for employee: {}", event.employeeId());

        } catch (Exception e) {
            LOG.error("Error handling SalaryChanged event for employee: {}", event.employeeId(), e);
            throw new EventHandlerException("Failed to handle SalaryChanged event", e);
        }
    }

    /**
     * Handle event asynchronously using virtual threads.
     */
    public CompletableFuture<Void> handleAsync(SalaryChangedEvent event) {
        return CompletableFuture.runAsync(() -> handle(event));
    }

    /**
     * Invalidate all affected caches.
     */
    private void invalidateCaches(SalaryChangedEvent event) {
        // Invalidate department cache
        if (event.department() != null) {
            cache.invalidate("department:" + event.department());
        }

        // Invalidate location cache
        if (event.location() != null) {
            cache.invalidate("location:" + event.location());
        }

        // Invalidate industry cache
        if (event.industry() != null) {
            cache.invalidate("industry:" + event.industry());
        }

        // Invalidate company-wide cache
        cache.invalidate("company:all");

        // Invalidate trend caches
        cache.invalidatePattern("trend:*");

        LOG.debug("Invalidated caches for salary change event");
    }

    /**
     * Update department statistics.
     */
    private void updateDepartmentStatistics(SalaryChangedEvent event) {
        if (event.department() == null || event.department().isBlank()) {
            return;
        }

        String key = "department:" + event.department();

        // Fetch all salaries for department from repository
        List<BigDecimal> salaries = repository.findSalariesByDepartment(event.department());

        // Calculate new statistics
        SalaryStatistics stats = calculator.calculate(salaries, key);

        // Update projection
        projection.updateStatistics(key, stats);

        LOG.debug("Updated department statistics for {}: avg={}, samples={}",
                event.department(), stats.getAverage(), stats.getSampleSize());
    }

    /**
     * Update location statistics.
     */
    private void updateLocationStatistics(SalaryChangedEvent event) {
        if (event.location() == null || event.location().isBlank()) {
            return;
        }

        String key = "location:" + event.location();

        List<BigDecimal> salaries = repository.findSalariesByLocation(event.location());
        SalaryStatistics stats = calculator.calculate(salaries, key);
        projection.updateStatistics(key, stats);

        LOG.debug("Updated location statistics for {}: avg={}, samples={}",
                event.location(), stats.getAverage(), stats.getSampleSize());
    }

    /**
     * Update industry statistics.
     */
    private void updateIndustryStatistics(SalaryChangedEvent event) {
        if (event.industry() == null || event.industry().isBlank()) {
            return;
        }

        String key = "industry:" + event.industry();

        List<BigDecimal> salaries = repository.findSalariesByIndustry(event.industry());
        SalaryStatistics stats = calculator.calculate(salaries, key);
        projection.updateStatistics(key, stats);

        LOG.debug("Updated industry statistics for {}: avg={}, samples={}",
                event.industry(), stats.getAverage(), stats.getSampleSize());
    }

    /**
     * Update company-wide statistics.
     */
    private void updateCompanyStatistics(SalaryChangedEvent event) {
        String key = "company:all";

        List<BigDecimal> allSalaries = repository.findAllSalaries();
        SalaryStatistics stats = calculator.calculate(allSalaries, key);
        projection.updateStatistics(key, stats);

        LOG.debug("Updated company statistics: avg={}, samples={}",
                stats.getAverage(), stats.getSampleSize());
    }

    /**
     * Save historical data for trend analysis.
     */
    private void saveHistoricalData(SalaryChangedEvent event) {
        LocalDate today = LocalDate.now();

        // Save department historical
        if (event.department() != null) {
            SalaryStatistics deptStats = projection.getStatistics("department:" + event.department())
                    .orElse(SalaryStatistics.empty());
            repository.saveHistorical("department", event.department(), deptStats, today);
        }

        // Save company historical
        SalaryStatistics companyStats = projection.getStatistics("company:all")
                .orElse(SalaryStatistics.empty());
        repository.saveHistorical("company", "all", companyStats, today);

        LOG.debug("Saved historical data for trend analysis");
    }

    /**
     * Calculate percentage change between two values.
     */
    private BigDecimal calculateChangePercent(BigDecimal oldValue, BigDecimal newValue) {
        if (oldValue == null || oldValue.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }

        return newValue.subtract(oldValue)
                .divide(oldValue, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Event payload for salary changed events.
     */
    public record SalaryChangedEvent(
            String eventId,
            String employeeId,
            String department,
            String location,
            String industry,
            BigDecimal oldSalary,
            BigDecimal newSalary,
            String changeReason,
            Instant occurredAt
    ) {
        public SalaryChangedEvent {
            if (employeeId == null || employeeId.isBlank()) {
                throw new IllegalArgumentException("Employee ID is required");
            }
            if (oldSalary == null || newSalary == null) {
                throw new IllegalArgumentException("Both old and new salary are required");
            }
        }
    }

    /**
     * Exception for event handling failures.
     */
    public static class EventHandlerException extends RuntimeException {
        public EventHandlerException(String message) {
            super(message);
        }

        public EventHandlerException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
