package com.hr.analytics.salary.domain.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Value object representing calculated salary statistics.
 * Immutable and thread-safe.
 */
public final class SalaryStatistics {

    private final BigDecimal average;
    private final BigDecimal minimum;
    private final BigDecimal maximum;
    private final BigDecimal median;
    private final BigDecimal p25;
    private final BigDecimal p75;
    private final BigDecimal p90;
    private final int sampleSize;
    private final Instant calculatedAt;
    private final String groupKey; // department, location, or industry identifier

    private SalaryStatistics(Builder builder) {
        this.average = builder.average;
        this.minimum = builder.minimum;
        this.maximum = builder.maximum;
        this.median = builder.median;
        this.p25 = builder.p25;
        this.p75 = builder.p75;
        this.p90 = builder.p90;
        this.sampleSize = builder.sampleSize;
        this.calculatedAt = builder.calculatedAt != null ? builder.calculatedAt : Instant.now();
        this.groupKey = builder.groupKey;
    }

    /**
     * Calculate statistics from a list of salaries.
     * 
     * @param salaries List of salary values
     * @param groupKey Optional group identifier (department, location, etc.)
     * @return Calculated statistics
     */
    public static SalaryStatistics from(List<BigDecimal> salaries, String groupKey) {
        if (salaries == null || salaries.isEmpty()) {
            return empty(groupKey);
        }

        List<BigDecimal> sorted = new ArrayList<>(salaries);
        Collections.sort(sorted);

        BigDecimal sum = sorted.stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal average = sum.divide(
                BigDecimal.valueOf(sorted.size()),
                2,
                RoundingMode.HALF_UP
        );

        BigDecimal minimum = sorted.get(0);
        BigDecimal maximum = sorted.get(sorted.size() - 1);
        BigDecimal median = calculatePercentile(sorted, 50);
        BigDecimal p25 = calculatePercentile(sorted, 25);
        BigDecimal p75 = calculatePercentile(sorted, 75);
        BigDecimal p90 = calculatePercentile(sorted, 90);

        return new Builder()
                .average(average)
                .minimum(minimum)
                .maximum(maximum)
                .median(median)
                .p25(p25)
                .p75(p75)
                .p90(p90)
                .sampleSize(sorted.size())
                .groupKey(groupKey)
                .build();
    }

    /**
     * Create empty statistics with zero values.
     */
    public static SalaryStatistics empty(String groupKey) {
        return new Builder()
                .average(BigDecimal.ZERO)
                .minimum(BigDecimal.ZERO)
                .maximum(BigDecimal.ZERO)
                .median(BigDecimal.ZERO)
                .p25(BigDecimal.ZERO)
                .p75(BigDecimal.ZERO)
                .p90(BigDecimal.ZERO)
                .sampleSize(0)
                .groupKey(groupKey)
                .build();
    }

    /**
     * Create empty statistics without group key.
     */
    public static SalaryStatistics empty() {
        return empty(null);
    }

    /**
     * Calculate percentile value from sorted list.
     */
    private static BigDecimal calculatePercentile(List<BigDecimal> sorted, double percentile) {
        if (sorted.isEmpty()) {
            return BigDecimal.ZERO;
        }

        if (sorted.size() == 1) {
            return sorted.get(0);
        }

        // Linear interpolation method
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
                .setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Check if statistics are empty (no samples).
     */
    public boolean isEmpty() {
        return sampleSize == 0;
    }

    /**
     * Calculate salary range (max - min).
     */
    public BigDecimal getRange() {
        if (isEmpty()) {
            return BigDecimal.ZERO;
        }
        return maximum.subtract(minimum);
    }

    /**
     * Calculate interquartile range (P75 - P25).
     */
    public BigDecimal getInterquartileRange() {
        if (isEmpty()) {
            return BigDecimal.ZERO;
        }
        return p75.subtract(p25);
    }

    /**
     * Calculate coefficient of variation (standard deviation / mean).
     * Approximation using range-based estimate.
     */
    public BigDecimal getCoefficientOfVariation() {
        if (isEmpty() || average.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        // Approximate CV using IQR
        return getInterquartileRange()
                .divide(average, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100));
    }

    // Getters

    public BigDecimal getAverage() {
        return average;
    }

    public BigDecimal getMinimum() {
        return minimum;
    }

    public BigDecimal getMaximum() {
        return maximum;
    }

    public BigDecimal getMedian() {
        return median;
    }

    public BigDecimal getP25() {
        return p25;
    }

    public BigDecimal getP75() {
        return p75;
    }

    public BigDecimal getP90() {
        return p90;
    }

    public int getSampleSize() {
        return sampleSize;
    }

    public Instant getCalculatedAt() {
        return calculatedAt;
    }

    public String getGroupKey() {
        return groupKey;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        SalaryStatistics that = (SalaryStatistics) o;
        return sampleSize == that.sampleSize &&
                Objects.equals(average, that.average) &&
                Objects.equals(minimum, that.minimum) &&
                Objects.equals(maximum, that.maximum) &&
                Objects.equals(median, that.median) &&
                Objects.equals(p25, that.p25) &&
                Objects.equals(p75, that.p75) &&
                Objects.equals(p90, that.p90) &&
                Objects.equals(groupKey, that.groupKey);
    }

    @Override
    public int hashCode() {
        return Objects.hash(average, minimum, maximum, median, p25, p75, p90, sampleSize, groupKey);
    }

    @Override
    public String toString() {
        return "SalaryStatistics{" +
                "average=" + average +
                ", minimum=" + minimum +
                ", maximum=" + maximum +
                ", median=" + median +
                ", p25=" + p25 +
                ", p75=" + p75 +
                ", p90=" + p90 +
                ", sampleSize=" + sampleSize +
                ", groupKey='" + groupKey + '\'' +
                ", calculatedAt=" + calculatedAt +
                '}';
    }

    /**
     * Builder for SalaryStatistics.
     */
    public static final class Builder {
        private BigDecimal average;
        private BigDecimal minimum;
        private BigDecimal maximum;
        private BigDecimal median;
        private BigDecimal p25;
        private BigDecimal p75;
        private BigDecimal p90;
        private int sampleSize;
        private Instant calculatedAt;
        private String groupKey;

        public Builder average(BigDecimal average) {
            this.average = average;
            return this;
        }

        public Builder minimum(BigDecimal minimum) {
            this.minimum = minimum;
            return this;
        }

        public Builder maximum(BigDecimal maximum) {
            this.maximum = maximum;
            return this;
        }

        public Builder median(BigDecimal median) {
            this.median = median;
            return this;
        }

        public Builder p25(BigDecimal p25) {
            this.p25 = p25;
            return this;
        }

        public Builder p75(BigDecimal p75) {
            this.p75 = p75;
            return this;
        }

        public Builder p90(BigDecimal p90) {
            this.p90 = p90;
            return this;
        }

        public Builder sampleSize(int sampleSize) {
            this.sampleSize = sampleSize;
            return this;
        }

        public Builder calculatedAt(Instant calculatedAt) {
            this.calculatedAt = calculatedAt;
            return this;
        }

        public Builder groupKey(String groupKey) {
            this.groupKey = groupKey;
            return this;
        }

        public SalaryStatistics build() {
            return new SalaryStatistics(this);
        }
    }
}
