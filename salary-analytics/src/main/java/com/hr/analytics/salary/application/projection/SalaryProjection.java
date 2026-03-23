package com.hr.analytics.salary.application.projection;

import com.hr.analytics.salary.domain.model.SalaryStatistics;
import com.hr.analytics.salary.infrastructure.cache.RedisStatisticsCache;
import com.hr.analytics.salary.infrastructure.persistence.StatisticsRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Projection manager for salary statistics read models.
 * Handles caching and persistence of calculated statistics.
 */
@ApplicationScoped
public class SalaryProjection {

    private static final Logger LOG = LoggerFactory.getLogger(SalaryProjection.class);

    private final RedisStatisticsCache cache;
    private final StatisticsRepository repository;

    @Inject
    public SalaryProjection(
            RedisStatisticsCache cache,
            StatisticsRepository repository) {
        this.cache = cache;
        this.repository = repository;
    }

    /**
     * Get statistics for a specific group.
     * Follows cache-aside pattern: check cache first, then database.
     *
     * @param groupKey The group key (e.g., "department:Engineering")
     * @return Optional containing statistics if found
     */
    public Optional<SalaryStatistics> getStatistics(String groupKey) {
        if (groupKey == null || groupKey.isBlank()) {
            return Optional.empty();
        }

        // Try cache first
        Optional<SalaryStatistics> cached = cache.get(groupKey);
        if (cached.isPresent()) {
            LOG.debug("Cache hit for statistics: {}", groupKey);
            return cached;
        }

        // Fall back to database
        Optional<SalaryStatistics> fromDb = repository.findByGroupKey(groupKey);
        if (fromDb.isPresent()) {
            // Populate cache
            cache.put(groupKey, fromDb.get());
            LOG.debug("Database hit for statistics: {}, populated cache", groupKey);
        }

        return fromDb;
    }

    /**
     * Update statistics for a specific group.
     * Updates both cache and database.
     *
     * @param groupKey The group key
     * @param stats    The statistics to save
     */
    public void updateStatistics(String groupKey, SalaryStatistics stats) {
        if (groupKey == null || groupKey.isBlank() || stats == null) {
            return;
        }

        // Update database first (source of truth)
        repository.save(groupKey, stats);

        // Update cache
        cache.put(groupKey, stats);

        LOG.debug("Updated statistics for {}: avg={}, samples={}",
                groupKey, stats.getAverage(), stats.getSampleSize());
    }

    /**
     * Invalidate cache for a specific group.
     *
     * @param groupKey The group key to invalidate
     */
    public void invalidateCache(String groupKey) {
        if (groupKey == null || groupKey.isBlank()) {
            return;
        }

        cache.invalidate(groupKey);
        LOG.debug("Invalidated cache for: {}", groupKey);
    }

    /**
     * Get all department statistics.
     *
     * @return Map of department names to statistics
     */
    public Map<String, SalaryStatistics> getAllDepartmentStatistics() {
        Map<String, SalaryStatistics> result = new HashMap<>();

        // Get all department keys from repository
        var departmentKeys = repository.findAllGroupKeysByType("department");

        for (String key : departmentKeys) {
            getStatistics(key).ifPresent(stats -> {
                // Extract department name from key
                String deptName = key.replace("department:", "");
                result.put(deptName, stats);
            });
        }

        LOG.debug("Retrieved statistics for {} departments", result.size());
        return result;
    }

    /**
     * Get all location statistics.
     *
     * @return Map of location names to statistics
     */
    public Map<String, SalaryStatistics> getAllLocationStatistics() {
        Map<String, SalaryStatistics> result = new HashMap<>();

        var locationKeys = repository.findAllGroupKeysByType("location");

        for (String key : locationKeys) {
            getStatistics(key).ifPresent(stats -> {
                String locationName = key.replace("location:", "");
                result.put(locationName, stats);
            });
        }

        LOG.debug("Retrieved statistics for {} locations", result.size());
        return result;
    }

    /**
     * Get all industry statistics.
     *
     * @return Map of industry names to statistics
     */
    public Map<String, SalaryStatistics> getAllIndustryStatistics() {
        Map<String, SalaryStatistics> result = new HashMap<>();

        var industryKeys = repository.findAllGroupKeysByType("industry");

        for (String key : industryKeys) {
            getStatistics(key).ifPresent(stats -> {
                String industryName = key.replace("industry:", "");
                result.put(industryName, stats);
            });
        }

        LOG.debug("Retrieved statistics for {} industries", result.size());
        return result;
    }

    /**
     * Get company-wide statistics.
     *
     * @return Company-wide statistics
     */
    public Optional<SalaryStatistics> getCompanyStatistics() {
        return getStatistics("company:all");
    }

    /**
     * Invalidate all caches.
     */
    public void invalidateAllCaches() {
        cache.invalidatePattern("*");
        LOG.info("Invalidated all caches");
    }

    /**
     * Refresh statistics from database (bypass cache).
     *
     * @param groupKey The group key to refresh
     * @return Optional containing refreshed statistics
     */
    public Optional<SalaryStatistics> refreshStatistics(String groupKey) {
        if (groupKey == null || groupKey.isBlank()) {
            return Optional.empty();
        }

        // Invalidate cache first
        cache.invalidate(groupKey);

        // Get from database
        Optional<SalaryStatistics> fromDb = repository.findByGroupKey(groupKey);

        // Update cache if found
        fromDb.ifPresent(stats -> cache.put(groupKey, stats));

        LOG.debug("Refreshed statistics for: {}", groupKey);
        return fromDb;
    }
}
