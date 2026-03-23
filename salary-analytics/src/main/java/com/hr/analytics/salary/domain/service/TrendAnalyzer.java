package com.hr.analytics.salary.domain.service;

import com.hr.analytics.salary.domain.model.SalaryStatistics;
import com.hr.analytics.salary.domain.model.SalaryTrend;
import com.hr.analytics.salary.domain.model.SalaryTrend.TrendDirection;
import com.hr.analytics.salary.domain.model.SalaryTrend.TrendPoint;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Domain service for analyzing salary trends over time.
 * Stateless service for trend detection and analysis.
 */
public class TrendAnalyzer {

    private static final BigDecimal SIGNIFICANT_CHANGE_THRESHOLD = new BigDecimal("5.0");
    private static final int MIN_DATA_POINTS_FOR_TREND = 2;

    /**
     * Analyze salary trend for a specific group over a period.
     *
     * @param historicalStats List of historical statistics ordered by date
     * @param groupKey        Group identifier
     * @param period          Analysis period
     * @return Salary trend analysis
     */
    public SalaryTrend analyzeTrend(
            List<HistoricalStatistic> historicalStats,
            String groupKey,
            Period period) {

        if (historicalStats == null || historicalStats.size() < MIN_DATA_POINTS_FOR_TREND) {
            return createEmptyTrend(groupKey);
        }

        // Sort by date
        List<HistoricalStatistic> sorted = new ArrayList<>(historicalStats);
        sorted.sort((a, b) -> a.date().compareTo(b.date()));

        LocalDate periodStart = sorted.get(0).date();
        LocalDate periodEnd = sorted.get(sorted.size() - 1).date();

        BigDecimal startValue = sorted.get(0).statistics().getAverage();
        BigDecimal endValue = sorted.get(sorted.size() - 1).statistics().getAverage();

        // Calculate changes
        BigDecimal absoluteChange = endValue.subtract(startValue);
        BigDecimal percentageChange = SalaryTrend.calculatePercentageChange(startValue, endValue);

        // Determine direction
        TrendDirection direction = SalaryTrend.determineDirection(percentageChange, SIGNIFICANT_CHANGE_THRESHOLD);

        // Build data points
        List<TrendPoint> dataPoints = sorted.stream()
                .map(h -> new TrendPoint(h.date(), h.statistics().getAverage(), h.statistics().getSampleSize()))
                .toList();

        // Calculate volatility index (average of absolute percentage changes between consecutive points)
        BigDecimal volatilityIndex = calculateVolatilityIndex(sorted);

        return new SalaryTrend.Builder()
                .groupKey(groupKey)
                .direction(direction)
                .percentageChange(percentageChange)
                .absoluteChange(absoluteChange)
                .periodStartValue(startValue)
                .periodEndValue(endValue)
                .periodStart(periodStart)
                .periodEnd(periodEnd)
                .dataPoints(dataPoints)
                .volatilityIndex(volatilityIndex)
                .build();
    }

    /**
     * Analyze trends for multiple groups.
     *
     * @param groupHistoricalStats Map of group key to historical statistics
     * @param period               Analysis period
     * @return Map of group keys to trend analysis
     */
    public Map<String, SalaryTrend> analyzeMultipleTrends(
            Map<String, List<HistoricalStatistic>> groupHistoricalStats,
            Period period) {

        if (groupHistoricalStats == null || groupHistoricalStats.isEmpty()) {
            return Map.of();
        }

        return groupHistoricalStats.entrySet().stream()
                .collect(java.util.stream.Collectors.toMap(
                        Map.Entry::getKey,
                        entry -> analyzeTrend(entry.getValue(), entry.getKey(), period)
                ));
    }

    /**
     * Detect if a trend is accelerating (rate of change is increasing).
     *
     * @param trend The trend to analyze
     * @return true if trend is accelerating
     */
    public boolean isTrendAccelerating(SalaryTrend trend) {
        if (!trend.hasDataPoints() || trend.getDataPointCount() < 3) {
            return false;
        }

        List<TrendPoint> points = trend.getDataPoints();
        int midPoint = points.size() / 2;

        // Calculate first half change rate
        BigDecimal firstHalfChange = calculateChangeRate(
                points.subList(0, midPoint + 1)
        );

        // Calculate second half change rate
        BigDecimal secondHalfChange = calculateChangeRate(
                points.subList(midPoint, points.size())
        );

        // If both positive and second is higher, or both negative and second is lower (more negative)
        if (firstHalfChange.compareTo(BigDecimal.ZERO) >= 0 && secondHalfChange.compareTo(BigDecimal.ZERO) >= 0) {
            return secondHalfChange.compareTo(firstHalfChange) > 0;
        } else if (firstHalfChange.compareTo(BigDecimal.ZERO) <= 0 && secondHalfChange.compareTo(BigDecimal.ZERO) <= 0) {
            return secondHalfChange.compareTo(firstHalfChange) < 0;
        }

        return false;
    }

