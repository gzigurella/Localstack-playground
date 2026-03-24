package com.hr.analytics.employee.domain.model;

import com.hr.analytics.employee.domain.event.DomainEvent;
import com.hr.analytics.employee.domain.event.EmployeeCreated;
import com.hr.analytics.employee.domain.event.EmployeePromoted;
import com.hr.analytics.employee.domain.event.EmployeeTerminated;
import com.hr.analytics.employee.domain.event.PositionChanged;
import com.hr.analytics.employee.domain.event.SalaryChanged;
import com.hr.analytics.employee.domain.exception.InvalidSalaryException;
import com.hr.analytics.employee.domain.exception.PromotionNotAllowedException;
import com.hr.analytics.employee.testdata.EmployeeBuilder;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Employee Aggregate Tests")
class EmployeeTest {

    private static final String DEFAULT_DEPARTMENT_ID = "00000000-0000-0000-0000-000000000001";
    private static final String OTHER_DEPARTMENT_ID = "00000000-0000-0000-0000-000000000002";

    @Nested
    @DisplayName("Employee Creation")
    class EmployeeCreation {

        @Test
        @DisplayName("Should create employee with valid data and emit EmployeeCreated event")
        void shouldCreateEmployeeWithValidData() {
            String firstName = "John";
            String lastName = "Doe";
            String email = "john.doe@test.com";
            Position position = Position.of("Software Engineer", Level.JUNIOR, DepartmentId.of(DEFAULT_DEPARTMENT_ID));
            Money salary = Money.ofUSD(new BigDecimal("75000"));

            Employee employee = Employee.create(firstName, lastName, email, position, salary);

            assertNotNull(employee.getId());
            assertEquals(firstName, employee.getFirstName());
            assertEquals(lastName, employee.getLastName());
            assertEquals(email.toLowerCase(), employee.getEmail());
            assertEquals(position, employee.getPosition());
            assertEquals(salary, employee.getSalary());
            assertNotNull(employee.getHireDate());
            assertTrue(employee.isActive());
            assertFalse(employee.isTerminated());
            assertEquals(1L, employee.getVersion());
            assertTrue(employee.hasPendingEvents());
            List<DomainEvent> events = employee.pullPendingEvents();
            assertEquals(1, events.size());
            assertInstanceOf(EmployeeCreated.class, events.get(0));
        }

        @Test
        @DisplayName("Should throw IllegalArgumentException when first name is blank")
        void shouldThrowWhenFirstNameIsBlank() {
            Position position = Position.of("Software Engineer", Level.JUNIOR, DepartmentId.of(DEFAULT_DEPARTMENT_ID));
            Money salary = Money.ofUSD(new BigDecimal("75000"));

            IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> Employee.create("", "Doe", "john.doe@test.com", position, salary)
            );

            assertTrue(exception.getMessage().contains("First name"));
            assertTrue(exception.getMessage().contains("blank"));
        }

        @Test
        @DisplayName("Should throw NullPointerException when first name is null")
        void shouldThrowWhenFirstNameIsNull() {
            Position position = Position.of("Software Engineer", Level.JUNIOR, DepartmentId.of(DEFAULT_DEPARTMENT_ID));
            Money salary = Money.ofUSD(new BigDecimal("75000"));

            assertThrows(
                NullPointerException.class,
                () -> Employee.create(null, "Doe", "john.doe@test.com", position, salary)
            );
        }

        @Test
        @DisplayName("Should throw IllegalArgumentException when last name is blank")
        void shouldThrowWhenLastNameIsBlank() {
            Position position = Position.of("Software Engineer", Level.JUNIOR, DepartmentId.of(DEFAULT_DEPARTMENT_ID));
            Money salary = Money.ofUSD(new BigDecimal("75000"));

            IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> Employee.create("John", "", "john.doe@test.com", position, salary)
            );

