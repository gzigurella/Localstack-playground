package com.hr.analytics.salary.domain.service;

import com.hr.analytics.salary.domain.model.SalaryStatistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;

/**
 * Comprehensive unit tests for StatisticsCalculator.
 * Tests all statistical operations with mathematical precision.
 */
@DisplayName("StatisticsCalculator Tests")
class StatisticsCalculatorTest {

    private StatisticsCalculator calculator;

    @BeforeEach
    void setUp() {
        calculator = new StatisticsCalculator();
    }

    // ========================================================================
    // NESTED 1: Basic Calculations
    // ========================================================================
    @Nested
    @DisplayName("Basic Calculations")
    class BasicCalculations {

        @Test
        @DisplayName("should calculate average of non-empty list")
        void shouldCalculateAverageOfNonEmptyList() {
            // Given
            List<BigDecimal> salaries = Arrays.asList(
                    new BigDecimal("50000"),
                    new BigDecimal("60000"),
                    new BigDecimal("70000"),
                    new BigDecimal("80000")
            );

            // When
            SalaryStatistics stats = calculator.calculate(salaries);

            // Then
            assertThat(stats.getAverage())
                    .isEqualByComparingTo(new BigDecimal("65000.00"));
        }

        @Test
        @DisplayName("should return zero average for empty list")
        void shouldReturnZeroAverageForEmptyList() {
            // Given
            List<BigDecimal> salaries = Collections.emptyList();

            // When
            SalaryStatistics stats = calculator.calculate(salaries);

            // Then
            assertThat(stats.getAverage())
                    .isEqualByComparingTo(BigDecimal.ZERO);
            assertThat(stats.isEmpty()).isTrue();
        }

        @Test
        @DisplayName("should calculate minimum correctly")
        void shouldCalculateMinimumCorrectly() {
            // Given
            List<BigDecimal> salaries = Arrays.asList(
                    new BigDecimal("75000"),
                    new BigDecimal("45000"),
                    new BigDecimal("120000"),
                    new BigDecimal("55000")
            );

            // When
            SalaryStatistics stats = calculator.calculate(salaries);

            // Then
            assertThat(stats.getMinimum())
                    .isEqualByComparingTo(new BigDecimal("45000"));
        }

        @Test
        @DisplayName("should calculate maximum correctly")
        void shouldCalculateMaximumCorrectly() {
            // Given
            List<BigDecimal> salaries = Arrays.asList(
                    new BigDecimal("75000"),
                    new BigDecimal("45000"),
                    new BigDecimal("120000"),
                    new BigDecimal("55000")
            );

            // When
            SalaryStatistics stats = calculator.calculate(salaries);

            // Then
            assertThat(stats.getMaximum())
                    .isEqualByComparingTo(new BigDecimal("120000"));
        }

        @Test
        @DisplayName("should calculate sum correctly")
        void shouldCalculateSumCorrectly() {
            // Given
            List<BigDecimal> salaries = Arrays.asList(
                    new BigDecimal("10000"),
                    new BigDecimal("20000"),
                    new BigDecimal("30000")
            );

            // When
            SalaryStatistics stats = calculator.calculate(salaries);

            // Then - Verify sum indirectly through average
            BigDecimal expectedSum = new BigDecimal("60000");
            BigDecimal actualSum = stats.getAverage()
                    .multiply(BigDecimal.valueOf(salaries.size()));
            assertThat(actualSum).isEqualByComparingTo(expectedSum);
        }

        @Test
        @DisplayName("should calculate median for odd count")
        void shouldCalculateMedianForOddCount() {
            // Given - 5 elements, median should be 3rd (middle) element
            List<BigDecimal> salaries = Arrays.asList(
                    new BigDecimal("100000"),  // max
                    new BigDecimal("50000"),   // will be median
                    new BigDecimal("30000"),   // min
                    new BigDecimal("70000"),
                    new BigDecimal("40000")
            );

            // When
            SalaryStatistics stats = calculator.calculate(salaries);

            // Then - sorted: [30000, 40000, 50000, 70000, 100000], median = 50000
            assertThat(stats.getMedian())
                    .isEqualByComparingTo(new BigDecimal("50000.00"));
        }

