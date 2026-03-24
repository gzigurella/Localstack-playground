package com.hr.analytics.salary.application.service;

import com.hr.analytics.salary.domain.model.SalaryStatistics;
import com.hr.analytics.salary.domain.model.SalaryTrend;
import com.hr.analytics.salary.domain.model.SalaryTrend.TrendDirection;
import com.hr.analytics.salary.domain.model.SalaryTrend.TrendPoint;
import com.hr.analytics.salary.domain.service.StatisticsCalculator;
import com.hr.analytics.salary.domain.service.TrendAnalyzer;
import com.hr.analytics.salary.application.projection.SalaryProjection;
import com.hr.analytics.salary.infrastructure.persistence.StatisticsRepository;
import com.hr.analytics.salary.infrastructure.cache.RedisStatisticsCache;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Application service orchestrating salary analytics operations.
 * Coordinates between domain services, projections, and infrastructure.
 */
@ApplicationScoped
public class AnalyticsApplicationService {

    private static final Logger LOG = LoggerFactory.getLogger(AnalyticsApplicationService.class);

    private final StatisticsCalculator calculator;
    private final TrendAnalyzer trendAnalyzer;
    private final SalaryProjection projection;
    private final StatisticsRepository repository;
    private final RedisStatisticsCache cache;

    // Virtual thread executor for async operations
    private final ExecutorService virtualThreadExecutor;

    @Inject
    public AnalyticsApplicationService(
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
        this.virtualThreadExecutor = Executors.newVirtualThreadPerTaskExecutor();
    }

    /**
     * Get overall company statistics.
     *
     * @return Company-wide salary statistics
     */
    public Optional<SalaryStatistics> getOverallStatistics() {
        LOG.debug("Getting overall company statistics");
        return projection.getCompanyStatistics();
    }

    /**
     * Get statistics for a specific department.
     *
     * @param departmentName Department name
     * @return Department statistics
     */
    public Optional<SalaryStatistics> getDepartmentStatistics(String departmentName) {
        if (departmentName == null || departmentName.isBlank()) {
            return Optional.empty();
        }

        String key = "department:" + departmentName;
        LOG.debug("Getting statistics for department: {}", departmentName);
        return projection.getStatistics(key);
    }

    /**
     * Get statistics for a specific location.
     *
     * @param locationName Location name
     * @return Location statistics
     */
    public Optional<SalaryStatistics> getLocationStatistics(String locationName) {
        if (locationName == null || locationName.isBlank()) {
            return Optional.empty();
        }

        String key = "location:" + locationName;
        LOG.debug("Getting statistics for location: {}", locationName);
        return projection.getStatistics(key);
    }

    /**
     * Get statistics for a specific industry.
     *
     * @param industryName Industry name
     * @return Industry statistics
     */
    public Optional<SalaryStatistics> getIndustryStatistics(String industryName) {
        if (industryName == null || industryName.isBlank()) {
            return Optional.empty();
        }

        String key = "industry:" + industryName;
        LOG.debug("Getting statistics for industry: {}", industryName);
        return projection.getStatistics(key);
    }

    /**
     * Get all department statistics.
     *
     * @return Map of department name to statistics
     */
    public Map<String, SalaryStatistics> getAllDepartmentStatistics() {
        LOG.debug("Getting all department statistics");
        return projection.getAllDepartmentStatistics();
    }

    /**
     * Get all location statistics.
     *
     * @return Map of location name to statistics
     */
    public Map<String, SalaryStatistics> getAllLocationStatistics() {
        LOG.debug("Getting all location statistics");
        return projection.getAllLocationStatistics();
    }

    /**
     * Get all industry statistics.
     *
     * @return Map of industry name to statistics
     */
    public Map<String, SalaryStatistics> getAllIndustryStatistics() {
        LOG.debug("Getting all industry statistics");
        return projection.getAllIndustryStatistics();
    }

    /**
     * Get salary trend for company.
     *
     * @param period Analysis period
     * @return Salary trend analysis
     */
    public SalaryTrend getCompanyTrend(java.time.Period period) {
        LOG.debug("Getting company trend for period: {}", period);

        String cacheKey = "trend:company:" + period;

        // Check cache
        Optional<SalaryTrend> cached = cache.getTrend(cacheKey);
        if (cached.isPresent()) {
            return cached.get();
        }

        // Get historical data
        List<TrendAnalyzer.HistoricalStatistic> historical = repository.findHistoricalByGroup(
                "company", "all", period
        );

        // Analyze trend
        SalaryTrend trend = trendAnalyzer.analyzeTrend(historical, "company:all", period);

        // Cache result
        cache.putTrend(cacheKey, trend);

        return trend;
    }

