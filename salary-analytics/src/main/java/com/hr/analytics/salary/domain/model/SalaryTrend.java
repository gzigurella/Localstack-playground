package com.hr.analytics.salary.domain.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Value object representing salary trend analysis over time.
 * Immutable and thread-safe.
 */
public final class SalaryTrend {

    /**
     * Enumeration of possible trend directions.
     */
    public enum TrendDirection {
        UP("Increasing"),
        DOWN("Decreasing"),
        STABLE("Stable");

        private final String description;

        TrendDirection(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    /**
     * Represents a single data point in the trend.
     */
    public static final class TrendPoint {
        private final LocalDate date;
        private final BigDecimal value;
        private final int sampleSize;

        public TrendPoint(LocalDate date, BigDecimal value, int sampleSize) {
            this.date = date;
            this.value = value;
            this.sampleSize = sampleSize;
        }

        public LocalDate getDate() {
            return date;
        }

        public BigDecimal getValue() {
            return value;
        }

        public int getSampleSize() {
            return sampleSize;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;
            TrendPoint that = (TrendPoint) o;
            return sampleSize == that.sampleSize &&
                    Objects.equals(date, that.date) &&
                    Objects.equals(value, that.value);
        }

        @Override
        public int hashCode() {
            return Objects.hash(date, value, sampleSize);
        }

        @Override
        public String toString() {
            return "TrendPoint{" +
                    "date=" + date +
                    ", value=" + value +
                    ", sampleSize=" + sampleSize +
                    '}';
        }
    }

    private final String groupKey;
    private final TrendDirection direction;
    private final BigDecimal percentageChange;
    private final BigDecimal absoluteChange;
    private final BigDecimal periodStartValue;
    private final BigDecimal periodEndValue;
    private final LocalDate periodStart;
    private final LocalDate periodEnd;
    private final List<TrendPoint> dataPoints;
    private final BigDecimal volatilityIndex;

    private SalaryTrend(Builder builder) {
        this.groupKey = builder.groupKey;
        this.direction = builder.direction;
        this.percentageChange = builder.percentageChange;
        this.absoluteChange = builder.absoluteChange;
        this.periodStartValue = builder.periodStartValue;
        this.periodEndValue = builder.periodEndValue;
        this.periodStart = builder.periodStart;
        this.periodEnd = builder.periodEnd;
        this.dataPoints = Collections.unmodifiableList(new ArrayList<>(builder.dataPoints));
        this.volatilityIndex = builder.volatilityIndex;
    }

    /**
     * Determine trend direction from percentage change.
     * 
     * @param percentageChange The percentage change value
     * @param threshold The threshold for considering a change significant (default 5%)
     * @return The trend direction
     */
    public static TrendDirection determineDirection(BigDecimal percentageChange, BigDecimal threshold) {
        if (percentageChange == null) {
            return TrendDirection.STABLE;
        }

        int comparison = percentageChange.abs().compareTo(threshold);
        if (comparison <= 0) {
            return TrendDirection.STABLE;
        }

        return percentageChange.compareTo(BigDecimal.ZERO) > 0 
                ? TrendDirection.UP 
                : TrendDirection.DOWN;
    }

    /**
     * Determine trend direction with default 5% threshold.
     */
    public static TrendDirection determineDirection(BigDecimal percentageChange) {
        return determineDirection(percentageChange, new BigDecimal("5.0"));
    }

    /**
     * Calculate percentage change between two values.
     */
    public static BigDecimal calculatePercentageChange(BigDecimal startValue, BigDecimal endValue) {
        if (startValue == null || endValue == null) {
            return BigDecimal.ZERO;
        }
        if (startValue.compareTo(BigDecimal.ZERO) == 0) {
            return endValue.compareTo(BigDecimal.ZERO) == 0 
                    ? BigDecimal.ZERO 
                    : new BigDecimal("100");
        }

        return endValue.subtract(startValue)
                .divide(startValue, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Check if the change is significant (greater than 5%).
     */
    public boolean isSignificantChange() {
        return percentageChange != null && 
               percentageChange.abs().compareTo(new BigDecimal("5.0")) > 0;
    }

    /**
     * Check if trend has data points.
     */
    public boolean hasDataPoints() {
        return dataPoints != null && !dataPoints.isEmpty();
    }

    /**
     * Get the number of data points.
     */
    public int getDataPointCount() {
        return dataPoints != null ? dataPoints.size() : 0;
    }

    /**
     * Calculate average value across all data points.
     */
    public BigDecimal getAverageValue() {
        if (!hasDataPoints()) {
            return BigDecimal.ZERO;
        }

        return dataPoints.stream()
                .map(TrendPoint::getValue)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(dataPoints.size()), 2, RoundingMode.HALF_UP);
    }

    /**
     * Get formatted trend summary.
     */
    public String getSummary() {
        String changeDirection = switch (direction) {
            case UP -> "increased by";
            case DOWN -> "decreased by";
            case STABLE -> "remained stable with";
        };

        return String.format("Salary %s %.2f%% (from %s to %s) during %s to %s",
                changeDirection,
                percentageChange.abs(),
                periodStartValue,
                periodEndValue,
                periodStart,
                periodEnd
        );
    }

    // Getters

    public String getGroupKey() {
        return groupKey;
    }

    public TrendDirection getDirection() {
        return direction;
    }

    public BigDecimal getPercentageChange() {
        return percentageChange;
    }

    public BigDecimal getAbsoluteChange() {
        return absoluteChange;
    }

    public BigDecimal getPeriodStartValue() {
        return periodStartValue;
    }

    public BigDecimal getPeriodEndValue() {
        return periodEndValue;
    }

    public LocalDate getPeriodStart() {
        return periodStart;
    }

    public LocalDate getPeriodEnd() {
        return periodEnd;
    }

    public List<TrendPoint> getDataPoints() {
        return dataPoints;
    }

    public BigDecimal getVolatilityIndex() {
        return volatilityIndex;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        SalaryTrend that = (SalaryTrend) o;
        return Objects.equals(groupKey, that.groupKey) &&
                direction == that.direction &&
                Objects.equals(percentageChange, that.percentageChange) &&
                Objects.equals(absoluteChange, that.absoluteChange) &&
                Objects.equals(periodStartValue, that.periodStartValue) &&
                Objects.equals(periodEndValue, that.periodEndValue) &&
                Objects.equals(periodStart, that.periodStart) &&
                Objects.equals(periodEnd, that.periodEnd) &&
                Objects.equals(dataPoints, that.dataPoints) &&
                Objects.equals(volatilityIndex, that.volatilityIndex);
    }

    @Override
    public int hashCode() {
        return Objects.hash(groupKey, direction, percentageChange, absoluteChange,
                periodStartValue, periodEndValue, periodStart, periodEnd,
                dataPoints, volatilityIndex);
    }

    @Override
    public String toString() {
        return "SalaryTrend{" +
                "groupKey='" + groupKey + '\'' +
                ", direction=" + direction +
                ", percentageChange=" + percentageChange +
                ", absoluteChange=" + absoluteChange +
                ", periodStartValue=" + periodStartValue +
                ", periodEndValue=" + periodEndValue +
                ", periodStart=" + periodStart +
                ", periodEnd=" + periodEnd +
                ", dataPoints=" + dataPoints +
                ", volatilityIndex=" + volatilityIndex +
                '}';
    }

    /**
     * Builder for SalaryTrend.
     */
    public static final class Builder {
        private String groupKey;
        private TrendDirection direction = TrendDirection.STABLE;
        private BigDecimal percentageChange = BigDecimal.ZERO;
        private BigDecimal absoluteChange = BigDecimal.ZERO;
        private BigDecimal periodStartValue = BigDecimal.ZERO;
        private BigDecimal periodEndValue = BigDecimal.ZERO;
        private LocalDate periodStart;
        private LocalDate periodEnd;
        private List<TrendPoint> dataPoints = new ArrayList<>();
        private BigDecimal volatilityIndex = BigDecimal.ZERO;

        public Builder groupKey(String groupKey) {
            this.groupKey = groupKey;
            return this;
        }

        public Builder direction(TrendDirection direction) {
            this.direction = direction;
            return this;
        }

        public Builder percentageChange(BigDecimal percentageChange) {
            this.percentageChange = percentageChange;
            return this;
        }

        public Builder absoluteChange(BigDecimal absoluteChange) {
            this.absoluteChange = absoluteChange;
            return this;
        }

        public Builder periodStartValue(BigDecimal periodStartValue) {
            this.periodStartValue = periodStartValue;
            return this;
        }

        public Builder periodEndValue(BigDecimal periodEndValue) {
            this.periodEndValue = periodEndValue;
            return this;
        }

        public Builder periodStart(LocalDate periodStart) {
            this.periodStart = periodStart;
            return this;
        }

        public Builder periodEnd(LocalDate periodEnd) {
            this.periodEnd = periodEnd;
            return this;
        }

        public Builder dataPoints(List<TrendPoint> dataPoints) {
            this.dataPoints = dataPoints != null ? new ArrayList<>(dataPoints) : new ArrayList<>();
            return this;
        }

        public Builder addDataPoint(TrendPoint point) {
            this.dataPoints.add(point);
            return this;
        }

        public Builder volatilityIndex(BigDecimal volatilityIndex) {
            this.volatilityIndex = volatilityIndex;
            return this;
        }

        public SalaryTrend build() {
            // Auto-calculate direction if not set
            if (direction == TrendDirection.STABLE && percentageChange != null) {
                direction = determineDirection(percentageChange);
            }
            return new SalaryTrend(this);
        }
    }
}
