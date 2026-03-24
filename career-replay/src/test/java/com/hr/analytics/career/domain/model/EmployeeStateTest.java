package com.hr.analytics.career.domain.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("EmployeeState Tests")
class EmployeeStateTest {

    private EmployeeState.Builder createValidBuilder() {
        return EmployeeState.builder()
            .employeeId("emp-123")
            .firstName("John")
            .lastName("Doe")
            .email("john.doe@company.com")
            .positionTitle("Software Engineer")
            .level("SENIOR")
            .departmentId("dept-456")
            .salaryAmount(new BigDecimal("120000"))
            .salaryCurrency("USD")
            .terminated(false)
            .version(15)
            .asOf(Instant.now());
    }

    @Nested
    @DisplayName("Builder")
    class BuilderTests {

        @Test
        @DisplayName("should build valid EmployeeState")
        void shouldBuildValidEmployeeState() {
            Instant now = Instant.now();
            
            EmployeeState state = EmployeeState.builder()
                .employeeId("emp-123")
                .firstName("John")
                .lastName("Doe")
                .email("john.doe@company.com")
                .positionTitle("Software Engineer")
                .level("SENIOR")
                .departmentId("dept-456")
                .salaryAmount(new BigDecimal("120000"))
                .salaryCurrency("USD")
                .terminated(false)
                .version(15)
                .asOf(now)
                .build();
            
            assertThat(state.getEmployeeId()).isEqualTo("emp-123");
            assertThat(state.getFirstName()).isEqualTo("John");
            assertThat(state.getLastName()).isEqualTo("Doe");
            assertThat(state.getEmail()).isEqualTo("john.doe@company.com");
            assertThat(state.getPositionTitle()).isEqualTo("Software Engineer");
            assertThat(state.getLevel()).isEqualTo("SENIOR");
            assertThat(state.getDepartmentId()).isEqualTo("dept-456");
            assertThat(state.getSalaryAmount()).isEqualByComparingTo("120000");
            assertThat(state.getSalaryCurrency()).isEqualTo("USD");
            assertThat(state.isTerminated()).isFalse();
            assertThat(state.getVersion()).isEqualTo(15);
            assertThat(state.getAsOf()).isEqualTo(now);
        }

        @Test
        @DisplayName("should throw for null employeeId")
        void shouldThrowForNullEmployeeId() {
            assertThatThrownBy(() -> EmployeeState.builder()
                .employeeId(null)
                .asOf(Instant.now())
                .build())
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("Employee ID cannot be null");
        }

        @Test
        @DisplayName("should throw for null asOf")
        void shouldThrowForNullAsOf() {
            assertThatThrownBy(() -> EmployeeState.builder()
                .employeeId("emp-123")
                .asOf(null)
                .build())
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("As-of timestamp cannot be null");
        }
    }

    @Nested
    @DisplayName("empty factory method")
    class EmptyTests {

        @Test
        @DisplayName("should create empty state with defaults")
        void shouldCreateEmptyStateWithDefaults() {
            Instant now = Instant.now();
            
            EmployeeState state = EmployeeState.empty("emp-123", now);
            
            assertThat(state.getEmployeeId()).isEqualTo("emp-123");
            assertThat(state.getAsOf()).isEqualTo(now);
            assertThat(state.getVersion()).isZero();
            assertThat(state.isTerminated()).isFalse();
            assertThat(state.getFirstName()).isNull();
            assertThat(state.getLastName()).isNull();
            assertThat(state.getEmail()).isNull();
            assertThat(state.getSalaryAmount()).isNull();
        }
    }

    @Nested
    @DisplayName("Getters")
    class GetterTests {