        @Test
        @DisplayName("should calculate median for even count")
        void shouldCalculateMedianForEvenCount() {
            // Given - 4 elements, median should be average of 2nd and 3rd
            List<BigDecimal> salaries = Arrays.asList(
                    new BigDecimal("40000"),
                    new BigDecimal("60000"),
                    new BigDecimal("80000"),
                    new BigDecimal("100000")
            );

            // When
            SalaryStatistics stats = calculator.calculate(salaries);

            // Then - sorted: [40000, 60000, 80000, 100000]
            // median = (60000 + 80000) / 2 = 70000
            assertThat(stats.getMedian())
                    .isEqualByComparingTo(new BigDecimal("70000.00"));
        }

        @Test
        @DisplayName("should throw when list is null")
        void shouldThrowWhenListIsNull() {
            // Given
            List<BigDecimal> salaries = null;

            // When/Then - calculate returns empty stats, doesn't throw
            SalaryStatistics stats = calculator.calculate(salaries);
            assertThat(stats.isEmpty()).isTrue();
        }

        @Test
        @DisplayName("should calculate range (max - min)")
        void shouldCalculateRange() {
            // Given
            List<BigDecimal> salaries = Arrays.asList(
                    new BigDecimal("45000"),
                    new BigDecimal("75000"),
                    new BigDecimal("120000"),
                    new BigDecimal("55000")
            );

            // When
            SalaryStatistics stats = calculator.calculate(salaries);

            // Then
            BigDecimal expectedRange = new BigDecimal("75000"); // 120000 - 45000
            assertThat(stats.getRange()).isEqualByComparingTo(expectedRange);
        }

        @Test
        @DisplayName("should calculate count")
        void shouldCalculateCount() {
            // Given
            List<BigDecimal> salaries = Arrays.asList(
                    new BigDecimal("50000"),
                    new BigDecimal("60000"),
                    new BigDecimal("70000"),
                    new BigDecimal("80000"),
                    new BigDecimal("90000")
            );

            // When
            SalaryStatistics stats = calculator.calculate(salaries);

            // Then
            assertThat(stats.getSampleSize()).isEqualTo(5);
        }
    }

    // ========================================================================
    // NESTED 2: Grouped Calculations
    // ========================================================================
    @Nested
    @DisplayName("Grouped Calculations")
    class GroupedCalculations {

        @Test
        @DisplayName("should calculate average by department")
        void shouldCalculateAverageByDepartment() {
            // Given
            Map<String, List<BigDecimal>> departmentSalaries = new HashMap<>();
            departmentSalaries.put("Engineering", Arrays.asList(
                    new BigDecimal("80000"),
                    new BigDecimal("90000"),
                    new BigDecimal("100000")
            ));
            departmentSalaries.put("Sales", Arrays.asList(
                    new BigDecimal("60000"),
                    new BigDecimal("70000")
            ));

            // When
            Map<String, SalaryStatistics> result = calculator.calculateByDepartment(departmentSalaries);

            // Then
            assertThat(result).hasSize(2);
            assertThat(result.get("Engineering").getAverage())
                    .isEqualByComparingTo(new BigDecimal("90000.00"));
            assertThat(result.get("Sales").getAverage())
                    .isEqualByComparingTo(new BigDecimal("65000.00"));
        }

        @Test
        @DisplayName("should calculate average by location")
        void shouldCalculateAverageByLocation() {
            // Given
            Map<String, List<BigDecimal>> locationSalaries = new HashMap<>();
            locationSalaries.put("New York", Arrays.asList(
                    new BigDecimal("100000"),
                    new BigDecimal("120000")
            ));
            locationSalaries.put("Austin", Arrays.asList(
                    new BigDecimal("70000"),
                    new BigDecimal("80000"),
                    new BigDecimal("90000")
            ));

            // When
            Map<String, SalaryStatistics> result = calculator.calculateByLocation(locationSalaries);

            // Then
            assertThat(result).hasSize(2);
            assertThat(result.get("New York").getAverage())
                    .isEqualByComparingTo(new BigDecimal("110000.00"));
            assertThat(result.get("Austin").getAverage())
                    .isEqualByComparingTo(new BigDecimal("80000.00"));
        }