            assertTrue(exception.getMessage().contains("Last name"));
            assertTrue(exception.getMessage().contains("blank"));
        }

        @Test
        @DisplayName("Should throw IllegalArgumentException when email is invalid")
        void shouldThrowWhenEmailIsInvalid() {
            Position position = Position.of("Software Engineer", Level.JUNIOR, DepartmentId.of(DEFAULT_DEPARTMENT_ID));
            Money salary = Money.ofUSD(new BigDecimal("75000"));

            IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> Employee.create("John", "Doe", "invalid-email", position, salary)
            );

            assertTrue(exception.getMessage().contains("Invalid email format"));
        }

        @Test
        @DisplayName("Should throw NullPointerException when email is null")
        void shouldThrowWhenEmailIsNull() {
            Position position = Position.of("Software Engineer", Level.JUNIOR, DepartmentId.of(DEFAULT_DEPARTMENT_ID));
            Money salary = Money.ofUSD(new BigDecimal("75000"));

            assertThrows(
                NullPointerException.class,
                () -> Employee.create("John", "Doe", null, position, salary)
            );
        }

        @Test
        @DisplayName("Should allow zero salary (valid for interns or volunteers)")
        void shouldAllowZeroSalary() {
            Position position = Position.of("Intern", Level.JUNIOR, DepartmentId.of(DEFAULT_DEPARTMENT_ID));
            Money zeroSalary = Money.zeroUSD();

            Employee employee = Employee.create("John", "Doe", "john.doe@test.com", position, zeroSalary);

            assertEquals(zeroSalary, employee.getSalary());
            assertEquals(0, employee.getSalary().getAmount().compareTo(BigDecimal.ZERO));
        }

        @Test
        @DisplayName("Should throw NullPointerException when position is null")
        void shouldThrowWhenPositionIsNull() {
            Money salary = Money.ofUSD(new BigDecimal("75000"));

            assertThrows(
                NullPointerException.class,
                () -> Employee.create("John", "Doe", "john.doe@test.com", null, salary)
            );
        }

        @Test
        @DisplayName("Should emit EmployeeCreated event on creation")
        void shouldEmitEmployeeCreatedEventOnCreation() {
            Employee employee = EmployeeBuilder.anEmployee().build();

            List<DomainEvent> events = employee.getPendingEvents();
            assertEquals(1, events.size());
            DomainEvent event = events.get(0);
            assertInstanceOf(EmployeeCreated.class, event);

            EmployeeCreated createdEvent = (EmployeeCreated) event;
            assertEquals(employee.getId().asString(), createdEvent.aggregateId());
            assertEquals("Employee", createdEvent.aggregateType());
            assertEquals(1L, createdEvent.version());
        }

        @Test
        @DisplayName("Should have version 1 after creation")
        void shouldHaveVersion1AfterCreation() {
            Employee employee = EmployeeBuilder.anEmployee().build();

            assertEquals(1L, employee.getVersion());
        }

        @Test
        @DisplayName("Should be active after creation")
        void shouldBeActiveAfterCreation() {
            Employee employee = EmployeeBuilder.anEmployee().build();

            assertTrue(employee.isActive());
            assertFalse(employee.isTerminated());
            assertNull(employee.getTerminationDate());
        }

        @Test
        @DisplayName("Should normalize email to lowercase")
        void shouldNormalizeEmailToLowercase() {
            Employee employee = EmployeeBuilder.anEmployee()
                .withEmail("JOHN.DOE@TEST.COM")
                .build();

            assertEquals("john.doe@test.com", employee.getEmail());
        }

        @Test
        @DisplayName("Should trim whitespace from names")
        void shouldTrimWhitespaceFromNames() {
            Employee employee = EmployeeBuilder.anEmployee()
                .withFirstName("  John  ")
                .withLastName("  Doe  ")
                .build();

            assertEquals("John", employee.getFirstName());
            assertEquals("Doe", employee.getLastName());
        }
    }

    @Nested
    @DisplayName("Salary Change")
    class SalaryChange {

        @Test
        @DisplayName("Should change salary when new salary is higher")
        void shouldChangeSalaryWhenNewIsHigher() {
            Employee employee = createEmployeeWithOldSalaryDate();
            Money newSalary = Money.ofUSD(new BigDecimal("85000"));

            employee.changeSalary(newSalary);

            assertEquals(newSalary, employee.getSalary());
        }

        @Test
        @DisplayName("Should allow salary change when new salary is same as current")
        void shouldChangeSalaryWhenNewIsSame() {
            Employee employee = createEmployeeWithOldSalaryDate();
            Money sameSalary = employee.getSalary();
            long initialVersion = employee.getVersion();

            employee.changeSalary(sameSalary);

            assertEquals(sameSalary, employee.getSalary());
            assertEquals(initialVersion, employee.getVersion());
        }

        @Test
        @DisplayName("Should throw InvalidSalaryException when new salary is lower than current")
        void shouldThrowWhenNewSalaryIsLower() {
            Employee employee = createEmployeeWithOldSalaryDate();
            Money lowerSalary = Money.ofUSD(new BigDecimal("50000"));

            InvalidSalaryException exception = assertThrows(
                InvalidSalaryException.class,
                () -> employee.changeSalary(lowerSalary)
            );

            assertTrue(exception.getMessage().contains("Cannot decrease salary"));
            assertEquals("SALARY_DECREASE", exception.getViolationType());
        }

        @Test
        @DisplayName("Should throw InvalidSalaryException when new salary is zero")
        void shouldThrowWhenNewSalaryIsZero() {
            Employee employee = createEmployeeWithOldSalaryDate();
            Money zeroSalary = Money.zeroUSD();

            InvalidSalaryException exception = assertThrows(
                InvalidSalaryException.class,
                () -> employee.changeSalary(zeroSalary)
            );

            assertTrue(exception.getMessage().contains("Cannot decrease salary"));
        }

        @Test
        @DisplayName("Should throw IllegalArgumentException when creating negative salary")
        void shouldThrowWhenNewSalaryIsNegative() {
            assertThrows(
                IllegalArgumentException.class,
                () -> Money.of(new BigDecimal("-1000"), "USD")
            );
        }

        @Test
        @DisplayName("Should throw InvalidSalaryException when less than 6 months since last salary change")
        void shouldThrowWhenLessThan6MonthsSinceLastChange() {
            Employee employee = EmployeeBuilder.anEmployee().build();
            Money newSalary = Money.ofUSD(new BigDecimal("80000"));

            InvalidSalaryException exception = assertThrows(
                InvalidSalaryException.class,
                () -> employee.changeSalary(newSalary)
            );

            assertTrue(exception.getMessage().contains("minimum required: 6 months"));
            assertEquals("MINIMUM_PERIOD_NOT_MET", exception.getViolationType());
        }

        @Test
        @DisplayName("Should allow salary change after 6 months since last change")
        void shouldAllowSalaryChangeAfter6Months() {
            Employee employee = createEmployeeWithOldSalaryDate();
            Money newSalary = Money.ofUSD(new BigDecimal("85000"));

            assertDoesNotThrow(() -> employee.changeSalary(newSalary));
            assertEquals(newSalary, employee.getSalary());
        }

        @Test
        @DisplayName("Should emit SalaryChanged event when salary is changed")
        void shouldEmitSalaryChangedEvent() {
            Employee employee = createEmployeeWithOldSalaryDate();
            Money previousSalary = employee.getSalary();
            Money newSalary = Money.ofUSD(new BigDecimal("85000"));

            employee.changeSalary(newSalary);

            List<DomainEvent> events = employee.pullPendingEvents();
            assertFalse(events.isEmpty());
            DomainEvent lastEvent = events.get(events.size() - 1);
            assertInstanceOf(SalaryChanged.class, lastEvent);

            SalaryChanged salaryChanged = (SalaryChanged) lastEvent;
            assertEquals(employee.getId().asString(), salaryChanged.aggregateId());
            assertEquals(previousSalary.getAmount().toString(), salaryChanged.previousAmount());
            assertEquals(newSalary.getAmount().toString(), salaryChanged.newAmount());
        }

        @Test
        @DisplayName("Should update salary value after change")
        void shouldUpdateSalaryValue() {
            Employee employee = createEmployeeWithOldSalaryDate();
            Money newSalary = Money.ofUSD(new BigDecimal("90000"));

            employee.changeSalary(newSalary);

            assertEquals(newSalary, employee.getSalary());
            assertEquals(new BigDecimal("90000.00"), employee.getSalary().getAmount());
        }

        @Test
        @DisplayName("Should increment version on salary change")
        void shouldIncrementVersionOnSalaryChange() {
            Employee employee = createEmployeeWithOldSalaryDate();
            long initialVersion = employee.getVersion();
            Money newSalary = Money.ofUSD(new BigDecimal("85000"));

            employee.changeSalary(newSalary);

            assertEquals(initialVersion + 1, employee.getVersion());
        }

        @Test
        @DisplayName("Should throw InvalidSalaryException when changing salary of terminated employee")
        void shouldThrowWhenChangingSalaryOfTerminatedEmployee() {
            Employee employee = EmployeeBuilder.anEmployee().build();
            employee.terminateNow("Layoff", false);
            Money newSalary = Money.ofUSD(new BigDecimal("85000"));

            InvalidSalaryException exception = assertThrows(
                InvalidSalaryException.class,
                () -> employee.changeSalary(newSalary)
            );

            assertEquals("TERMINATED_EMPLOYEE", exception.getViolationType());
        }

        @Test
        @DisplayName("Should track last salary change date")
        void shouldTrackLastSalaryChangeDate() {
            Employee employee = createEmployeeWithOldSalaryDate();
            Instant beforeChange = Instant.now();
            Money newSalary = Money.ofUSD(new BigDecimal("85000"));

            employee.changeSalary(newSalary);

            Instant lastChangeDate = employee.getLastSalaryChangeDate();
            assertNotNull(lastChangeDate);
            assertFalse(lastChangeDate.isBefore(beforeChange));
        }

        @Test
        @DisplayName("Should calculate correct percentage increase")
        void shouldCalculateCorrectPercentageIncrease() {
            Employee employee = createEmployeeWithOldSalaryDate();
            Money previousSalary = employee.getSalary();
            Money newSalary = Money.ofUSD(new BigDecimal("82500"));

            employee.changeSalary(newSalary);

            BigDecimal expectedIncrease = newSalary.percentageIncreaseFrom(previousSalary);
            BigDecimal actualIncrease = new BigDecimal("82500")
                .subtract(new BigDecimal("75000"))
                .divide(new BigDecimal("75000"), 4, RoundingMode.HALF_UP);
            assertEquals(actualIncrease, expectedIncrease);
        }

        @Test
        @DisplayName("Should throw NullPointerException when new salary is null")
        void shouldThrowWhenNewSalaryIsNull() {
            Employee employee = EmployeeBuilder.anEmployee().build();

            assertThrows(
                NullPointerException.class,
                () -> employee.changeSalary(null)
            );
        }
    }

    @Nested
    @DisplayName("Promotion")
    class Promotion {

        @Test
        @DisplayName("Should promote from JUNIOR to MID sequentially")
        void shouldPromoteToNextLevelSequentially() {
            Employee employee = EmployeeBuilder.anEmployee()
                .withLevel(Level.JUNIOR)
                .build();

            employee.promote(Level.MID, "Software Engineer II");

            assertEquals(Level.MID, employee.getLevel());
            assertEquals("Software Engineer II", employee.getTitle());
        }

        @Test
        @DisplayName("Should promote from MID to SENIOR")
        void shouldPromoteFromMidToSenior() {
            Employee employee = EmployeeBuilder.anEmployee()
                .asMidLevel()
                .build();

            employee.promote(Level.SENIOR, "Senior Engineer");

            assertEquals(Level.SENIOR, employee.getLevel());
        }

        @Test
        @DisplayName("Should promote from SENIOR to PRINCIPAL")
        void shouldPromoteFromSeniorToPrincipal() {
            Employee employee = EmployeeBuilder.anEmployee()
                .asSenior()
                .build();

            employee.promote(Level.PRINCIPAL, "Principal Engineer");

            assertEquals(Level.PRINCIPAL, employee.getLevel());
        }

        @Test
        @DisplayName("Should throw PromotionNotAllowedException when promoting PRINCIPAL to STAFF (not in technical track)")
        void shouldThrowWhenPromotingPrincipalToStaff() {
            Employee employee = EmployeeBuilder.anEmployee()
                .asPrincipal()
                .build();

            PromotionNotAllowedException exception = assertThrows(
                PromotionNotAllowedException.class,
                () -> employee.promote(Level.STAFF, "Staff Engineer")
            );

            assertTrue(exception.getMessage().contains("not allowed"));
        }

        @Test
        @DisplayName("Should throw PromotionNotAllowedException when skipping levels from JUNIOR to SENIOR")
        void shouldThrowWhenSkippingLevels() {
            Employee employee = EmployeeBuilder.anEmployee()
                .withLevel(Level.JUNIOR)
                .build();

            PromotionNotAllowedException exception = assertThrows(
                PromotionNotAllowedException.class,
                () -> employee.promote(Level.SENIOR, "Senior Engineer")
            );

            assertTrue(exception.getMessage().contains("Level skipping is not allowed"));
            assertEquals("LEVEL_SKIP_NOT_ALLOWED", exception.getReason());
        }

        @Test
        @DisplayName("Should throw PromotionNotAllowedException when promoting terminated employee")
        void shouldThrowWhenPromotingTerminatedEmployee() {
            Employee employee = EmployeeBuilder.anEmployee()
                .withLevel(Level.JUNIOR)
                .build();
            employee.terminateNow("Layoff", false);

            PromotionNotAllowedException exception = assertThrows(
                PromotionNotAllowedException.class,
                () -> employee.promote(Level.MID, "Software Engineer II")
            );

            assertEquals("EMPLOYEE_TERMINATED", exception.getReason());
        }

        @Test
        @DisplayName("Should throw PromotionNotAllowedException when already at maximum level DIRECTOR")
        void shouldThrowWhenAlreadyAtMaximumLevel() {
            Employee employee = EmployeeBuilder.anEmployee()
                .withPosition("Director", Level.DIRECTOR, DEFAULT_DEPARTMENT_ID)
                .build();

            PromotionNotAllowedException exception = assertThrows(
                PromotionNotAllowedException.class,
                () -> employee.promote("Higher Director")
            );

            assertEquals("ALREADY_AT_MAXIMUM_LEVEL", exception.getReason());
            assertTrue(exception.getMessage().contains("no higher level available"));
        }

        @Test
        @DisplayName("Should emit EmployeePromoted event on promotion")
        void shouldEmitEmployeePromotedEvent() {
            Employee employee = EmployeeBuilder.anEmployee()
                .withLevel(Level.JUNIOR)
                .build();
            employee.pullPendingEvents();

            employee.promote(Level.MID, "Software Engineer II");

            List<DomainEvent> events = employee.pullPendingEvents();
            assertEquals(1, events.size());
            assertInstanceOf(EmployeePromoted.class, events.get(0));

            EmployeePromoted promoted = (EmployeePromoted) events.get(0);
            assertEquals("JUNIOR", promoted.previousLevel());
            assertEquals("MID", promoted.newLevel());
        }

        @Test
        @DisplayName("Should change position title on promotion")
        void shouldChangePositionTitleOnPromotion() {
            Employee employee = EmployeeBuilder.anEmployee()
                .withLevel(Level.JUNIOR)
                .withTitle("Software Engineer")
                .build();

            employee.promote(Level.MID, "Software Engineer II");

            assertEquals("Software Engineer II", employee.getTitle());
        }

        @Test
        @DisplayName("Should increment version on promotion")
        void shouldIncrementVersionOnPromotion() {
            Employee employee = EmployeeBuilder.anEmployee()
                .withLevel(Level.JUNIOR)
                .build();
            long initialVersion = employee.getVersion();

            employee.promote(Level.MID, "Software Engineer II");

            assertEquals(initialVersion + 1, employee.getVersion());
        }

        @Test
        @DisplayName("Should keep current title when new title is null")
        void shouldKeepCurrentTitleWhenNullProvided() {
            Employee employee = EmployeeBuilder.anEmployee()
                .withLevel(Level.JUNIOR)
                .withTitle("Software Engineer")
                .build();

            employee.promote(Level.MID, null);

            assertEquals("Software Engineer", employee.getTitle());
        }

        @Test
        @DisplayName("Should allow promotion with salary increase simultaneously")
        void shouldAllowPromotionWithSalaryIncrease() {
            Employee employee = createEmployeeWithOldSalaryDate();
            employee.pullPendingEvents();
            Money newSalary = Money.ofUSD(new BigDecimal("90000"));

            employee.promote(Level.MID, "Software Engineer II");
            employee.changeSalary(newSalary);

            assertEquals(Level.MID, employee.getLevel());
            assertEquals(newSalary, employee.getSalary());
            List<DomainEvent> events = employee.pullPendingEvents();
            assertEquals(2, events.size());
        }

        @Test
        @DisplayName("Should throw NullPointerException when new level is null")
        void shouldThrowWhenNewLevelIsNull() {
            Employee employee = EmployeeBuilder.anEmployee().build();

            assertThrows(
                NullPointerException.class,
                () -> employee.promote(null, "New Title")
            );
        }

        @Test
        @DisplayName("Should not change anything when promoting to same level")
        void shouldNotChangeWhenPromotingToSameLevel() {
            Employee employee = EmployeeBuilder.anEmployee()
                .withLevel(Level.MID)
                .build();
            long initialVersion = employee.getVersion();
            employee.pullPendingEvents();

            employee.promote(Level.MID, "New Title");

            assertEquals(Level.MID, employee.getLevel());
            assertEquals(initialVersion, employee.getVersion());
            assertFalse(employee.hasPendingEvents());
        }

        @Test
        @DisplayName("Should allow SENIOR to transition to MANAGER")
        void shouldAllowSeniorToManagerTransition() {
            Employee employee = EmployeeBuilder.anEmployee()
                .asSenior()
                .build();

            employee.promote(Level.MANAGER, "Engineering Manager");

            assertEquals(Level.MANAGER, employee.getLevel());
        }

        @Test
        @DisplayName("Should allow PRINCIPAL to transition to MANAGER")
        void shouldAllowPrincipalToManagerTransition() {
            Employee employee = EmployeeBuilder.anEmployee()
                .asPrincipal()
                .build();

            employee.promote(Level.MANAGER, "Engineering Manager");

            assertEquals(Level.MANAGER, employee.getLevel());
        }

        @Test
        @DisplayName("Should allow MANAGER to transition to DIRECTOR")
        void shouldAllowManagerToDirectorTransition() {
            Employee employee = EmployeeBuilder.anEmployee()
                .asManager()
                .build();

            employee.promote(Level.DIRECTOR, "Engineering Director");

            assertEquals(Level.DIRECTOR, employee.getLevel());
        }
    }

    @Nested
    @DisplayName("Position Change")
    class PositionChange {

        @Test
        @DisplayName("Should change position with valid data")
        void shouldChangePositionWithValidData() {
            Employee employee = EmployeeBuilder.anEmployee().build();
            Position newPosition = Position.of("Tech Lead", Level.SENIOR, DepartmentId.of(DEFAULT_DEPARTMENT_ID));

            employee.changePosition(newPosition, "Career growth");

            assertEquals(newPosition, employee.getPosition());
            assertEquals("Tech Lead", employee.getTitle());
            assertEquals(Level.SENIOR, employee.getLevel());
        }

        @Test
        @DisplayName("Should allow lateral move with same level and different title")
        void shouldAllowLateralMove() {
            Employee employee = EmployeeBuilder.anEmployee()
                .withLevel(Level.SENIOR)
                .withTitle("Senior Backend Engineer")
                .build();
            Position lateralPosition = Position.of("Senior Frontend Engineer", Level.SENIOR, employee.getDepartmentId());

            employee.changePosition(lateralPosition, "Team transfer");

            assertEquals("Senior Frontend Engineer", employee.getTitle());
            assertEquals(Level.SENIOR, employee.getLevel());
        }

        @Test
        @DisplayName("Should allow department change")
        void shouldAllowDepartmentChange() {
            Employee employee = EmployeeBuilder.anEmployee().build();
            DepartmentId newDepartmentId = DepartmentId.of(OTHER_DEPARTMENT_ID);

            employee.transferToDepartment(newDepartmentId, "Organizational restructuring");

            assertEquals(newDepartmentId, employee.getDepartmentId());
        }

        @Test
        @DisplayName("Should emit PositionChanged event on position change")
        void shouldEmitPositionChangedEvent() {
            Employee employee = EmployeeBuilder.anEmployee()
                .withTitle("Software Engineer")
                .build();
            employee.pullPendingEvents();
            Position newPosition = Position.of("Senior Engineer", Level.SENIOR, DepartmentId.of(OTHER_DEPARTMENT_ID));

            employee.changePosition(newPosition, "Promotion");

            List<DomainEvent> events = employee.pullPendingEvents();
            assertEquals(1, events.size());
            assertInstanceOf(PositionChanged.class, events.get(0));

            PositionChanged positionChanged = (PositionChanged) events.get(0);
            assertEquals("Software Engineer", positionChanged.previousTitle());
            assertEquals("Senior Engineer", positionChanged.newTitle());
            assertEquals("Promotion", positionChanged.changeReason());
        }

        @Test
        @DisplayName("Should increment version on position change")
        void shouldIncrementVersionOnPositionChange() {
            Employee employee = EmployeeBuilder.anEmployee().build();
            long initialVersion = employee.getVersion();
            Position newPosition = Position.of("Tech Lead", Level.SENIOR, DepartmentId.of(DEFAULT_DEPARTMENT_ID));

            employee.changePosition(newPosition, "Career growth");

            assertEquals(initialVersion + 1, employee.getVersion());
        }

        @Test
        @DisplayName("Should throw IllegalStateException when changing position of terminated employee")
        void shouldThrowWhenChangingPositionOfTerminatedEmployee() {
            Employee employee = EmployeeBuilder.anEmployee().build();
            employee.terminateNow("Layoff", false);
            Position newPosition = Position.of("Tech Lead", Level.SENIOR, DepartmentId.of(DEFAULT_DEPARTMENT_ID));

            IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> employee.changePosition(newPosition, "Any reason")
            );

            assertTrue(exception.getMessage().contains("terminated employee"));
        }

        @Test
        @DisplayName("Should throw NullPointerException when new position is null")
        void shouldThrowWhenNewPositionIsNull() {
            Employee employee = EmployeeBuilder.anEmployee().build();

            assertThrows(
                NullPointerException.class,
                () -> employee.changePosition(null, "Any reason")
            );
        }

        @Test
        @DisplayName("Should not emit event when position is unchanged")
        void shouldNotEmitEventWhenPositionUnchanged() {
            Employee employee = EmployeeBuilder.anEmployee().build();
            Position samePosition = employee.getPosition();
            employee.pullPendingEvents();

            employee.changePosition(samePosition, "No change");

            assertFalse(employee.hasPendingEvents());
        }
    }

    @Nested
    @DisplayName("Termination")
    class Termination {

        @Test
        @DisplayName("Should terminate employee with reason")
        void shouldTerminateEmployeeWithReason() {
            Employee employee = EmployeeBuilder.anEmployee().build();
            String reason = "Resignation";

            employee.terminateNow(reason, true);

            assertTrue(employee.isTerminated());
            assertFalse(employee.isActive());
        }

        @Test
        @DisplayName("Should set termination date")
        void shouldSetTerminationDate() {
            Employee employee = EmployeeBuilder.anEmployee().build();
            Instant terminationDate = Instant.now().plus(7, ChronoUnit.DAYS);

            employee.terminate(terminationDate, "Notice period", true);

            assertEquals(terminationDate, employee.getTerminationDate());
        }

        @Test
        @DisplayName("Should mark employee as terminated")
        void shouldMarkEmployeeAsTerminated() {
            Employee employee = EmployeeBuilder.anEmployee().build();

            employee.terminateNow("Layoff", false);

            assertTrue(employee.isTerminated());
            assertFalse(employee.isActive());
        }

        @Test
        @DisplayName("Should emit EmployeeTerminated event on termination")
        void shouldEmitEmployeeTerminatedEvent() {
            Employee employee = EmployeeBuilder.anEmployee().build();
            employee.pullPendingEvents();

            employee.terminateNow("Resignation", true);

            List<DomainEvent> events = employee.pullPendingEvents();
            assertEquals(1, events.size());
            assertInstanceOf(EmployeeTerminated.class, events.get(0));

            EmployeeTerminated terminated = (EmployeeTerminated) events.get(0);
            assertEquals(employee.getId().asString(), terminated.aggregateId());
            assertEquals("Resignation", terminated.reason());
            assertTrue(terminated.eligibleForRehire());
        }

        @Test
        @DisplayName("Should throw IllegalStateException when terminating already terminated employee")
        void shouldThrowWhenTerminatingAlreadyTerminatedEmployee() {
            Employee employee = EmployeeBuilder.anEmployee().build();
            employee.terminateNow("First termination", false);

            IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> employee.terminateNow("Second termination", true)
            );

            assertTrue(exception.getMessage().contains("already terminated"));
        }

        @Test
        @DisplayName("Should prevent all operations after termination")
        void shouldPreventAllOperationsAfterTermination() {
            Employee employee = EmployeeBuilder.anEmployee().build();
            employee.terminateNow("Layoff", false);

            assertThrows(InvalidSalaryException.class, () -> 
                employee.changeSalary(Money.ofUSD(new BigDecimal("100000"))));

            assertThrows(PromotionNotAllowedException.class, () -> 
                employee.promote(Level.MID, "New Title"));

            assertThrows(IllegalStateException.class, () -> 
                employee.changePosition(Position.of("New", Level.SENIOR, DepartmentId.of(DEFAULT_DEPARTMENT_ID)), "Reason"));
        }

        @Test
        @DisplayName("Should increment version on termination")
        void shouldIncrementVersionOnTermination() {
            Employee employee = EmployeeBuilder.anEmployee().build();
            long initialVersion = employee.getVersion();

            employee.terminateNow("Resignation", true);

            assertEquals(initialVersion + 1, employee.getVersion());
        }

        @Test
        @DisplayName("Should throw NullPointerException when termination date is null")
        void shouldThrowWhenTerminationDateIsNull() {
            Employee employee = EmployeeBuilder.anEmployee().build();

            assertThrows(
                NullPointerException.class,
                () -> employee.terminate(null, "Reason", true)
            );
        }
    }

    @Nested
    @DisplayName("Event Handling")
    class EventHandling {

        @Test
        @DisplayName("Should pull pending events after operation")
        void shouldPullPendingEventsAfterOperation() {
            Employee employee = EmployeeBuilder.anEmployee().build();

            List<DomainEvent> events = employee.pullPendingEvents();

            assertFalse(events.isEmpty());
            assertEquals(1, events.size());
            assertInstanceOf(EmployeeCreated.class, events.get(0));
        }

        @Test
        @DisplayName("Should clear pending events after pull")
        void shouldClearPendingEventsAfterPull() {
            Employee employee = EmployeeBuilder.anEmployee().build();

            employee.pullPendingEvents();
            List<DomainEvent> secondPull = employee.pullPendingEvents();

            assertTrue(secondPull.isEmpty());
            assertFalse(employee.hasPendingEvents());
        }

        @Test
        @DisplayName("Should preserve event order")
        void shouldPreserveEventOrder() {
            Employee employee = createEmployeeWithOldSalaryDate();
            employee.pullPendingEvents();

            employee.promote(Level.MID, "Software Engineer II");
            Money newSalary = Money.ofUSD(new BigDecimal("85000"));
            employee.changeSalary(newSalary);

            List<DomainEvent> events = employee.pullPendingEvents();
            assertEquals(2, events.size());
            assertInstanceOf(EmployeePromoted.class, events.get(0));
            assertInstanceOf(SalaryChanged.class, events.get(1));
        }

        @Test
        @DisplayName("Should not allow modification of pending events list")
        void shouldNotAllowModificationOfPendingEventsList() {
            Employee employee = EmployeeBuilder.anEmployee().build();

            List<DomainEvent> events = employee.getPendingEvents();

            assertThrows(UnsupportedOperationException.class, () -> 
                events.add(new EmployeeCreated(
                    "test-id",
                    Instant.now(),
                    "agg-id",
                    1L,
                    "John",
                    "Doe",
                    "john@test.com",
                    "Engineer",
                    "JUNIOR",
                    "dept-id",
                    "75000",
                    "USD"
                )));
        }

        @Test
        @DisplayName("Should have no pending events initially after pull")
        void shouldHaveNoPendingEventsInitially() {
            Employee employee = EmployeeBuilder.anEmployee().build();
            employee.pullPendingEvents();

            assertFalse(employee.hasPendingEvents());
            assertTrue(employee.getPendingEvents().isEmpty());
        }

        @Test
        @DisplayName("Should return unmodifiable list from pullPendingEvents")
        void shouldReturnUnmodifiableListFromPull() {
            Employee employee = EmployeeBuilder.anEmployee().build();

            List<DomainEvent> events = employee.pullPendingEvents();

            assertThrows(UnsupportedOperationException.class, () -> 
                events.clear());
        }

        @Test
        @DisplayName("Should accumulate multiple events before pull")
        void shouldAccumulateMultipleEvents() {
            Employee employee = createEmployeeWithOldSalaryDate();
            employee.pullPendingEvents();

            employee.promote(Level.MID, "Software Engineer II");
            employee.changeSalary(Money.ofUSD(new BigDecimal("85000")));
            employee.terminateNow("Resignation", true);

            List<DomainEvent> events = employee.getPendingEvents();
            assertEquals(3, events.size());
        }
    }

    @Nested
    @DisplayName("Reconstitution")
    class Reconstitution {

        @Test
        @DisplayName("Should reconstitute employee with all fields")
        void shouldReconstituteEmployeeWithAllFields() {
            EmployeeId id = EmployeeId.generate();
            Instant hireDate = Instant.now().minus(365, ChronoUnit.DAYS);
            Instant lastSalaryChange = Instant.now().minus(100, ChronoUnit.DAYS);
            Position position = Position.of("Senior Engineer", Level.SENIOR, DepartmentId.of(DEFAULT_DEPARTMENT_ID));
            Money salary = Money.ofUSD(new BigDecimal("100000"));

            Employee employee = Employee.reconstitute(
                id,
                "Jane",
                "Smith",
                "jane.smith@test.com",
                position,
                salary,
                hireDate,
                lastSalaryChange,
                false,
                null,
                5L
            );

            assertEquals(id, employee.getId());
            assertEquals("Jane", employee.getFirstName());
            assertEquals("Smith", employee.getLastName());
            assertEquals("jane.smith@test.com", employee.getEmail());
            assertEquals(position, employee.getPosition());
            assertEquals(salary, employee.getSalary());
            assertEquals(hireDate, employee.getHireDate());
            assertEquals(lastSalaryChange, employee.getLastSalaryChangeDate());
            assertFalse(employee.isTerminated());
            assertNull(employee.getTerminationDate());
            assertEquals(5L, employee.getVersion());
            assertFalse(employee.hasPendingEvents());
        }

        @Test
        @DisplayName("Should reconstitute terminated employee")
        void shouldReconstituteTerminatedEmployee() {
            Instant terminationDate = Instant.now().minus(30, ChronoUnit.DAYS);

            Employee employee = Employee.reconstitute(
                EmployeeId.generate(),
                "John",
                "Doe",
                "john.doe@test.com",
                Position.of("Engineer", Level.MID, DepartmentId.of(DEFAULT_DEPARTMENT_ID)),
                Money.ofUSD(new BigDecimal("80000")),
                Instant.now().minus(365, ChronoUnit.DAYS),
                Instant.now().minus(100, ChronoUnit.DAYS),
                true,
                terminationDate,
                3L
            );

            assertTrue(employee.isTerminated());
            assertEquals(terminationDate, employee.getTerminationDate());
            assertFalse(employee.isActive());
        }

        @Test
        @DisplayName("Should use hire date as last salary change date when null provided")
        void shouldUseHireDateWhenLastSalaryChangeIsNull() {
            Instant hireDate = Instant.now().minus(365, ChronoUnit.DAYS);

            Employee employee = Employee.reconstitute(
                EmployeeId.generate(),
                "John",
                "Doe",
                "john.doe@test.com",
                Position.of("Engineer", Level.JUNIOR, DepartmentId.of(DEFAULT_DEPARTMENT_ID)),
                Money.ofUSD(new BigDecimal("75000")),
                hireDate,
                null,
                false,
                null,
                1L
            );

            assertEquals(hireDate, employee.getLastSalaryChangeDate());
        }
    }

    @Nested
    @DisplayName("Equality and Hash Code")
    class EqualityAndHashCode {

        @Test
        @DisplayName("Should be equal when IDs are same")
        void shouldBeEqualWhenIdsAreSame() {
            Employee employee1 = EmployeeBuilder.anEmployee().build();
            Employee employee2 = Employee.reconstitute(
                employee1.getId(),
                "Different",
                "Name",
                "different@email.com",
                Position.of("Other", Level.SENIOR, DepartmentId.of(OTHER_DEPARTMENT_ID)),
                Money.ofUSD(new BigDecimal("100000")),
                Instant.now(),
                Instant.now(),
                false,
                null,
                10L
            );

            assertEquals(employee1, employee2);
            assertEquals(employee1.hashCode(), employee2.hashCode());
        }

        @Test
        @DisplayName("Should not be equal when IDs are different")
        void shouldNotBeEqualWhenIdsAreDifferent() {
            Employee employee1 = EmployeeBuilder.anEmployee()
                .withFirstName("John")
                .withLastName("Doe")
                .build();
            Employee employee2 = EmployeeBuilder.anEmployee()
                .withFirstName("John")
                .withLastName("Doe")
                .build();

            assertNotEquals(employee1, employee2);
        }

        @Test
        @DisplayName("Should be equal to itself")
        void shouldBeEqualToItself() {
            Employee employee = EmployeeBuilder.anEmployee().build();

            assertEquals(employee, employee);
        }

        @Test
        @DisplayName("Should not be equal to null")
        void shouldNotBeEqualToNull() {
            Employee employee = EmployeeBuilder.anEmployee().build();

            assertNotEquals(null, employee);
        }

        @Test
        @DisplayName("Should not be equal to different type")
        void shouldNotBeEqualToDifferentType() {
            Employee employee = EmployeeBuilder.anEmployee().build();

            assertNotEquals("string", employee);
            assertNotEquals(123, employee);
        }
    }

    @Nested
    @DisplayName("Utility Methods")
    class UtilityMethods {

        @Test
        @DisplayName("Should return full name")
        void shouldReturnFullName() {
            Employee employee = EmployeeBuilder.anEmployee()
                .withFirstName("John")
                .withLastName("Doe")
                .build();

            assertEquals("John Doe", employee.getFullName());
        }

        @Test
        @DisplayName("Should calculate tenure in years")
        void shouldCalculateTenureInYears() {
            Employee employee = Employee.reconstitute(
                EmployeeId.generate(),
                "John",
                "Doe",
                "john.doe@test.com",
                Position.of("Engineer", Level.JUNIOR, DepartmentId.of(DEFAULT_DEPARTMENT_ID)),
                Money.ofUSD(new BigDecimal("75000")),
                Instant.now().minus(730, ChronoUnit.DAYS),
                Instant.now().minus(730, ChronoUnit.DAYS),
                false,
                null,
                1L
            );

            assertEquals(2L, employee.getTenureInYears());
        }

        @Test
        @DisplayName("Should calculate months since last salary change")
        void shouldCalculateMonthsSinceLastSalaryChange() {
            Employee employee = Employee.reconstitute(
                EmployeeId.generate(),
                "John",
                "Doe",
                "john.doe@test.com",
                Position.of("Engineer", Level.JUNIOR, DepartmentId.of(DEFAULT_DEPARTMENT_ID)),
                Money.ofUSD(new BigDecimal("75000")),
                Instant.now().minus(365, ChronoUnit.DAYS),
                Instant.now().minus(180, ChronoUnit.DAYS),
                false,
                null,
                1L
            );

            assertTrue(employee.getMonthsSinceLastSalaryChange() >= 5);
        }

        @Test
        @DisplayName("Should return meaningful string representation")
        void shouldReturnMeaningfulStringRepresentation() {
            Employee employee = EmployeeBuilder.anEmployee()
                .withFirstName("John")
                .withLastName("Doe")
                .withLevel(Level.SENIOR)
                .build();

            String toString = employee.toString();

            assertTrue(toString.contains("John"));
            assertTrue(toString.contains("Doe"));
            assertTrue(toString.contains("SENIOR"));
            assertTrue(toString.contains("version"));
        }
    }

    private Employee createEmployeeWithOldSalaryDate() {
        Instant oldHireDate = Instant.now().minus(400, ChronoUnit.DAYS);
        Instant oldSalaryChangeDate = Instant.now().minus(200, ChronoUnit.DAYS);
        
        return Employee.reconstitute(
            EmployeeId.generate(),
            "John",
            "Doe",
            "john.doe@test.com",
            Position.of("Software Engineer", Level.JUNIOR, DepartmentId.of(DEFAULT_DEPARTMENT_ID)),
            Money.ofUSD(new BigDecimal("75000")),
            oldHireDate,
            oldSalaryChangeDate,
            false,
            null,
            1L
        );
    }
}