    /**
     * Get salary trend for a specific department.
     *
     * @param departmentName Department name
     * @param period         Analysis period
     * @return Salary trend analysis
     */
    public SalaryTrend getDepartmentTrend(String departmentName, java.time.Period period) {
        if (departmentName == null || departmentName.isBlank()) {
            return createEmptyTrend("unknown");
        }

        LOG.debug("Getting trend for department: {}, period: {}", departmentName, period);

        String cacheKey = "trend:department:" + departmentName + ":" + period;

        // Check cache
        Optional<SalaryTrend> cached = cache.getTrend(cacheKey);
        if (cached.isPresent()) {
            return cached.get();
        }

        // Get historical data
        List<TrendAnalyzer.HistoricalStatistic> historical = repository.findHistoricalByGroup(
                "department", departmentName, period
        );

        // Analyze trend
        SalaryTrend trend = trendAnalyzer.analyzeTrend(
                historical, "department:" + departmentName, period
        );

        // Cache result
        cache.putTrend(cacheKey, trend);

        return trend;
    }

    /**
     * Calculate and cache statistics for a department.
     *
     * @param departmentName Department name
     * @return Calculated statistics
     */
    public SalaryStatistics calculateAndCacheDepartment(String departmentName) {
        if (departmentName == null || departmentName.isBlank()) {
            return SalaryStatistics.empty();
        }

        LOG.info("Calculating statistics for department: {}", departmentName);

        // Fetch all salaries for department
        List<BigDecimal> salaries = repository.findSalariesByDepartment(departmentName);

        // Calculate statistics
        SalaryStatistics stats = calculator.calculate(salaries, "department:" + departmentName);

        // Update projection
        projection.updateStatistics("department:" + departmentName, stats);

        LOG.info("Calculated statistics for department {}: avg={}, samples={}",
                departmentName, stats.getAverage(), stats.getSampleSize());

        return stats;
    }

    /**
     * Recalculate all statistics.
     */
    public void recalculateAll() {
        LOG.info("Starting full statistics recalculation");

        // Invalidate all caches
        projection.invalidateAllCaches();

        // Recalculate departments
        List<String> deptKeys = repository.findAllGroupKeysByType("department");
        for (String key : deptKeys) {
            String deptName = key.replace("department:", "");
            calculateAndCacheDepartment(deptName);
        }

        // Recalculate locations
        List<String> locKeys = repository.findAllGroupKeysByType("location");
        for (String key : locKeys) {
            String locName = key.replace("location:", "");
            calculateAndCacheLocation(locName);
        }

        // Recalculate industries
        List<String> indKeys = repository.findAllGroupKeysByType("industry");
        for (String key : indKeys) {
            String indName = key.replace("industry:", "");
            calculateAndCacheIndustry(indName);
        }

        // Recalculate company-wide
        calculateAndCacheCompany();

        LOG.info("Completed full statistics recalculation");
    }

    /**
     * Recalculate all statistics asynchronously using virtual threads.
     *
     * @return CompletableFuture for the operation
     */
    public CompletableFuture<Void> recalculateAllAsync() {
        return CompletableFuture.runAsync(
                this::recalculateAll,
                virtualThreadExecutor
        );
    }

    /**
     * Calculate and cache location statistics.
     */
    private SalaryStatistics calculateAndCacheLocation(String locationName) {
        if (locationName == null || locationName.isBlank()) {
            return SalaryStatistics.empty();
        }

        List<BigDecimal> salaries = repository.findSalariesByLocation(locationName);
        SalaryStatistics stats = calculator.calculate(salaries, "location:" + locationName);
        projection.updateStatistics("location:" + locationName, stats);

        return stats;
    }

    /**
     * Calculate and cache industry statistics.
     */
    private SalaryStatistics calculateAndCacheIndustry(String industryName) {
        if (industryName == null || industryName.isBlank()) {
            return SalaryStatistics.empty();
        }

        List<BigDecimal> salaries = repository.findSalariesByIndustry(industryName);
        SalaryStatistics stats = calculator.calculate(salaries, "industry:" + industryName);
        projection.updateStatistics("industry:" + industryName, stats);

        return stats;
    }

    /**
     * Calculate and cache company-wide statistics.
     */
    private SalaryStatistics calculateAndCacheCompany() {
        List<BigDecimal> salaries = repository.findAllSalaries();
        SalaryStatistics stats = calculator.calculate(salaries, "company:all");
        projection.updateStatistics("company:all", stats);

        LOG.info("Calculated company statistics: avg={}, samples={}",
                stats.getAverage(), stats.getSampleSize());

        return stats;
    }

    /**
     * Create empty trend result.
     */
    private SalaryTrend createEmptyTrend(String groupKey) {
        return new SalaryTrend.Builder()
                .groupKey(groupKey)
                .build();
    }

    /**
     * Shutdown executor on application stop.
     */
    public void shutdown() {
        virtualThreadExecutor.shutdown();
        LOG.info("AnalyticsApplicationService shutdown complete");
    }
}