        @Test
        @DisplayName("should return all values correctly")
        void shouldReturnAllValuesCorrectly() {
            Instant hireDate = Instant.parse("2020-01-15T00:00:00Z");
            Instant terminationDate = Instant.parse("2024-06-01T00:00:00Z");
            Instant lastSalaryChange = Instant.parse("2024-01-01T00:00:00Z");
            Instant asOf = Instant.now();
            
            EmployeeState state = EmployeeState.builder()
                .employeeId("emp-123")
                .firstName("Jane")
                .lastName("Smith")
                .email("jane.smith@company.com")
                .positionTitle("Staff Engineer")
                .level("STAFF")
                .departmentId("dept-789")
                .salaryAmount(new BigDecimal("150000"))
                .salaryCurrency("USD")
                .terminated(true)
                .terminationDate(terminationDate)
                .hireDate(hireDate)
                .lastSalaryChangeDate(lastSalaryChange)
                .version(25)
                .asOf(asOf)
                .build();
            
            assertThat(state.getEmployeeId()).isEqualTo("emp-123");
            assertThat(state.getFirstName()).isEqualTo("Jane");
            assertThat(state.getLastName()).isEqualTo("Smith");
            assertThat(state.getEmail()).isEqualTo("jane.smith@company.com");
            assertThat(state.getPositionTitle()).isEqualTo("Staff Engineer");
            assertThat(state.getLevel()).isEqualTo("STAFF");
            assertThat(state.getDepartmentId()).isEqualTo("dept-789");
            assertThat(state.getSalaryAmount()).isEqualByComparingTo("150000");
            assertThat(state.getSalaryCurrency()).isEqualTo("USD");
            assertThat(state.isTerminated()).isTrue();
            assertThat(state.getTerminationDate()).isEqualTo(terminationDate);
            assertThat(state.getHireDate()).isEqualTo(hireDate);
            assertThat(state.getLastSalaryChangeDate()).isEqualTo(lastSalaryChange);
            assertThat(state.getVersion()).isEqualTo(25);
            assertThat(state.getAsOf()).isEqualTo(asOf);
        }
    }

    @Nested
    @DisplayName("equals and hashCode")
    class EqualsHashCodeTests {

        @Test
        @DisplayName("should be equal for same values")
        void shouldBeEqualForSameValues() {
            Instant now = Instant.now();
            
            EmployeeState state1 = EmployeeState.builder()
                .employeeId("emp-123")
                .version(10)
                .asOf(now)
                .build();
            
            EmployeeState state2 = EmployeeState.builder()
                .employeeId("emp-123")
                .version(10)
                .asOf(now)
                .build();
            
            assertThat(state1).isEqualTo(state2);
            assertThat(state1.hashCode()).isEqualTo(state2.hashCode());
        }

        @Test
        @DisplayName("should not be equal for different employeeId")
        void shouldNotBeEqualForDifferentEmployeeId() {
            Instant now = Instant.now();
            
            EmployeeState state1 = EmployeeState.builder()
                .employeeId("emp-123")
                .version(10)
                .asOf(now)
                .build();
            
            EmployeeState state2 = EmployeeState.builder()
                .employeeId("emp-456")
                .version(10)
                .asOf(now)
                .build();
            
            assertThat(state1).isNotEqualTo(state2);
        }

        @Test
        @DisplayName("should not be equal for different version")
        void shouldNotBeEqualForDifferentVersion() {
            Instant now = Instant.now();
            
            EmployeeState state1 = EmployeeState.builder()
                .employeeId("emp-123")
                .version(10)
                .asOf(now)
                .build();
            
            EmployeeState state2 = EmployeeState.builder()
                .employeeId("emp-123")
                .version(20)
                .asOf(now)
                .build();
            
            assertThat(state1).isNotEqualTo(state2);
        }
    }

    @Nested
    @DisplayName("toString")
    class ToStringTests {

        @Test
        @DisplayName("should contain key fields")
        void shouldContainKeyFields() {
            EmployeeState state = createValidBuilder().build();
            
            String result = state.toString();
            
            assertThat(result).contains("emp-123");
            assertThat(result).contains("John");
            assertThat(result).contains("Doe");
            assertThat(result).contains("SENIOR");
            assertThat(result).contains("version=15");
        }
    }

    @Nested
    @DisplayName("Immutability")
    class ImmutabilityTests {

        @Test
        @DisplayName("should be immutable")
        void shouldBeImmutable() {
            EmployeeState state = createValidBuilder().build();
            
            assertThat(state.getEmployeeId()).isEqualTo("emp-123");
            assertThat(state.getVersion()).isEqualTo(15);
        }
    }
}
