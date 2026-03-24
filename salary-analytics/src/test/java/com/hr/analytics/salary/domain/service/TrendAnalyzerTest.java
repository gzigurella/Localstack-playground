package com.hr.analytics.salary.domain.service;

import com.hr.analytics.salary.domain.model.SalaryStatistics;
import com.hr.analytics.salary.domain.model.SalaryTrend;
import com.hr.analytics.salary.domain.model.SalaryTrend.TrendDirection;
import com.hr.analytics.salary.domain.service.TrendAnalyzer.HistoricalStatistic;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Period;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("TrendAnalyzer Tests")
class TrendAnalyzerTest {

    private TrendAnalyzer analyzer;

    @BeforeEach
    void setUp() {
        analyzer = new TrendAnalyzer();
    }

    private SalaryStatistics createStats(double average) {
        return SalaryStatistics.from(
            java.util.List.of(BigDecimal.valueOf(average)),
            "test-group"
        );
    }

    private HistoricalStatistic createHistoricalStat(String date, double average) {
        return new HistoricalStatistic(
            LocalDate.parse(date),
            createStats(average)
        );
    }

    @Nested
    @DisplayName("analyzeTrend")
    class AnalyzeTrend {

        @Test
        @DisplayName("should return empty trend for null input")
        void shouldReturnEmptyTrendForNullInput() {
            SalaryTrend trend = analyzer.analyzeTrend(null, "Engineering", Period.ofYears(1));
            
            assertThat(trend).isNotNull();
            assertThat(trend.getDirection()).isEqualTo(TrendDirection.STABLE);
            assertThat(trend.getPercentageChange()).isEqualByComparingTo(BigDecimal.ZERO);
        }

        @Test
        @DisplayName("should return empty trend for insufficient data points")
        void shouldReturnEmptyTrendForInsufficientDataPoints() {
            List<HistoricalStatistic> stats = List.of(
                createHistoricalStat("2024-01-01", 100000)
            );
            
            SalaryTrend trend = analyzer.analyzeTrend(stats, "Engineering", Period.ofYears(1));
            
            assertThat(trend).isNotNull();
            assertThat(trend.getDirection()).isEqualTo(TrendDirection.STABLE);
        }

        @Test
        @DisplayName("should detect upward trend")
        void shouldDetectUpwardTrend() {
            List<HistoricalStatistic> stats = List.of(
                createHistoricalStat("2024-01-01", 100000),
                createHistoricalStat("2024-02-01", 105000),
                createHistoricalStat("2024-03-01", 110000)
            );
            
            SalaryTrend trend = analyzer.analyzeTrend(stats, "Engineering", Period.ofMonths(3));
            
            assertThat(trend.getDirection()).isEqualTo(TrendDirection.UP);
            assertThat(trend.getPercentageChange()).isGreaterThan(BigDecimal.ZERO);
        }

        @Test
        @DisplayName("should detect downward trend")
        void shouldDetectDownwardTrend() {
            List<HistoricalStatistic> stats = List.of(
                createHistoricalStat("2024-01-01", 110000),
                createHistoricalStat("2024-02-01", 105000),
                createHistoricalStat("2024-03-01", 100000)
            );
            
            SalaryTrend trend = analyzer.analyzeTrend(stats, "Engineering", Period.ofMonths(3));
            
            assertThat(trend.getDirection()).isEqualTo(TrendDirection.DOWN);
            assertThat(trend.getPercentageChange()).isLessThan(BigDecimal.ZERO);
        }

        @Test
        @DisplayName("should detect stable trend for small changes")
        void shouldDetectStableTrendForSmallChanges() {
            List<HistoricalStatistic> stats = List.of(
                createHistoricalStat("2024-01-01", 100000),
                createHistoricalStat("2024-02-01", 100500),
                createHistoricalStat("2024-03-01", 100200)
            );
            
            SalaryTrend trend = analyzer.analyzeTrend(stats, "Engineering", Period.ofMonths(3));
            
            assertThat(trend.getDirection()).isEqualTo(TrendDirection.STABLE);
        }

