package com.hr.analytics.salary.domain.service;

import com.hr.analytics.salary.domain.model.SalaryStatistics;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Domain service for calculating salary statistics.
 * Pure functions with no side effects - stateless.
 */
public class StatisticsCalculator {

    /**
     * Calculate statistics from a list of salaries.
     *
     * @param salaries List of salary values
     * @return Calculated statistics
     */
    public SalaryStatistics calculate(List<BigDecimal> salaries) {
        return SalaryStatistics.from(salaries, null);
    }

    /**
     * Calculate statistics from a list of salaries with group key.
     *
     * @param salaries List of salary values
     * @param groupKey Group identifier (department, location, etc.)
     * @return Calculated statistics
     */
    public SalaryStatistics calculate(List<BigDecimal> salaries, String groupKey) {
        return SalaryStatistics.from(salaries, groupKey);
    }

    /**
     * Calculate statistics grouped by a classifier function.
     *
     * @param salaries   List of salary values with their group keys
     * @param classifier Function to extract group key
     * @param <T>        Type of the salary entry
     * @return Map of group keys to statistics
     */
    public <T> Map<String, SalaryStatistics> calculateByGroup(
            List<T> salaries,
            java.util.function.Function<T, String> classifier,
            java.util.function.Function<T, BigDecimal> valueExtractor) {

        if (salaries == null || salaries.isEmpty()) {
            return Collections.emptyMap();
        }

        return salaries.stream()
                .collect(Collectors.groupingBy(
                        classifier,
                        Collectors.mapping(
                                valueExtractor,
                                Collectors.collectingAndThen(
                                        Collectors.toList(),
                                        list -> SalaryStatistics.from(list, null)
                                )
                        )
                ));
    }

