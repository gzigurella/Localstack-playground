package com.hr.analytics.salary.infrastructure.rest.dto;

 
import com.hr.analytics.salary.domain.model.SalaryStatistics;
import com.hr.analytics.salary.domain.model.SalaryTrend.TrendPoint;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

/**
 * DTO for statistics response.
 */
public class StatisticsResponse {

    private BigDecimal average;
    private BigDecimal minimum;
    private BigDecimal maximum;
    private BigDecimal median;
    private BigDecimal p25;
    private BigDecimal p75;
    private BigDecimal p90;
    private int sampleSize;
    private String calculatedAt;
    private String groupKey;
    private String cachedAt;

    public StatisticsResponse() {
        // Default constructor
    }

    public static StatisticsResponse from(SalaryStatistics stats) {
        if (stats == null) {
            return new StatisticsResponse();
        }

        StatisticsResponse response = new StatisticsResponse();
        response.average = stats.getAverage();
        response.minimum = stats.getMinimum();
        response.maximum = stats.getMaximum();
        response.median = stats.getMedian();
        response.p25 = stats.getP25();
        response.p75 = stats.getP75();
        response.p90 = stats.getP90();
        response.sampleSize = stats.getSampleSize();
        response.calculatedAt = stats.getCalculatedAt() != null 
                ? stats.getCalculatedAt().toString() 
                : null;
        response.groupKey = stats.getGroupKey();
        return response;
    }

    public static StatisticsResponse empty() {
        StatisticsResponse response = new StatisticsResponse();
        response.average = BigDecimal.ZERO;
        response.minimum = BigDecimal.ZERO;
        response.maximum = BigDecimal.ZERO;
        response.median = BigDecimal.ZERO;
        response.p25 = BigDecimal.ZERO;
        response.p75 = BigDecimal.ZERO;
        response.p90 = BigDecimal.ZERO;
        response.sampleSize = 0;
        response.calculatedAt = Instant.now().toString();
        return response;
    }

    // Getters and Setters

    public BigDecimal getAverage() {
        return average;
    }

    public void setAverage(BigDecimal average) {
        this.average = average;
    }

    public BigDecimal getMinimum() {
        return minimum;
    }

    public void setMinimum(BigDecimal minimum) {
        this.minimum = minimum;
    }

    public BigDecimal getMaximum() {
        return maximum;
    }

    public void setMaximum(BigDecimal maximum) {
        this.maximum = maximum;
    }

    public BigDecimal getMedian() {
        return median;
    }

    public void setMedian(BigDecimal median) {
        this.median = median;
    }

    public BigDecimal getP25() {
        return p25;
    }

    public void setP25(BigDecimal p25) {
        this.p25 = p25;
    }

    public BigDecimal getP75() {
        return p75;
    }

    public void setP75(BigDecimal p75) {
        this.p75 = p75;
    }

    public BigDecimal getP90() {
        return p90;
    }

    public void setP90(BigDecimal p90) {
        this.p90 = p90;
    }

    public int getSampleSize() {
        return sampleSize;
    }

    public void setSampleSize(int sampleSize) {
        this.sampleSize = sampleSize;
    }

    public String getCalculatedAt() {
        return calculatedAt;
    }

    public void setCalculatedAt(String calculatedAt) {
        this.calculatedAt = calculatedAt;
    }

    public String getGroupKey() {
        return groupKey;
    }

    public void setGroupKey(String groupKey) {
        this.groupKey = groupKey;
    }

    public String getCachedAt() {
        return cachedAt;
    }

    public void setCachedAt(String cachedAt) {
        this.cachedAt = cachedAt;
    }
}
