package com.hr.analytics.salary.domain.event.handler;

import com.hr.analytics.salary.application.projection.SalaryProjection;
import com.hr.analytics.salary.domain.model.SalaryStatistics;
import com.hr.analytics.salary.domain.model.SalaryTrend;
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
import java.time.Period;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Handles EmployeePromoted events to update analytics for promotion-related salary changes.
 * Performs special handling for promotion-related statistics and trends.
 */
@ApplicationScoped
public class EmployeePromotedHandler {

    private static final Logger LOG = LoggerFactory.getLogger(EmployeePromotedHandler.class);

    private final StatisticsCalculator calculator;
    private final TrendAnalyzer trendAnalyzer;
    private final SalaryProjection projection;
    private final StatisticsRepository repository;
    private final RedisStatisticsCache cache;

    @Inject
    public EmployeePromotedHandler(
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
     * Handle employee promoted event.
     *
     * @param event The employee promoted event payload
     */
    public void handle(EmployeePromotedEvent event) {
        LOG.info("Handling EmployeePromoted event for employee: {} from {} to {}",
                event.employeeId(), event.oldTitle(), event.newTitle());

        try {
            // Calculate promotion-related metrics
            BigDecimal salaryIncrease = event.newSalary().subtract(event.oldSalary());
            BigDecimal increasePercent = calculateIncreasePercent(event.oldSalary(), event.newSalary());

            LOG.debug("Promotion salary increase: {} ({}%)", salaryIncrease, increasePercent);

            // Track promotion statistics
            trackPromotionMetrics(event, salaryIncrease, increasePercent);

            // Handle department changes if applicable
            if (event.oldDepartment() != null && !event.oldDepartment().equals(event.newDepartment())) {
                handleDepartmentChange(event);
            }

            // Update new department statistics
            updateDepartmentStatistics(event);

            // Update location statistics
            updateLocationStatistics(event);

            // Update industry statistics
            updateIndustryStatistics(event);

            // Update company-wide statistics
            updateCompanyStatistics(event);

            // Invalidate caches
            invalidateCaches(event);

            // Save promotion-specific historical data
            savePromotionHistoricalData(event);

            LOG.debug("Successfully processed EmployeePromoted event for employee: {}", event.employeeId());

        } catch (Exception e) {
            LOG.error("Error handling EmployeePromoted event for employee: {}", event.employeeId(), e);
            throw new EventHandlerException("Failed to handle EmployeePromoted event", e);
        }
    }

    /**
     * Handle event asynchronously using virtual threads.
     */
    public CompletableFuture<Void> handleAsync(EmployeePromotedEvent event) {
        return CompletableFuture.runAsync(() -> handle(event));
    }

    /**
     * Track promotion-related metrics.
     */
    private void trackPromotionMetrics(EmployeePromotedEvent event, BigDecimal salaryIncrease, BigDecimal increasePercent) {
        // Save promotion metrics for reporting
        repository.savePromotionMetric(
                event.employeeId(),
                event.oldTitle(),
                event.newTitle(),
                event.oldSalary(),
                event.newSalary(),
                salaryIncrease,
                increasePercent,
                event.newDepartment(),
                event.occurredAt()
        );

        // Update average promotion increase by title transition
        String transitionKey = "promotion:" + event.oldTitle() + "->" + event.newTitle();
        updatePromotionTransitionStats(transitionKey, increasePercent);

        LOG.debug("Tracked promotion metrics for transition: {}", transitionKey);
    }

    /**
     * Update statistics for promotion transitions.
     */
    private void updatePromotionTransitionStats(String transitionKey, BigDecimal increasePercent) {
        String cacheKey = "stats:" + transitionKey;

        // Get existing stats or create new
        SalaryStatistics existing = projection.getStatistics(cacheKey)
                .orElseGet(() -> SalaryStatistics.empty(cacheKey));

        // Create new statistics with this data point
        // This is a simplified version - in production, you'd aggregate all transitions
        SalaryStatistics updated = new SalaryStatistics.Builder()
                .average(increasePercent)
                .minimum(increasePercent)
                .maximum(increasePercent)
                .median(increasePercent)
                .p25(increasePercent)
                .p75(increasePercent)
                .p90(increasePercent)
                .sampleSize(1)
                .groupKey(transitionKey)
                .build();

        projection.updateStatistics(cacheKey, updated);
    }

    /**
     * Handle department change during promotion.
     */
    private void handleDepartmentChange(EmployeePromotedEvent event) {
        // Remove from old department statistics
        if (event.oldDepartment() != null) {
            String oldKey = "department:" + event.oldDepartment();
            cache.invalidate(oldKey);

            List<BigDecimal> oldDeptSalaries = repository.findSalariesByDepartment(event.oldDepartment());
            SalaryStatistics oldDeptStats = calculator.calculate(oldDeptSalaries, oldKey);
            projection.updateStatistics(oldKey, oldDeptStats);

            LOG.debug("Updated old department statistics: {}", event.oldDepartment());
        }
    }

    /**
     * Update department statistics.
     */
    private void updateDepartmentStatistics(EmployeePromotedEvent event) {
        if (event.newDepartment() == null || event.newDepartment().isBlank()) {
            return;
        }

        String key = "department:" + event.newDepartment();
        cache.invalidate(key);

        List<BigDecimal> salaries = repository.findSalariesByDepartment(event.newDepartment());
        SalaryStatistics stats = calculator.calculate(salaries, key);
        projection.updateStatistics(key, stats);

        LOG.debug("Updated department statistics for {}: avg={}, samples={}",
                event.newDepartment(), stats.getAverage(), stats.getSampleSize());
    }

    /**
     * Update location statistics.
     */
    private void updateLocationStatistics(EmployeePromotedEvent event) {
        if (event.location() == null || event.location().isBlank()) {
            return;
        }

        String key = "location:" + event.location();
        cache.invalidate(key);

        List<BigDecimal> salaries = repository.findSalariesByLocation(event.location());
        SalaryStatistics stats = calculator.calculate(salaries, key);
        projection.updateStatistics(key, stats);

        LOG.debug("Updated location statistics for {}: avg={}, samples={}",
                event.location(), stats.getAverage(), stats.getSampleSize());
    }

    /**
     * Update industry statistics.
     */
    private void updateIndustryStatistics(EmployeePromotedEvent event) {
        if (event.industry() == null || event.industry().isBlank()) {
            return;
        }

        String key = "industry:" + event.industry();
        cache.invalidate(key);

        List<BigDecimal> salaries = repository.findSalariesByIndustry(event.industry());
        SalaryStatistics stats = calculator.calculate(salaries, key);
        projection.updateStatistics(key, stats);

        LOG.debug("Updated industry statistics for {}: avg={}, samples={}",
                event.industry(), stats.getAverage(), stats.getSampleSize());
    }

    /**
     * Update company-wide statistics.
     */
    private void updateCompanyStatistics(EmployeePromotedEvent event) {
        String key = "company:all";
        cache.invalidate(key);

        List<BigDecimal> allSalaries = repository.findAllSalaries();
        SalaryStatistics stats = calculator.calculate(allSalaries, key);
        projection.updateStatistics(key, stats);

        LOG.debug("Updated company statistics: avg={}, samples={}",
                stats.getAverage(), stats.getSampleSize());
    }

    /**
     * Invalidate all affected caches.
     */
    private void invalidateCaches(EmployeePromotedEvent event) {
        // Invalidate department caches
        if (event.oldDepartment() != null) {
            cache.invalidate("department:" + event.oldDepartment());
        }
        if (event.newDepartment() != null) {
            cache.invalidate("department:" + event.newDepartment());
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
        cache.invalidatePattern("promotion:*");

        LOG.debug("Invalidated caches for promotion event");
    }

    /**
     * Save promotion-specific historical data.
     */
    private void savePromotionHistoricalData(EmployeePromotedEvent event) {
        LocalDate today = LocalDate.now();

        // Save department historical
        if (event.newDepartment() != null) {
            SalaryStatistics deptStats = projection.getStatistics("department:" + event.newDepartment())
                    .orElse(SalaryStatistics.empty());
            repository.saveHistorical("department", event.newDepartment(), deptStats, today);
        }

        // Save promotion-specific historical
        SalaryStatistics promotionStats = new SalaryStatistics.Builder()
                .average(event.newSalary().subtract(event.oldSalary()))
                .minimum(event.newSalary().subtract(event.oldSalary()))
                .maximum(event.newSalary().subtract(event.oldSalary()))
                .median(event.newSalary().subtract(event.oldSalary()))
                .sampleSize(1)
                .groupKey("promotion:" + today.toString())
                .build();

        repository.saveHistorical("promotion", event.newTitle(), promotionStats, today);

        LOG.debug("Saved promotion historical data");
    }

    /**
     * Calculate percentage increase.
     */
    private BigDecimal calculateIncreasePercent(BigDecimal oldSalary, BigDecimal newSalary) {
        if (oldSalary == null || oldSalary.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }

        return newSalary.subtract(oldSalary)
                .divide(oldSalary, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Event payload for employee promoted events.
     */
    public record EmployeePromotedEvent(
            String eventId,
            String employeeId,
            String oldTitle,
            String newTitle,
            String oldDepartment,
            String newDepartment,
            String location,
            String industry,
            BigDecimal oldSalary,
            BigDecimal newSalary,
            String promotionReason,
            Instant occurredAt
    ) {
        public EmployeePromotedEvent {
            if (employeeId == null || employeeId.isBlank()) {
                throw new IllegalArgumentException("Employee ID is required");
            }
            if (newTitle == null || newTitle.isBlank()) {
                throw new IllegalArgumentException("New title is required");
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
