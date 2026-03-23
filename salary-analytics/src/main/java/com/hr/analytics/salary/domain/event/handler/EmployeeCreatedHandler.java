package com.hr.analytics.salary.domain.event.handler;

import com.hr.analytics.salary.application.projection.SalaryProjection;
import com.hr.analytics.salary.domain.model.SalaryStatistics;
import com.hr.analytics.salary.domain.service.StatisticsCalculator;
import com.hr.analytics.salary.infrastructure.persistence.StatisticsRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Handles EmployeeCreated events to initialize salary statistics.
 * Event format received from employee-processing module.
 */
@ApplicationScoped
public class EmployeeCreatedHandler {

    private static final Logger LOG = LoggerFactory.getLogger(EmployeeCreatedHandler.class);

    private final StatisticsCalculator calculator;
    private final SalaryProjection projection;
    private final StatisticsRepository repository;

    @Inject
    public EmployeeCreatedHandler(
            StatisticsCalculator calculator,
            SalaryProjection projection,
            StatisticsRepository repository) {
        this.calculator = calculator;
        this.projection = projection;
        this.repository = repository;
    }

    /**
     * Handle employee created event.
     *
     * @param event The employee created event payload
     */
    public void handle(EmployeeCreatedEvent event) {
        LOG.info("Handling EmployeeCreated event for employee: {}", event.employeeId());

        try {
            // Extract salary information
            BigDecimal salary = event.salary();
            String department = event.department();
            String location = event.location();
            String industry = event.industry();

            // Update department statistics
            updateGroupStatistics("department", department, salary);

            // Update location statistics
            updateGroupStatistics("location", location, salary);

            // Update industry statistics
            updateGroupStatistics("industry", industry, salary);

            // Update company-wide statistics
            updateCompanyStatistics(salary);

            LOG.debug("Successfully processed EmployeeCreated event for employee: {}", event.employeeId());

        } catch (Exception e) {
            LOG.error("Error handling EmployeeCreated event for employee: {}", event.employeeId(), e);
            throw new EventHandlerException("Failed to handle EmployeeCreated event", e);
        }
    }

    /**
     * Handle event asynchronously using virtual threads.
     */
    public CompletableFuture<Void> handleAsync(EmployeeCreatedEvent event) {
        return CompletableFuture.runAsync(() -> handle(event));
    }

    /**
     * Update statistics for a specific group.
     */
    private void updateGroupStatistics(String groupType, String groupKey, BigDecimal newSalary) {
        if (groupKey == null || groupKey.isBlank()) {
            return;
        }

        String cacheKey = groupType + ":" + groupKey;

        // Get current statistics or create empty
        SalaryStatistics currentStats = projection.getStatistics(cacheKey)
                .orElseGet(() -> SalaryStatistics.empty(cacheKey));

        // Recalculate with new salary
        // In a real scenario, we'd fetch all salaries for this group from repository
        // For now, we'll update the statistics incrementally
        SalaryStatistics updatedStats = incrementStatistics(currentStats, newSalary);

        // Update projection (cache + persist)
        projection.updateStatistics(cacheKey, updatedStats);

        LOG.debug("Updated {} statistics for {}: avg={}, samples={}",
                groupType, groupKey, updatedStats.getAverage(), updatedStats.getSampleSize());
    }

    /**
     * Update company-wide statistics.
     */
    private void updateCompanyStatistics(BigDecimal newSalary) {
        String companyKey = "company:all";

        SalaryStatistics currentStats = projection.getStatistics(companyKey)
                .orElseGet(() -> SalaryStatistics.empty(companyKey));

        SalaryStatistics updatedStats = incrementStatistics(currentStats, newSalary);

        projection.updateStatistics(companyKey, updatedStats);

        LOG.debug("Updated company statistics: avg={}, samples={}",
                updatedStats.getAverage(), updatedStats.getSampleSize());
    }

    /**
     * Incrementally update statistics with a new salary.
     * This is an approximation - for accurate statistics, recalculate from all data.
     */
    private SalaryStatistics incrementStatistics(SalaryStatistics current, BigDecimal newSalary) {
        int newSampleSize = current.getSampleSize() + 1;

        // Calculate new weighted average
        BigDecimal currentTotal = current.getAverage()
                .multiply(BigDecimal.valueOf(current.getSampleSize()));
        BigDecimal newAverage = currentTotal.add(newSalary)
                .divide(BigDecimal.valueOf(newSampleSize), 2, java.math.RoundingMode.HALF_UP);

        // Update min/max
        BigDecimal newMin = current.isEmpty() ? newSalary : current.getMinimum().min(newSalary);
        BigDecimal newMax = current.isEmpty() ? newSalary : current.getMaximum().max(newSalary);

        return new SalaryStatistics.Builder()
                .average(newAverage)
                .minimum(newMin)
                .maximum(newMax)
                .median(newAverage) // Approximation
                .p25(newAverage)    // Approximation
                .p75(newAverage)    // Approximation
                .p90(newAverage)    // Approximation
                .sampleSize(newSampleSize)
                .groupKey(current.getGroupKey())
                .build();
    }

    /**
     * Event payload for employee created events.
     */
    public record EmployeeCreatedEvent(
            String eventId,
            String employeeId,
            String firstName,
            String lastName,
            String email,
            String department,
            String location,
            String industry,
            BigDecimal salary,
            java.time.Instant occurredAt
    ) {
        public EmployeeCreatedEvent {
            if (employeeId == null || employeeId.isBlank()) {
                throw new IllegalArgumentException("Employee ID is required");
            }
            if (salary == null || salary.compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalArgumentException("Valid salary is required");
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