    /**
     * Predict future salary based on trend.
     *
     * @param trend        Historical trend
     * @param monthsAhead  Number of months to predict
     * @return Predicted salary value
     */
    public BigDecimal predictFutureSalary(SalaryTrend trend, int monthsAhead) {
        if (!trend.hasDataPoints() || monthsAhead <= 0) {
            return BigDecimal.ZERO;
        }

        // Simple linear extrapolation based on percentage change
        BigDecimal monthlyChangeRate = trend.getPercentageChange()
                .divide(BigDecimal.valueOf(12), 4, RoundingMode.HALF_UP);

        BigDecimal futureChange = monthlyChangeRate
                .multiply(BigDecimal.valueOf(monthsAhead));

        return trend.getPeriodEndValue()
                .multiply(BigDecimal.ONE.add(futureChange.divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP)))
                .setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Calculate trend strength (how consistent the trend is).
     *
     * @param trend The trend to analyze
     * @return Strength value between 0 (weak) and 1 (strong)
     */
    public BigDecimal calculateTrendStrength(SalaryTrend trend) {
        if (!trend.hasDataPoints() || trend.getDataPointCount() < 3) {
            return BigDecimal.ZERO;
        }

        // Count how many consecutive moves are in the same direction
        List<TrendPoint> points = trend.getDataPoints();
        int consistentMoves = 0;
        int totalMoves = points.size() - 1;

        for (int i = 1; i < points.size(); i++) {
            BigDecimal change = points.get(i).getValue().subtract(points.get(i - 1).getValue());

            boolean isUpTrend = trend.getDirection() == TrendDirection.UP;
            boolean isConsistent = (isUpTrend && change.compareTo(BigDecimal.ZERO) >= 0) ||
                    (!isUpTrend && change.compareTo(BigDecimal.ZERO) <= 0);

            if (isConsistent) {
                consistentMoves++;
            }
        }

        return BigDecimal.valueOf(consistentMoves)
                .divide(BigDecimal.valueOf(totalMoves), 2, RoundingMode.HALF_UP);
    }

    /**
     * Compare two trends and determine which is performing better.
     *
     * @param trend1 First trend
     * @param trend2 Second trend
     * @return Comparison result (-1: trend1 better, 0: equal, 1: trend2 better)
     */
    public int compareTrends(SalaryTrend trend1, SalaryTrend trend2) {
        if (trend1 == null && trend2 == null) return 0;
        if (trend1 == null) return 1;
        if (trend2 == null) return -1;

        return trend2.getPercentageChange().compareTo(trend1.getPercentageChange());
    }

    /**
     * Find anomalies in trend data (values that deviate significantly from trend line).
     *
     * @param trend         The trend to analyze
     * @param thresholdPercent Deviation threshold percentage
     * @return List of anomaly dates
     */
    public List<LocalDate> findAnomalies(SalaryTrend trend, BigDecimal thresholdPercent) {
        if (!trend.hasDataPoints() || trend.getDataPointCount() < 3) {
            return List.of();
        }

        List<TrendPoint> points = trend.getDataPoints();
        List<LocalDate> anomalies = new ArrayList<>();

        // Calculate expected values using linear interpolation
        BigDecimal startValue = points.get(0).getValue();
        BigDecimal endValue = points.get(points.size() - 1).getValue();
        BigDecimal totalChange = endValue.subtract(startValue);
        BigDecimal changePerPoint = totalChange.divide(
                BigDecimal.valueOf(points.size() - 1),
                4,
                RoundingMode.HALF_UP
        );

        for (int i = 0; i < points.size(); i++) {
            TrendPoint point = points.get(i);
            BigDecimal expectedValue = startValue.add(changePerPoint.multiply(BigDecimal.valueOf(i)));
            BigDecimal deviation = point.getValue().subtract(expectedValue).abs();
            BigDecimal deviationPercent = expectedValue.compareTo(BigDecimal.ZERO) > 0
                    ? deviation.divide(expectedValue, 4, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100))
                    : BigDecimal.ZERO;

            if (deviationPercent.compareTo(thresholdPercent) > 0) {
                anomalies.add(point.getDate());
            }
        }

        return anomalies;
    }

    /**
     * Calculate volatility index from historical statistics.
     */
    private BigDecimal calculateVolatilityIndex(List<HistoricalStatistic> stats) {
        if (stats.size() < 2) {
            return BigDecimal.ZERO;
        }

        BigDecimal totalChange = BigDecimal.ZERO;
        for (int i = 1; i < stats.size(); i++) {
            BigDecimal change = stats.get(i).statistics().getAverage()
                    .subtract(stats.get(i - 1).statistics().getAverage())
                    .abs();
            totalChange = totalChange.add(change);
        }

        return totalChange.divide(
                BigDecimal.valueOf(stats.size() - 1),
                2,
                RoundingMode.HALF_UP
        );
    }

    /**
     * Calculate change rate for a list of points.
     */
    private BigDecimal calculateChangeRate(List<TrendPoint> points) {
        if (points.size() < 2) {
            return BigDecimal.ZERO;
        }

        BigDecimal start = points.get(0).getValue();
        BigDecimal end = points.get(points.size() - 1).getValue();

        return SalaryTrend.calculatePercentageChange(start, end);
    }

    /**
     * Create an empty trend result.
     */
    private SalaryTrend createEmptyTrend(String groupKey) {
        return new SalaryTrend.Builder()
                .groupKey(groupKey)
                .direction(TrendDirection.STABLE)
                .percentageChange(BigDecimal.ZERO)
                .absoluteChange(BigDecimal.ZERO)
                .periodStartValue(BigDecimal.ZERO)
                .periodEndValue(BigDecimal.ZERO)
                .periodStart(LocalDate.now())
                .periodEnd(LocalDate.now())
                .build();
    }

    /**
     * Record representing a historical statistic entry.
     */
    public record HistoricalStatistic(
            LocalDate date,
            SalaryStatistics statistics
    ) {
        public HistoricalStatistic {
            if (date == null) {
                throw new IllegalArgumentException("Date cannot be null");
            }
            if (statistics == null) {
                throw new IllegalArgumentException("Statistics cannot be null");
            }
        }
    }
}