        @Test
        @DisplayName("should calculate correct data points")
        void shouldCalculateCorrectDataPoints() {
            List<HistoricalStatistic> stats = List.of(
                createHistoricalStat("2024-01-01", 100000),
                createHistoricalStat("2024-02-01", 105000),
                createHistoricalStat("2024-03-01", 110000)
            );
            
            SalaryTrend trend = analyzer.analyzeTrend(stats, "Engineering", Period.ofMonths(3));
            
            assertThat(trend.hasDataPoints()).isTrue();
            assertThat(trend.getDataPointCount()).isEqualTo(3);
        }

        @Test
        @DisplayName("should handle unsorted input by sorting by date")
        void shouldHandleUnsortedInput() {
            List<HistoricalStatistic> stats = Arrays.asList(
                createHistoricalStat("2024-03-01", 110000),
                createHistoricalStat("2024-01-01", 100000),
                createHistoricalStat("2024-02-01", 105000)
            );
            
            SalaryTrend trend = analyzer.analyzeTrend(stats, "Engineering", Period.ofMonths(3));
            
            assertThat(trend.getPeriodStart()).isEqualTo(LocalDate.parse("2024-01-01"));
            assertThat(trend.getPeriodEnd()).isEqualTo(LocalDate.parse("2024-03-01"));
            assertThat(trend.getPeriodStartValue()).isEqualByComparingTo("100000");
            assertThat(trend.getPeriodEndValue()).isEqualByComparingTo("110000");
        }
    }

    @Nested
    @DisplayName("analyzeMultipleTrends")
    class AnalyzeMultipleTrends {

        @Test
        @DisplayName("should return empty map for null input")
        void shouldReturnEmptyMapForNullInput() {
            Map<String, SalaryTrend> trends = analyzer.analyzeMultipleTrends(null, Period.ofYears(1));
            
            assertThat(trends).isEmpty();
        }

        @Test
        @DisplayName("should return empty map for empty input")
        void shouldReturnEmptyMapForEmptyInput() {
            Map<String, SalaryTrend> trends = analyzer.analyzeMultipleTrends(
                Collections.emptyMap(), 
                Period.ofYears(1)
            );
            
            assertThat(trends).isEmpty();
        }

        @Test
        @DisplayName("should analyze multiple groups")
        void shouldAnalyzeMultipleGroups() {
            Map<String, List<HistoricalStatistic>> groupStats = Map.of(
                "Engineering", List.of(
                    createHistoricalStat("2024-01-01", 100000),
                    createHistoricalStat("2024-02-01", 110000)
                ),
                "Marketing", List.of(
                    createHistoricalStat("2024-01-01", 80000),
                    createHistoricalStat("2024-02-01", 85000)
                )
            );
            
            Map<String, SalaryTrend> trends = analyzer.analyzeMultipleTrends(groupStats, Period.ofMonths(2));
            
            assertThat(trends).hasSize(2);
            assertThat(trends).containsKeys("Engineering", "Marketing");
        }
    }

    @Nested
    @DisplayName("isTrendAccelerating")
    class IsTrendAccelerating {

        @Test
        @DisplayName("should return false for trend with no data points")
        void shouldReturnFalseForNoDataPoints() {
            SalaryTrend trend = new SalaryTrend.Builder()
                .groupKey("Engineering")
                .direction(TrendDirection.UP)
                .build();
            
            assertThat(analyzer.isTrendAccelerating(trend)).isFalse();
        }

        @Test
        @DisplayName("should return false for trend with less than 3 data points")
        void shouldReturnFalseForInsufficientDataPoints() {
            List<HistoricalStatistic> stats = List.of(
                createHistoricalStat("2024-01-01", 100000),
                createHistoricalStat("2024-02-01", 105000)
            );
            
            SalaryTrend trend = analyzer.analyzeTrend(stats, "Engineering", Period.ofMonths(2));
            
            assertThat(analyzer.isTrendAccelerating(trend)).isFalse();
        }

        @Test
        @DisplayName("should detect accelerating upward trend")
        void shouldDetectAcceleratingUpwardTrend() {
            List<HistoricalStatistic> stats = List.of(
                createHistoricalStat("2024-01-01", 100000),
                createHistoricalStat("2024-02-01", 102000),
                createHistoricalStat("2024-03-01", 106000),
                createHistoricalStat("2024-04-01", 115000)
            );
            
            SalaryTrend trend = analyzer.analyzeTrend(stats, "Engineering", Period.ofMonths(4));
            
            assertThat(analyzer.isTrendAccelerating(trend)).isTrue();
        }