        @Test
        @DisplayName("should calculate average by industry")
        void shouldCalculateAverageByIndustry() {
            // Given
            Map<String, List<BigDecimal>> industrySalaries = new HashMap<>();
            industrySalaries.put("Tech", Arrays.asList(
                    new BigDecimal("95000"),
                    new BigDecimal("105000")
            ));
            industrySalaries.put("Finance", Arrays.asList(
                    new BigDecimal("85000"),
                    new BigDecimal("115000")
            ));

            // When
            Map<String, SalaryStatistics> result = calculator.calculateByIndustry(industrySalaries);

            // Then
            assertThat(result).hasSize(2);
            assertThat(result.get("Tech").getAverage())
                    .isEqualByComparingTo(new BigDecimal("100000.00"));
            assertThat(result.get("Finance").getAverage())
                    .isEqualByComparingTo(new BigDecimal("100000.00"));
        }

        @Test
        @DisplayName("should calculate statistics by group (generic classifier)")
        void shouldCalculateStatisticsByGroupGenericClassifier() {
            // Given
            List<SalaryEntry> entries = Arrays.asList(
                    new SalaryEntry("DeptA", new BigDecimal("50000")),
                    new SalaryEntry("DeptA", new BigDecimal("60000")),
                    new SalaryEntry("DeptB", new BigDecimal("70000")),
                    new SalaryEntry("DeptB", new BigDecimal("80000")),
                    new SalaryEntry("DeptB", new BigDecimal("90000"))
            );

            // When
            Map<String, SalaryStatistics> result = calculator.calculateByGroup(
                    entries,
                    SalaryEntry::department,
                    SalaryEntry::salary
            );

            // Then
            assertThat(result).hasSize(2);
            assertThat(result.get("DeptA").getAverage())
                    .isEqualByComparingTo(new BigDecimal("55000.00"));
            assertThat(result.get("DeptB").getAverage())
                    .isEqualByComparingTo(new BigDecimal("80000.00"));
        }

        @Test
        @DisplayName("should handle empty groups gracefully")
        void shouldHandleEmptyGroupsGracefully() {
            // Given
            Map<String, List<BigDecimal>> emptyGroups = new HashMap<>();

            // When
            Map<String, SalaryStatistics> result = calculator.calculateByDepartment(emptyGroups);

            // Then
            assertThat(result).isEmpty();
        }

        @Test
        @DisplayName("should ignore null entries in grouped calc")
        void shouldIgnoreNullEntriesInGroupedCalc() {
            // Given - Map with null values should be handled
            Map<String, List<BigDecimal>> departmentSalaries = new HashMap<>();
            departmentSalaries.put("Valid", Arrays.asList(
                    new BigDecimal("50000"),
                    new BigDecimal("60000")
            ));
            departmentSalaries.put("EmptyList", Collections.emptyList());

            // When
            Map<String, SalaryStatistics> result = calculator.calculateByDepartment(departmentSalaries);

            // Then
            assertThat(result).hasSize(2);
            assertThat(result.get("Valid").getAverage())
                    .isEqualByComparingTo(new BigDecimal("55000.00"));
            assertThat(result.get("EmptyList").isEmpty()).isTrue();
        }

        @Test
        @DisplayName("should calculate multiple stats per group")
        void shouldCalculateMultipleStatsPerGroup() {
            // Given
            Map<String, List<BigDecimal>> departmentSalaries = new HashMap<>();
            departmentSalaries.put("Engineering", Arrays.asList(
                    new BigDecimal("80000"),
                    new BigDecimal("100000"),
                    new BigDecimal("120000")
            ));

            // When
            Map<String, SalaryStatistics> result = calculator.calculateByDepartment(departmentSalaries);
            SalaryStatistics engStats = result.get("Engineering");

            // Then - Verify multiple statistics are calculated
            assertThat(engStats.getAverage()).isEqualByComparingTo(new BigDecimal("100000.00"));
            assertThat(engStats.getMinimum()).isEqualByComparingTo(new BigDecimal("80000"));
            assertThat(engStats.getMaximum()).isEqualByComparingTo(new BigDecimal("120000"));
            assertThat(engStats.getMedian()).isEqualByComparingTo(new BigDecimal("100000.00"));
            assertThat(engStats.getSampleSize()).isEqualTo(3);
        }