    /**
     * Calculate statistics by department.
     *
     * @param departmentSalaries Map of department to salary list
     * @return Map of department to statistics
     */
    public Map<String, SalaryStatistics> calculateByDepartment(
            Map<String, List<BigDecimal>> departmentSalaries) {

        if (departmentSalaries == null || departmentSalaries.isEmpty()) {
            return Collections.emptyMap();
        }

        return departmentSalaries.entrySet().stream()
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        entry -> SalaryStatistics.from(entry.getValue(), entry.getKey())
                ));
    }

    /**
     * Calculate statistics by location.
     *
     * @param locationSalaries Map of location to salary list
     * @return Map of location to statistics
     */
    public Map<String, SalaryStatistics> calculateByLocation(
            Map<String, List<BigDecimal>> locationSalaries) {

        if (locationSalaries == null || locationSalaries.isEmpty()) {
            return Collections.emptyMap();
        }

        return locationSalaries.entrySet().stream()
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        entry -> SalaryStatistics.from(entry.getValue(), entry.getKey())
                ));
    }

    /**
     * Calculate statistics by industry.
     *
     * @param industrySalaries Map of industry to salary list
     * @return Map of industry to statistics
     */
    public Map<String, SalaryStatistics> calculateByIndustry(
            Map<String, List<BigDecimal>> industrySalaries) {

        if (industrySalaries == null || industrySalaries.isEmpty()) {
            return Collections.emptyMap();
        }

        return industrySalaries.entrySet().stream()
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        entry -> SalaryStatistics.from(entry.getValue(), entry.getKey())
                ));
    }

    /**
     * Calculate percentile from sorted list.
     *
     * @param sorted     Sorted list of values
     * @param percentile Percentile to calculate (0-100)
     * @return The percentile value
     */
    public BigDecimal calculatePercentile(List<BigDecimal> sorted, double percentile) {
        if (sorted == null || sorted.isEmpty()) {
            return BigDecimal.ZERO;
        }

        List<BigDecimal> copy = new ArrayList<>(sorted);
        Collections.sort(copy);

        return calculatePercentileInternal(copy, percentile);
    }

    /**
     * Calculate median from sorted list.
     *
     * @param sorted Sorted list of values
     * @return The median value
     */
    public BigDecimal calculateMedian(List<BigDecimal> sorted) {
        return calculatePercentile(sorted, 50);
    }

    /**
     * Calculate standard deviation.
     *
     * @param salaries List of salary values
     * @return Standard deviation
     */
    public BigDecimal calculateStandardDeviation(List<BigDecimal> salaries) {
        if (salaries == null || salaries.size() < 2) {
            return BigDecimal.ZERO;
        }

        // Calculate mean
        BigDecimal sum = salaries.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal mean = sum.divide(BigDecimal.valueOf(salaries.size()), 10, java.math.RoundingMode.HALF_UP);

        // Calculate variance
        BigDecimal variance = salaries.stream()
                .map(s -> s.subtract(mean).pow(2))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(salaries.size()), 10, java.math.RoundingMode.HALF_UP);

        // Calculate standard deviation (sqrt)
        return BigDecimal.valueOf(Math.sqrt(variance.doubleValue()))
                .setScale(2, java.math.RoundingMode.HALF_UP);
    }

    /**
     * Merge two statistics into one (weighted average).
     *
     * @param stats1 First statistics
     * @param stats2 Second statistics
     * @return Merged statistics
     */
    public SalaryStatistics merge(SalaryStatistics stats1, SalaryStatistics stats2) {
        if (stats1 == null || stats1.isEmpty()) {
            return stats2 != null ? stats2 : SalaryStatistics.empty();
        }
        if (stats2 == null || stats2.isEmpty()) {
            return stats1;
        }

        int totalSamples = stats1.getSampleSize() + stats2.getSampleSize();

        // Weighted average
        BigDecimal weightedAvg = stats1.getAverage()
                .multiply(BigDecimal.valueOf(stats1.getSampleSize()))
                .add(stats2.getAverage().multiply(BigDecimal.valueOf(stats2.getSampleSize())))
                .divide(BigDecimal.valueOf(totalSamples), 2, java.math.RoundingMode.HALF_UP);

        // Min/Max
        BigDecimal min = stats1.getMinimum().min(stats2.getMinimum());
        BigDecimal max = stats1.getMaximum().max(stats2.getMaximum());

        // Approximate percentiles using weighted average (not perfect but reasonable)
        BigDecimal median = weightedPercentile(stats1, stats2, 50, totalSamples);
        BigDecimal p25 = weightedPercentile(stats1, stats2, 25, totalSamples);
        BigDecimal p75 = weightedPercentile(stats1, stats2, 75, totalSamples);
        BigDecimal p90 = weightedPercentile(stats1, stats2, 90, totalSamples);

        return new SalaryStatistics.Builder()
                .average(weightedAvg)
                .minimum(min)
                .maximum(max)
                .median(median)
                .p25(p25)
                .p75(p75)
                .p90(p90)
                .sampleSize(totalSamples)
                .build();
    }

    /**
     * Internal percentile calculation assuming sorted list.
     */
    private BigDecimal calculatePercentileInternal(List<BigDecimal> sorted, double percentile) {
        if (sorted.isEmpty()) {
            return BigDecimal.ZERO;
        }

        if (sorted.size() == 1) {
            return sorted.get(0);
        }

        double position = (percentile / 100.0) * (sorted.size() - 1);
        int lowerIndex = (int) Math.floor(position);
        int upperIndex = (int) Math.ceil(position);

        if (lowerIndex == upperIndex) {
            return sorted.get(lowerIndex);
        }

        BigDecimal lower = sorted.get(lowerIndex);
        BigDecimal upper = sorted.get(upperIndex);
        BigDecimal fraction = BigDecimal.valueOf(position - lowerIndex);

        return lower.add(upper.subtract(lower).multiply(fraction))
                .setScale(2, java.math.RoundingMode.HALF_UP);
    }

    /**
     * Weighted percentile approximation.
     */
    private BigDecimal weightedPercentile(SalaryStatistics stats1, SalaryStatistics stats2,
                                          double percentile, int totalSamples) {
        double weight1 = (double) stats1.getSampleSize() / totalSamples;
        double weight2 = (double) stats2.getSampleSize() / totalSamples;

        BigDecimal p1 = getPercentileValue(stats1, percentile);
        BigDecimal p2 = getPercentileValue(stats2, percentile);

        return p1.multiply(BigDecimal.valueOf(weight1))
                .add(p2.multiply(BigDecimal.valueOf(weight2)))
                .setScale(2, java.math.RoundingMode.HALF_UP);
    }

    private BigDecimal getPercentileValue(SalaryStatistics stats, double percentile) {
        if (percentile <= 25) return stats.getP25();
        if (percentile <= 50) return stats.getMedian();
        if (percentile <= 75) return stats.getP75();
        return stats.getP90();
    }
}