        @Test
        @DisplayName("should detect non-accelerating trend")
        void shouldDetectNonAcceleratingTrend() {
            List<HistoricalStatistic> stats = List.of(
                createHistoricalStat("2024-01-01", 100000),
                createHistoricalStat("2024-02-01", 105000),
                createHistoricalStat("2024-03-01", 103000),
                createHistoricalStat("2024-04-01", 106000)
            );
            
            SalaryTrend trend = analyzer.analyzeTrend(stats, "Engineering", Period.ofMonths(4));
            
            assertThat(analyzer.isTrendAccelerating(trend)).isFalse();
        }
    }

    @Nested
    @DisplayName("predictFutureSalary")
    class PredictFutureSalary {

        @Test
        @DisplayName("should return zero for trend with no data points")
        void shouldReturnZeroForNoDataPoints() {
            SalaryTrend trend = new SalaryTrend.Builder()
                .groupKey("Engineering")
                .direction(TrendDirection.UP)
                .build();
            
            assertThat(analyzer.predictFutureSalary(trend, 6)).isEqualByComparingTo(BigDecimal.ZERO);
        }

        @Test
        @DisplayName("should return zero for non-positive months")
        void shouldReturnZeroForNonPositiveMonths() {
            List<HistoricalStatistic> stats = List.of(
                createHistoricalStat("2024-01-01", 100000),
                createHistoricalStat("2024-02-01", 105000)
            );
            
            SalaryTrend trend = analyzer.analyzeTrend(stats, "Engineering", Period.ofMonths(2));
            
            assertThat(analyzer.predictFutureSalary(trend, 0)).isEqualByComparingTo(BigDecimal.ZERO);
            assertThat(analyzer.predictFutureSalary(trend, -6)).isEqualByComparingTo(BigDecimal.ZERO);
        }

        @Test
        @DisplayName("should predict future salary based on trend")
        void shouldPredictFutureSalaryBasedOnTrend() {
            List<HistoricalStatistic> stats = List.of(
                createHistoricalStat("2024-01-01", 100000),
                createHistoricalStat("2024-02-01", 105000)
            );
            
            SalaryTrend trend = analyzer.analyzeTrend(stats, "Engineering", Period.ofMonths(2));
            
            BigDecimal predicted = analyzer.predictFutureSalary(trend, 6);
            
            assertThat(predicted).isGreaterThan(trend.getPeriodEndValue());
        }
    }

    @Nested
    @DisplayName("calculateTrendStrength")
    class CalculateTrendStrength {

        @Test
        @DisplayName("should return zero for insufficient data")
        void shouldReturnZeroForInsufficientData() {
            SalaryTrend trend = new SalaryTrend.Builder()
                .groupKey("Engineering")
                .direction(TrendDirection.UP)
                .build();
            
            assertThat(analyzer.calculateTrendStrength(trend)).isEqualByComparingTo(BigDecimal.ZERO);
        }

        @Test
        @DisplayName("should calculate strength for consistent trend")
        void shouldCalculateStrengthForConsistentTrend() {
            List<HistoricalStatistic> stats = List.of(
                createHistoricalStat("2024-01-01", 100000),
                createHistoricalStat("2024-02-01", 105000),
                createHistoricalStat("2024-03-01", 110000),
                createHistoricalStat("2024-04-01", 115000)
            );
            
            SalaryTrend trend = analyzer.analyzeTrend(stats, "Engineering", Period.ofMonths(4));
            
            BigDecimal strength = analyzer.calculateTrendStrength(trend);
            
            assertThat(strength).isGreaterThanOrEqualTo(BigDecimal.ZERO);
            assertThat(strength).isLessThanOrEqualTo(BigDecimal.ONE);
        }
    }

    @Nested
    @DisplayName("compareTrends")
    class CompareTrends {

        @Test
        @DisplayName("should return 0 for both null trends")
        void shouldReturnZeroForBothNull() {
            assertThat(analyzer.compareTrends(null, null)).isEqualTo(0);
        }

        @Test
        @DisplayName("should return 1 for first null trend")
        void shouldReturnOneForFirstNull() {
            List<HistoricalStatistic> stats = List.of(
                createHistoricalStat("2024-01-01", 100000),
                createHistoricalStat("2024-02-01", 105000)
            );
            
            SalaryTrend trend = analyzer.analyzeTrend(stats, "Engineering", Period.ofMonths(2));
            
            assertThat(analyzer.compareTrends(null, trend)).isEqualTo(1);
        }