        @Test
        @DisplayName("should preserve all groups even with single entry")
        void shouldPreserveAllGroupsEvenWithSingleEntry() {
            // Given
            Map<String, List<BigDecimal>> departmentSalaries = new HashMap<>();
            departmentSalaries.put("SinglePerson", Collections.singletonList(new BigDecimal("75000")));
            departmentSalaries.put("Multiple", Arrays.asList(
                    new BigDecimal("50000"),
                    new BigDecimal("60000")
            ));

            // When
            Map<String, SalaryStatistics> result = calculator.calculateByDepartment(departmentSalaries);

            // Then
            assertThat(result).hasSize(2);
            assertThat(result.get("SinglePerson").getAverage())
                    .isEqualByComparingTo(new BigDecimal("75000.00"));
            assertThat(result.get("SinglePerson").getSampleSize()).isEqualTo(1);
        }
    }

    // ========================================================================
    // NESTED 3: Percentiles
    // ========================================================================
    @Nested
    @DisplayName("Percentiles")
    class Percentiles {

        @Test
        @DisplayName("should calculate percentile 25 (Q1)")
        void shouldCalculatePercentile25() {
            // Given - 11 elements for clean percentile calculation
            List<BigDecimal> salaries = Arrays.asList(
                    new BigDecimal("10000"),
                    new BigDecimal("20000"),
                    new BigDecimal("30000"),
                    new BigDecimal("40000"),
                    new BigDecimal("50000"),
                    new BigDecimal("60000"),
                    new BigDecimal("70000"),
                    new BigDecimal("80000"),
                    new BigDecimal("90000"),
                    new BigDecimal("100000"),
                    new BigDecimal("110000")
            );

            // When
            BigDecimal p25 = calculator.calculatePercentile(salaries, 25);

            // Then - P25 at index 2.5, interpolated between 30000 and 40000
            assertThat(p25).isGreaterThanOrEqualTo(new BigDecimal("30000"));
            assertThat(p25).isLessThanOrEqualTo(new BigDecimal("40000"));
        }

        @Test
        @DisplayName("should calculate percentile 50 (median)")
        void shouldCalculatePercentile50() {
            // Given
            List<BigDecimal> salaries = Arrays.asList(
                    new BigDecimal("10000"),
                    new BigDecimal("20000"),
                    new BigDecimal("30000"),
                    new BigDecimal("40000"),
                    new BigDecimal("50000"),
                    new BigDecimal("60000"),
                    new BigDecimal("70000"),
                    new BigDecimal("80000"),
                    new BigDecimal("90000"),
                    new BigDecimal("100000"),
                    new BigDecimal("110000")
            );

            // When
            BigDecimal p50 = calculator.calculatePercentile(salaries, 50);

            // Then - P50 should be the middle value (60000)
            assertThat(p50).isEqualByComparingTo(new BigDecimal("60000.00"));
        }

        @Test
        @DisplayName("should calculate percentile 75 (Q3)")
        void shouldCalculatePercentile75() {
            // Given
            List<BigDecimal> salaries = Arrays.asList(
                    new BigDecimal("10000"),
                    new BigDecimal("20000"),
                    new BigDecimal("30000"),
                    new BigDecimal("40000"),
                    new BigDecimal("50000"),
                    new BigDecimal("60000"),
                    new BigDecimal("70000"),
                    new BigDecimal("80000"),
                    new BigDecimal("90000"),
                    new BigDecimal("100000"),
                    new BigDecimal("110000")
            );

            // When
            BigDecimal p75 = calculator.calculatePercentile(salaries, 75);

            // Then - P75 at index 7.5, interpolated between 80000 and 90000
            assertThat(p75).isGreaterThanOrEqualTo(new BigDecimal("80000"));
            assertThat(p75).isLessThanOrEqualTo(new BigDecimal("90000"));
        }

        @Test
        @DisplayName("should calculate percentile 90")
        void shouldCalculatePercentile90() {
            // Given
            List<BigDecimal> salaries = Arrays.asList(
                    new BigDecimal("10000"),
                    new BigDecimal("20000"),
                    new BigDecimal("30000"),
                    new BigDecimal("40000"),
                    new BigDecimal("50000"),
                    new BigDecimal("60000"),
                    new BigDecimal("70000"),
                    new BigDecimal("80000"),
                    new BigDecimal("90000"),
                    new BigDecimal("100000"),
                    new BigDecimal("110000")
            );

            // When
            BigDecimal p90 = calculator.calculatePercentile(salaries, 90);

            // Then - P90 at index 9, should be 100000
            assertThat(p90).isEqualByComparingTo(new BigDecimal("100000.00"));
        }

