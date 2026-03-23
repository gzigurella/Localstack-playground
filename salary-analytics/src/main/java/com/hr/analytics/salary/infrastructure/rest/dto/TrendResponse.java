package com.hr.analytics.salary.infrastructure.rest.dto;

 
import com.hr.analytics.salary.domain.model.SalaryTrend;
import com.hr.analytics.salary.domain.model.SalaryTrend.TrendPoint;
import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

/**
 * DTO for trend response.
 */
public class TrendResponse {

    private String groupKey;
    private String direction;
    private BigDecimal percentageChange;
    private BigDecimal absoluteChange;
    private BigDecimal periodStartValue;
    private BigDecimal periodEndValue;
    private String periodStart;
    private String periodEnd;
    private List<TrendPointDto> dataPoints;
    private BigDecimal volatilityIndex;
    private String summary;
    private boolean significantChange;

    public TrendResponse() {
        // Default constructor
    }

    public static TrendResponse from(SalaryTrend trend) {
        if (trend == null) {
            return new TrendResponse();
        }

        List<TrendPointDto> dataPoints = trend.getDataPoints().stream()
                .map(TrendPointDto::from)
                .collect(Collectors.toList());

        TrendResponse response = new TrendResponse();
        response.groupKey = trend.getGroupKey();
        response.direction = trend.getDirection().name();
        response.percentageChange = trend.getPercentageChange();
        response.absoluteChange = trend.getAbsoluteChange();
        response.periodStartValue = trend.getPeriodStartValue();
        response.periodEndValue = trend.getPeriodEndValue();
        response.periodStart = trend.getPeriodStart() != null 
                ? trend.getPeriodStart().toString() 
                : null;
        response.periodEnd = trend.getPeriodEnd() != null 
                ? trend.getPeriodEnd().toString() 
                : null;
        response.dataPoints = dataPoints;
        response.volatilityIndex = trend.getVolatilityIndex();
        response.summary = trend.getSummary();
        response.significantChange = trend.isSignificantChange();
        return response;
    }

    // Getters and Setters
    public String getGroupKey() {
        return groupKey;
    }

    public void setGroupKey(String groupKey) {
        this.groupKey = groupKey;
    }

    public String getDirection() {
        return direction;
    }

    public void setDirection(String direction) {
        this.direction = direction;
    }

    public BigDecimal getPercentageChange() {
        return percentageChange;
    }

    public void setPercentageChange(BigDecimal percentageChange) {
        this.percentageChange = percentageChange;
    }

    public BigDecimal getAbsoluteChange() {
        return absoluteChange;
    }

    public void setAbsoluteChange(BigDecimal absoluteChange) {
        this.absoluteChange = absoluteChange;
    }

    public BigDecimal getPeriodStartValue() {
        return periodStartValue;
    }

    public void setPeriodStartValue(BigDecimal periodStartValue) {
        this.periodStartValue = periodStartValue;
    }

    public BigDecimal getPeriodEndValue() {
        return periodEndValue;
    }

    public void setPeriodEndValue(BigDecimal periodEndValue) {
        this.periodEndValue = periodEndValue;
    }

    public String getPeriodStart() {
        return periodStart;
    }

    public void setPeriodStart(String periodStart) {
        this.periodStart = periodStart;
    }

    public String getPeriodEnd() {
        return periodEnd;
    }

    public void setPeriodEnd(String periodEnd) {
        this.periodEnd = periodEnd;
    }

    public List<TrendPointDto> getDataPoints() {
        return dataPoints;
    }

    public void setDataPoints(List<TrendPointDto> dataPoints) {
        this.dataPoints = dataPoints;
    }

    public BigDecimal getVolatilityIndex() {
        return volatilityIndex;
    }

    public void setVolatilityIndex(BigDecimal volatilityIndex) {
        this.volatilityIndex = volatilityIndex;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public boolean isSignificantChange() {
        return significantChange;
    }

    public void setSignificantChange(boolean significantChange) {
        this.significantChange = significantChange;
    }

    /**
     * DTO for trend data points.
     */
    public static class TrendPointDto {
        private String date;
        private BigDecimal value;
        private int sampleSize;

        public TrendPointDto() {
        }

        public static TrendPointDto from(TrendPoint point) {
            TrendPointDto dto = new TrendPointDto();
            dto.date = point.getDate() != null ? point.getDate().toString() : null;
            dto.value = point.getValue();
            dto.sampleSize = point.getSampleSize();
            return dto;
        }

        public String getDate() {
            return date;
        }

        public void setDate(String date) {
            this.date = date;
        }

        public BigDecimal getValue() {
            return value;
        }

        public void setValue(BigDecimal value) {
            this.value = value;
        }

        public int getSampleSize() {
            return sampleSize;
        }

        public void setSampleSize(int sampleSize) {
            this.sampleSize = sampleSize;
        }
    }
}