        @Test
        @DisplayName("should return -1 for second null trend")
        void shouldReturnMinusOneForSecondNull() {
            List<HistoricalStatistic> stats = List.of(
                createHistoricalStat("2024-01-01", 100000),
                createHistoricalStat("2024-02-01", 105000)
            );
            
            SalaryTrend trend = analyzer.analyzeTrend(stats, "Engineering", Period.ofMonths(2));
            
            assertThat(analyzer.compareTrends(trend, null)).isEqualTo(-1);
        }

        @Test
        @DisplayName("should compare trends by percentage change")
        void shouldCompareTrendsByPercentageChange() {
            List<HistoricalStatistic> higherStats = List.of(
                createHistoricalStat("2024-01-01", 100000),
                createHistoricalStat("2024-02-01", 120000)
            );
            
            List<HistoricalStatistic> lowerStats = List.of(
                createHistoricalStat("2024-01-01", 100000),
                createHistoricalStat("2024-02-01", 105000)
            );
            
            SalaryTrend higherTrend = analyzer.analyzeTrend(higherStats, "Engineering", Period.ofMonths(2));
            SalaryTrend lowerTrend = analyzer.analyzeTrend(lowerStats, "Marketing", Period.ofMonths(2));
            
            assertThat(analyzer.compareTrends(lowerTrend, higherTrend)).isGreaterThan(0);
        }
    }

    @Nested
    @DisplayName("findAnomalies")
    class FindAnomalies {

        @Test
        @DisplayName("should return empty list for insufficient data")
        void shouldReturnEmptyForInsufficientData() {
            SalaryTrend trend = new SalaryTrend.Builder()
                .groupKey("Engineering")
                .direction(TrendDirection.UP)
                .build();
            
            List<LocalDate> anomalies = analyzer.findAnomalies(trend, new BigDecimal("10"));
            
            assertThat(anomalies).isEmpty();
        }

        @Test
        @DisplayName("should find anomalies for data with significant deviations")
        void shouldFindAnomaliesForSignificantDeviations() {
            List<HistoricalStatistic> stats = List.of(
                createHistoricalStat("2024-01-01", 100000),
                createHistoricalStat("2024-02-01", 102000),
                createHistoricalStat("2024-03-01", 150000),
                createHistoricalStat("2024-04-01", 106000)
            );
            
            SalaryTrend trend = analyzer.analyzeTrend(stats, "Engineering", Period.ofMonths(4));
            
            List<LocalDate> anomalies = analyzer.findAnomalies(trend, new BigDecimal("5"));
            
            assertThat(anomalies).isNotEmpty();
        }

        @Test
        @DisplayName("should return empty list for data without anomalies")
        void shouldReturnEmptyForDataWithoutAnomalies() {
            List<HistoricalStatistic> stats = List.of(
                createHistoricalStat("2024-01-01", 100000),
                createHistoricalStat("2024-02-01", 102000),
                createHistoricalStat("2024-03-01", 104000),
                createHistoricalStat("2024-04-01", 106000)
            );
            
            SalaryTrend trend = analyzer.analyzeTrend(stats, "Engineering", Period.ofMonths(4));
            
            List<LocalDate> anomalies = analyzer.findAnomalies(trend, new BigDecimal("50"));
            
            assertThat(anomalies).isEmpty();
        }
    }

    @Nested
    @DisplayName("HistoricalStatistic Record")
    class HistoricalStatisticTest {

        @Test
        @DisplayName("should create valid record")
        void shouldCreateValidRecord() {
            LocalDate date = LocalDate.of(2024, 1, 1);
            SalaryStatistics stats = createStats(100000);
            
            HistoricalStatistic historical = new HistoricalStatistic(date, stats);
            
            assertThat(historical.date()).isEqualTo(date);
            assertThat(historical.statistics()).isEqualTo(stats);
        }

        @Test
        @DisplayName("should throw for null date")
        void shouldThrowForNullDate() {
            assertThatThrownBy(() -> new HistoricalStatistic(null, createStats(100000)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Date cannot be null");
        }

        @Test
        @DisplayName("should throw for null statistics")
        void shouldThrowForNullStatistics() {
            assertThatThrownBy(() -> new HistoricalStatistic(LocalDate.now(), null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Statistics cannot be null");
        }
    }
}