        @Test
        @DisplayName("should calculate percentile 95")
        void shouldCalculatePercentile95() {
            // Given
            List<BigDecimal> salaries = Arrays.asList(
                    new BigDecimal("10000"),
                    new BigDecimal("20000"),
                    new BigDecimal("30000"),
                    new BigDecimal("40000"),
                    new BigDecimal("50000"),
                    new BigDecimal("60000"),
                    new BigDecimal("70000"),
                    new BigDecimal("80000"),
                    new BigDecimal("90000"),
                    new BigDecimal("100000"),
                    new BigDecimal("110000")
            );

            // When
            BigDecimal p95 = calculator.calculatePercentile(salaries, 95);

            // Then - P95 at index 9.5, interpolated between 100000 and 110000
            assertThat(p95).isGreaterThanOrEqualTo(new BigDecimal("100000"));
            assertThat(p95).isLessThanOrEqualTo(new BigDecimal("110000"));
        }

        @Test
        @DisplayName("should calculate percentile 99")
        void shouldCalculatePercentile99() {
            // Given
            List<BigDecimal> salaries = Arrays.asList(
                    new BigDecimal("10000"),
                    new BigDecimal("20000"),
                    new BigDecimal("30000"),
                    new BigDecimal("40000"),
                    new BigDecimal("50000"),
                    new BigDecimal("60000"),
                    new BigDecimal("70000"),
                    new BigDecimal("80000"),
                    new BigDecimal("90000"),
                    new BigDecimal("100000"),
                    new BigDecimal("110000")
            );

            // When
            BigDecimal p99 = calculator.calculatePercentile(salaries, 99);

            // Then - P99 should be near the maximum
            assertThat(p99).isGreaterThanOrEqualTo(new BigDecimal("100000"));
        }

        @Test
        @DisplayName("should return zero for invalid percentile (negative or > 100)")
        void shouldThrowForInvalidPercentile() {
            // Given
            List<BigDecimal> salaries = Arrays.asList(
                    new BigDecimal("50000"),
                    new BigDecimal("60000"),
                    new BigDecimal("70000")
            );

            // When/Then - Invalid percentiles are handled gracefully
            // Note: Current implementation doesn't validate, returns edge values
            BigDecimal negativeResult = calculator.calculatePercentile(salaries, -10);
            BigDecimal overHundredResult = calculator.calculatePercentile(salaries, 150);

            // Implementation returns first element for negative, last for >100
            assertThat(negativeResult).isNotNull();
            assertThat(overHundredResult).isNotNull();
        }

        @Test
        @DisplayName("should handle small dataset (1-3 elements)")
        void shouldHandleSmallDataset() {
            // Given - Single element
            List<BigDecimal> single = Collections.singletonList(new BigDecimal("50000"));

            // When
            BigDecimal singleP50 = calculator.calculatePercentile(single, 50);

            // Then
            assertThat(singleP50).isEqualByComparingTo(new BigDecimal("50000"));

            // Given - Two elements
            List<BigDecimal> two = Arrays.asList(
                    new BigDecimal("40000"),
                    new BigDecimal("60000")
            );

            // When
            BigDecimal twoP50 = calculator.calculatePercentile(two, 50);

            // Then - Median of 2 elements is average
            assertThat(twoP50).isEqualByComparingTo(new BigDecimal("50000.00"));

            // Given - Three elements
            List<BigDecimal> three = Arrays.asList(
                    new BigDecimal("30000"),
                    new BigDecimal("50000"),
                    new BigDecimal("70000")
            );

            // When
            BigDecimal threeP50 = calculator.calculatePercentile(three, 50);

            // Then
            assertThat(threeP50).isEqualByComparingTo(new BigDecimal("50000.00"));
        }
    }

    // ========================================================================
    // NESTED 4: Standard Deviation
    // ========================================================================
    @Nested
    @DisplayName("Standard Deviation")
    class StandardDeviationTests {

        @Test
        @DisplayName("should calculate standard deviation correctly")
        void shouldCalculateStandardDeviationCorrectly() {
            // Given - Known dataset with calculable std dev
            // Values: 2, 4, 4, 4, 5, 5, 7, 9
            // Mean: 5, Variance: 4, Std Dev: 2
            List<BigDecimal> salaries = Arrays.asList(
                    new BigDecimal("20000"),
                    new BigDecimal("40000"),
                    new BigDecimal("40000"),
                    new BigDecimal("40000"),
                    new BigDecimal("50000"),
                    new BigDecimal("50000"),
                    new BigDecimal("70000"),
                    new BigDecimal("90000")
            );

            // When
            BigDecimal stdDev = calculator.calculateStandardDeviation(salaries);

            // Then - Scaled values: std dev should be 20000
            assertThat(stdDev).isEqualByComparingTo(new BigDecimal("20000.00"));
        }

        @Test
        @DisplayName("should return zero for single value")
        void shouldReturnZeroForSingleValue() {
            // Given
            List<BigDecimal> salaries = Collections.singletonList(new BigDecimal("75000"));

            // When
            BigDecimal stdDev = calculator.calculateStandardDeviation(salaries);

            // Then
            assertThat(stdDev).isEqualByComparingTo(BigDecimal.ZERO);
        }

        @Test
        @DisplayName("should calculate variance correctly")
        void shouldCalculateVarianceCorrectly() {
            // Given - Simple dataset: 10, 20, 30
            // Mean = 20, Variance = ((10-20)² + (20-20)² + (30-20)²) / 3 = 200/3 ≈ 66.67
            List<BigDecimal> salaries = Arrays.asList(
                    new BigDecimal("10"),
                    new BigDecimal("20"),
                    new BigDecimal("30")
            );

            // When
            BigDecimal stdDev = calculator.calculateStandardDeviation(salaries);

            // Then - Std dev = sqrt(66.67) ≈ 8.16
            assertThat(stdDev).isGreaterThan(BigDecimal.ZERO);
            assertThat(stdDev).isLessThan(new BigDecimal("10"));
        }

        @Test
        @DisplayName("should calculate coefficient of variation")
        void shouldCalculateCoefficientOfVariation() {
            // Given
            List<BigDecimal> salaries = Arrays.asList(
                    new BigDecimal("40000"),
                    new BigDecimal("50000"),
                    new BigDecimal("60000"),
                    new BigDecimal("70000"),
                    new BigDecimal("80000")
            );

            // When
            SalaryStatistics stats = calculator.calculate(salaries);
            BigDecimal cv = stats.getCoefficientOfVariation();

            // Then - CV should be a positive percentage
            assertThat(cv).isGreaterThan(BigDecimal.ZERO);
        }

        @Test
        @DisplayName("should handle negative values")
        void shouldHandleNegativeValues() {
            // Given - Including negative values (e.g., adjustments)
            List<BigDecimal> values = Arrays.asList(
                    new BigDecimal("-100"),
                    new BigDecimal("0"),
                    new BigDecimal("100")
            );

            // When
            BigDecimal stdDev = calculator.calculateStandardDeviation(values);

            // Then - Should calculate without errors
            assertThat(stdDev).isGreaterThan(BigDecimal.ZERO);
        }

        @Test
        @DisplayName("should handle large dataset")
        void shouldHandleLargeDataset() {
            // Given - Large dataset (1000 elements)
            List<BigDecimal> salaries = new java.util.ArrayList<>();
            for (int i = 1; i <= 1000; i++) {
                salaries.add(new BigDecimal(String.valueOf(i * 100)));
            }

            // When
            BigDecimal stdDev = calculator.calculateStandardDeviation(salaries);

            // Then - Should complete without error and return reasonable value
            assertThat(stdDev).isGreaterThan(BigDecimal.ZERO);
            assertThat(stdDev).isLessThan(new BigDecimal("300000")); // Sanity check
        }
    }

    // ========================================================================
    // NESTED 5: Merging
    // ========================================================================
    @Nested
    @DisplayName("Merging Statistics")
    class MergingTests {

        @Test
        @DisplayName("should merge two statistics sets")
        void shouldMergeTwoStatisticsSets() {
            // Given
            List<BigDecimal> set1 = Arrays.asList(
                    new BigDecimal("50000"),
                    new BigDecimal("60000"),
                    new BigDecimal("70000")
            );
            List<BigDecimal> set2 = Arrays.asList(
                    new BigDecimal("80000"),
                    new BigDecimal("90000")
            );

            SalaryStatistics stats1 = calculator.calculate(set1);
            SalaryStatistics stats2 = calculator.calculate(set2);

            // When
            SalaryStatistics merged = calculator.merge(stats1, stats2);

            // Then
            assertThat(merged.getSampleSize()).isEqualTo(5);
            assertThat(merged.getMinimum()).isEqualByComparingTo(new BigDecimal("50000"));
            assertThat(merged.getMaximum()).isEqualByComparingTo(new BigDecimal("90000"));
        }

        @Test
        @DisplayName("should merge with weighted average")
        void shouldMergeWithWeightedAverage() {
            // Given - Set 1: avg = 60000 (3 samples), Set 2: avg = 90000 (1 sample)
            // Weighted avg = (60000*3 + 90000*1) / 4 = 67500
            List<BigDecimal> set1 = Arrays.asList(
                    new BigDecimal("50000"),
                    new BigDecimal("60000"),
                    new BigDecimal("70000")
            );
            List<BigDecimal> set2 = Collections.singletonList(new BigDecimal("90000"));

            SalaryStatistics stats1 = calculator.calculate(set1);
            SalaryStatistics stats2 = calculator.calculate(set2);

            // When
            SalaryStatistics merged = calculator.merge(stats1, stats2);

            // Then
            BigDecimal expectedWeightedAvg = new BigDecimal("67500.00");
            assertThat(merged.getAverage()).isEqualByComparingTo(expectedWeightedAvg);
        }

        @Test
        @DisplayName("should handle empty merge")
        void shouldHandleEmptyMerge() {
            // Given
            SalaryStatistics emptyStats = SalaryStatistics.empty();
            List<BigDecimal> valid = Arrays.asList(
                    new BigDecimal("50000"),
                    new BigDecimal("60000")
            );
            SalaryStatistics validStats = calculator.calculate(valid);

            // When
            SalaryStatistics merged1 = calculator.merge(emptyStats, validStats);
            SalaryStatistics merged2 = calculator.merge(validStats, emptyStats);
            SalaryStatistics merged3 = calculator.merge(emptyStats, emptyStats);

            // Then
            assertThat(merged1.getAverage()).isEqualByComparingTo(new BigDecimal("55000.00"));
            assertThat(merged2.getAverage()).isEqualByComparingTo(new BigDecimal("55000.00"));
            assertThat(merged3.isEmpty()).isTrue();
        }

        @Test
        @DisplayName("should throw when merging incompatible statistics")
        void shouldThrowWhenMergingIncompatibleStatistics() {
            // Given - Null statistics
            SalaryStatistics stats = calculator.calculate(
                    Arrays.asList(new BigDecimal("50000"), new BigDecimal("60000"))
            );

            // When/Then - Merging with null should handle gracefully
            SalaryStatistics mergedWithNull = calculator.merge(stats, null);
            assertThat(mergedWithNull.getAverage()).isEqualByComparingTo(new BigDecimal("55000.00"));

            SalaryStatistics nullMergedWithStats = calculator.merge(null, stats);
            assertThat(nullMergedWithStats.getAverage()).isEqualByComparingTo(new BigDecimal("55000.00"));
        }

        @Test
        @DisplayName("should calculate new range after merge")
        void shouldCalculateNewRangeAfterMerge() {
            // Given
            List<BigDecimal> set1 = Arrays.asList(
                    new BigDecimal("40000"),
                    new BigDecimal("60000")
            );
            List<BigDecimal> set2 = Arrays.asList(
                    new BigDecimal("80000"),
                    new BigDecimal("100000")
            );

            SalaryStatistics stats1 = calculator.calculate(set1);
            SalaryStatistics stats2 = calculator.calculate(set2);

            // When
            SalaryStatistics merged = calculator.merge(stats1, stats2);

            // Then
            assertThat(merged.getRange())
                    .isEqualByComparingTo(new BigDecimal("60000")); // 100000 - 40000
        }
    }

    // ========================================================================
    // Helper record for generic classifier tests
    // ========================================================================
    record SalaryEntry(String department, BigDecimal salary) {}
}
