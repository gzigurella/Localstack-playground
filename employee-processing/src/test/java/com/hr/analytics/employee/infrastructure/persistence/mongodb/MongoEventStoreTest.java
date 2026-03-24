package com.hr.analytics.employee.infrastructure.persistence.mongodb;

import com.hr.analytics.employee.domain.event.DomainEvent;
import com.hr.analytics.employee.domain.event.EmployeeCreated;
import com.hr.analytics.employee.domain.event.EmployeePromoted;
import com.hr.analytics.employee.domain.event.EmployeeTerminated;
import com.hr.analytics.employee.domain.event.PositionChanged;
import com.hr.analytics.employee.domain.event.SalaryChanged;
import com.hr.analytics.employee.infrastructure.config.InfrastructureProperties;
import com.hr.analytics.employee.infrastructure.exception.OptimisticConcurrencyException;
import com.hr.analytics.employee.infrastructure.exception.PersistenceException;
import com.hr.analytics.employee.infrastructure.serialization.DomainEventSerializer;
import org.bson.Document;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Comprehensive integration tests for MongoEventStore using TestContainers.
 * 
 * <p>Tests cover four main areas:</p>
 * <ul>
 *   <li>Event Persistence - Basic save operations and constraints</li>
 *   <li>Event Retrieval - Loading and querying events</li>
 *   <li>Optimistic Concurrency - Version conflict handling</li>
 *   <li>Performance - Scalability and efficiency tests</li>
 * </ul>
 */
@Disabled("Requires Docker/TestContainers - temporarily disabled")
@DisplayName("MongoEventStore Integration Tests")
class MongoEventStoreTest extends AbstractMongoTest {

    private static final String AGGREGATE_TYPE = "Employee";
    private static final String TEST_COLLECTION = "employee_events";

    private MongoEventStore eventStore;
    private DomainEventSerializer serializer;
    private TestInfrastructureProperties properties;

    @BeforeEach
    void setup() {
        serializer = new DomainEventSerializer();
        properties = new TestInfrastructureProperties();
        eventStore = new MongoEventStore(mongoClient, properties, serializer);
    }

    @AfterEach
    void cleanup() {
        // Additional cleanup specific to this test class
        if (database != null) {
            database.getCollection(TEST_COLLECTION).drop();
        }
    }

    // ==================== Helper Methods ====================

    private String generateAggregateId() {
        return UUID.randomUUID().toString();
    }

    private EmployeeCreated createEmployeeCreatedEvent(String aggregateId) {
        return EmployeeCreated.of(
            aggregateId,
            "John",
            "Doe",
            "john.doe@example.com",
            "Software Engineer",
            "SENIOR",
            "DEPT-001",
            "100000",
            "USD"
        );
    }

    private SalaryChanged createSalaryChangedEvent(String aggregateId, long version, String previousAmount, String newAmount) {
        return SalaryChanged.of(
            aggregateId,
            version,
            previousAmount,
            newAmount,
            "USD",
            Instant.now()
        );
    }

    private EmployeePromoted createEmployeePromotedEvent(String aggregateId, long version) {
        return EmployeePromoted.of(
            aggregateId,
            version,
            "SENIOR",
            "STAFF",
            "Software Engineer",
            "Staff Engineer"
        );
    }

    private PositionChanged createPositionChangedEvent(String aggregateId, long version) {
        return PositionChanged.of(
            aggregateId,
            version,
            "Software Engineer",
            "Senior Software Engineer",
            "DEPT-001",
            "DEPT-002",
            "Department transfer"
        );
    }

    private EmployeeTerminated createEmployeeTerminatedEvent(String aggregateId, long version) {
        return EmployeeTerminated.of(
            aggregateId,
            version,
            Instant.now(),
            "Resignation",
            true
        );
    }

    private List<DomainEvent> createMultipleEvents(String aggregateId, int count) {
        List<DomainEvent> events = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            events.add(createSalaryChangedEvent(
                aggregateId,
                i + 1,
                String.valueOf(100000 + i * 1000),
                String.valueOf(100000 + (i + 1) * 1000)
            ));
        }
        return events;
    }

    // ==================== Nested Test Class 1: EventPersistence ====================

    @Nested
    @DisplayName("Event Persistence Tests")
    class EventPersistence {

        @Test
        @DisplayName("should save and retrieve events in correct order")
        void shouldSaveAndRetrieveEventsInCorrectOrder() {
            // Arrange
            String aggregateId = generateAggregateId();
            EmployeeCreated createdEvent = createEmployeeCreatedEvent(aggregateId);
            SalaryChanged salaryEvent = createSalaryChangedEvent(aggregateId, 2, "100000", "120000");
            EmployeePromoted promotedEvent = createEmployeePromotedEvent(aggregateId, 3);

            // Act
            eventStore.saveEvents(aggregateId, AGGREGATE_TYPE, List.of(createdEvent), 0L);
            eventStore.saveEvents(aggregateId, AGGREGATE_TYPE, List.of(salaryEvent), 1L);
            eventStore.saveEvents(aggregateId, AGGREGATE_TYPE, List.of(promotedEvent), 2L);

            List<DomainEvent> retrievedEvents = eventStore.loadEvents(aggregateId, AGGREGATE_TYPE);

            // Assert
            assertThat(retrievedEvents).hasSize(3);
            assertThat(retrievedEvents.get(0)).isInstanceOf(EmployeeCreated.class);
            assertThat(retrievedEvents.get(1)).isInstanceOf(SalaryChanged.class);
            assertThat(retrievedEvents.get(2)).isInstanceOf(EmployeePromoted.class);
        }

        @Test
        @DisplayName("should increment version on each save")
        void shouldIncrementVersionOnEachSave() {
            // Arrange
            String aggregateId = generateAggregateId();

            // Act & Assert
            assertThat(eventStore.getCurrentVersion(aggregateId, AGGREGATE_TYPE)).isZero();

            eventStore.saveEvents(aggregateId, AGGREGATE_TYPE, 
                List.of(createEmployeeCreatedEvent(aggregateId)), 0L);
            assertThat(eventStore.getCurrentVersion(aggregateId, AGGREGATE_TYPE)).isEqualTo(1L);

            eventStore.saveEvents(aggregateId, AGGREGATE_TYPE, 
                List.of(createSalaryChangedEvent(aggregateId, 2, "100000", "110000")), 1L);
            assertThat(eventStore.getCurrentVersion(aggregateId, AGGREGATE_TYPE)).isEqualTo(2L);

            eventStore.saveEvents(aggregateId, AGGREGATE_TYPE, 
                List.of(createEmployeePromotedEvent(aggregateId, 3)), 2L);
            assertThat(eventStore.getCurrentVersion(aggregateId, AGGREGATE_TYPE)).isEqualTo(3L);
        }

        @Test
        @DisplayName("should throw on duplicate event with same aggregate and version")
        void shouldThrowOnDuplicateEventSameAggregateSameVersion() {
            // Arrange
            String aggregateId = generateAggregateId();
            EmployeeCreated event = createEmployeeCreatedEvent(aggregateId);
            eventStore.saveEvents(aggregateId, AGGREGATE_TYPE, List.of(event), 0L);

            // Act & Assert - Try to save another event with same version expectation
            SalaryChanged newEvent = createSalaryChangedEvent(aggregateId, 2, "100000", "110000");
            
            // The actual version is 1, but we expect 0 - this should throw optimistic concurrency
            assertThatThrownBy(() -> eventStore.saveEvents(aggregateId, AGGREGATE_TYPE, List.of(newEvent), 0L))
                .isInstanceOf(OptimisticConcurrencyException.class)
                .hasMessageContaining(aggregateId);
        }

        @Test
        @DisplayName("should handle empty event list gracefully")
        void shouldHandleEmptyEventList() {
            // Arrange
            String aggregateId = generateAggregateId();

            // Act & Assert - Should not throw
            assertThatCode(() -> eventStore.saveEvents(aggregateId, AGGREGATE_TYPE, Collections.emptyList(), 0L))
                .doesNotThrowAnyException();

            // Version should remain 0
            assertThat(eventStore.getCurrentVersion(aggregateId, AGGREGATE_TYPE)).isZero();
        }

        @Test
        @DisplayName("should store events with different types")
        void shouldStoreEventsWithDifferentTypes() {
            // Arrange
            String aggregateId = generateAggregateId();
            List<DomainEvent> events = List.of(
                createEmployeeCreatedEvent(aggregateId),
                createSalaryChangedEvent(aggregateId, 2, "100000", "120000"),
                createEmployeePromotedEvent(aggregateId, 3),
                createPositionChangedEvent(aggregateId, 4),
                createEmployeeTerminatedEvent(aggregateId, 5)
            );

            // Act
            for (int i = 0; i < events.size(); i++) {
                eventStore.saveEvents(aggregateId, AGGREGATE_TYPE, List.of(events.get(i)), i);
            }

            List<DomainEvent> retrievedEvents = eventStore.loadEvents(aggregateId, AGGREGATE_TYPE);

            // Assert
            assertThat(retrievedEvents).hasSize(5);
            assertThat(retrievedEvents.get(0)).isInstanceOf(EmployeeCreated.class);
            assertThat(retrievedEvents.get(1)).isInstanceOf(SalaryChanged.class);
            assertThat(retrievedEvents.get(2)).isInstanceOf(EmployeePromoted.class);
            assertThat(retrievedEvents.get(3)).isInstanceOf(PositionChanged.class);
            assertThat(retrievedEvents.get(4)).isInstanceOf(EmployeeTerminated.class);
        }

        @Test
        @DisplayName("should store multiple events in single save")
        void shouldStoreMultipleEventsInSingleSave() {
            // Arrange
            String aggregateId = generateAggregateId();
            List<DomainEvent> events = List.of(
                createEmployeeCreatedEvent(aggregateId),
                createSalaryChangedEvent(aggregateId, 2, "100000", "120000"),
                createEmployeePromotedEvent(aggregateId, 3)
            );

            // Act
            eventStore.saveEvents(aggregateId, AGGREGATE_TYPE, events, 0L);

            List<DomainEvent> retrievedEvents = eventStore.loadEvents(aggregateId, AGGREGATE_TYPE);

            // Assert
            assertThat(retrievedEvents).hasSize(3);
            assertThat(eventStore.getCurrentVersion(aggregateId, AGGREGATE_TYPE)).isEqualTo(3L);
        }
    }

    // ==================== Nested Test Class 2: EventRetrieval ====================

    @Nested
    @DisplayName("Event Retrieval Tests")
    class EventRetrieval {

        @Test
        @DisplayName("should retrieve all events for aggregate")
        void shouldRetrieveAllEventsForAggregate() {
            // Arrange
            String aggregateId = generateAggregateId();
            eventStore.saveEvents(aggregateId, AGGREGATE_TYPE, 
                List.of(createEmployeeCreatedEvent(aggregateId)), 0L);
            eventStore.saveEvents(aggregateId, AGGREGATE_TYPE, 
                List.of(createSalaryChangedEvent(aggregateId, 2, "100000", "110000")), 1L);
            eventStore.saveEvents(aggregateId, AGGREGATE_TYPE, 
                List.of(createEmployeePromotedEvent(aggregateId, 3)), 2L);

            // Act
            List<DomainEvent> events = eventStore.loadEvents(aggregateId, AGGREGATE_TYPE);

            // Assert
            assertThat(events).hasSize(3);
        }

        @Test
        @DisplayName("should retrieve events since specific version via current version check")
        void shouldRetrieveEventsSinceSpecificVersion() {
            // Arrange
            String aggregateId = generateAggregateId();
            eventStore.saveEvents(aggregateId, AGGREGATE_TYPE, 
                List.of(createEmployeeCreatedEvent(aggregateId)), 0L);
            eventStore.saveEvents(aggregateId, AGGREGATE_TYPE, 
                List.of(createSalaryChangedEvent(aggregateId, 2, "100000", "110000")), 1L);
            eventStore.saveEvents(aggregateId, AGGREGATE_TYPE, 
                List.of(createEmployeePromotedEvent(aggregateId, 3)), 2L);

            // Act - Get current version to verify
            long currentVersion = eventStore.getCurrentVersion(aggregateId, AGGREGATE_TYPE);

            // Assert
            assertThat(currentVersion).isEqualTo(3L);
            
            // Load all events and verify count
            List<DomainEvent> allEvents = eventStore.loadEvents(aggregateId, AGGREGATE_TYPE);
            assertThat(allEvents).hasSize(3);
        }

        @Test
        @DisplayName("should return empty list for non-existent aggregate")
        void shouldReturnEmptyListForNonExistentAggregate() {
            // Arrange
            String nonExistentId = UUID.randomUUID().toString();

            // Act
            List<DomainEvent> events = eventStore.loadEvents(nonExistentId, AGGREGATE_TYPE);
            long version = eventStore.getCurrentVersion(nonExistentId, AGGREGATE_TYPE);

            // Assert
            assertThat(events).isEmpty();
            assertThat(version).isZero();
        }

        @Test
        @DisplayName("should return events in chronological order")
        void shouldReturnEventsInChronologicalOrder() {
            // Arrange
            String aggregateId = generateAggregateId();
            
            // Create events with slight time differences
            EmployeeCreated event1 = createEmployeeCreatedEvent(aggregateId);
            try { Thread.sleep(10); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            
            SalaryChanged event2 = createSalaryChangedEvent(aggregateId, 2, "100000", "110000");
            try { Thread.sleep(10); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            
            EmployeePromoted event3 = createEmployeePromotedEvent(aggregateId, 3);

            eventStore.saveEvents(aggregateId, AGGREGATE_TYPE, List.of(event1), 0L);
            eventStore.saveEvents(aggregateId, AGGREGATE_TYPE, List.of(event2), 1L);
            eventStore.saveEvents(aggregateId, AGGREGATE_TYPE, List.of(event3), 2L);

            // Act
            List<DomainEvent> events = eventStore.loadEvents(aggregateId, AGGREGATE_TYPE);

            // Assert - Events should be in version order
            assertThat(events).hasSize(3);
            assertThat(events.get(0).eventId()).isEqualTo(event1.eventId());
            assertThat(events.get(1).eventId()).isEqualTo(event2.eventId());
            assertThat(events.get(2).eventId()).isEqualTo(event3.eventId());
        }

        @Test
        @DisplayName("should retrieve events by type through filtering")
        void shouldRetrieveEventsByType() {
            // Arrange
            String aggregateId = generateAggregateId();
            eventStore.saveEvents(aggregateId, AGGREGATE_TYPE, 
                List.of(createEmployeeCreatedEvent(aggregateId)), 0L);
            eventStore.saveEvents(aggregateId, AGGREGATE_TYPE, 
                List.of(createSalaryChangedEvent(aggregateId, 2, "100000", "110000")), 1L);
            eventStore.saveEvents(aggregateId, AGGREGATE_TYPE, 
                List.of(createSalaryChangedEvent(aggregateId, 3, "110000", "120000")), 2L);
            eventStore.saveEvents(aggregateId, AGGREGATE_TYPE, 
                List.of(createEmployeePromotedEvent(aggregateId, 4)), 3L);

            // Act
            List<DomainEvent> allEvents = eventStore.loadEvents(aggregateId, AGGREGATE_TYPE);
            
            // Filter by type
            List<DomainEvent> salaryChangedEvents = allEvents.stream()
                .filter(e -> e instanceof SalaryChanged)
                .toList();

            // Assert
            assertThat(salaryChangedEvents).hasSize(2);
            assertThat(salaryChangedEvents).allMatch(e -> e instanceof SalaryChanged);
        }
    }

    // ==================== Nested Test Class 3: OptimisticConcurrency ====================

    @Nested
    @DisplayName("Optimistic Concurrency Tests")
    class OptimisticConcurrency {

        @Test
        @DisplayName("should throw optimistic concurrency exception on version mismatch")
        void shouldThrowOptimisticConcurrencyExceptionOnVersionMismatch() {
            // Arrange
            String aggregateId = generateAggregateId();
            eventStore.saveEvents(aggregateId, AGGREGATE_TYPE, 
                List.of(createEmployeeCreatedEvent(aggregateId)), 0L);
            eventStore.saveEvents(aggregateId, AGGREGATE_TYPE, 
                List.of(createSalaryChangedEvent(aggregateId, 2, "100000", "110000")), 1L);

            // Act & Assert - Try to save with wrong expected version
            SalaryChanged newEvent = createSalaryChangedEvent(aggregateId, 4, "110000", "120000");
            
            assertThatThrownBy(() -> eventStore.saveEvents(aggregateId, AGGREGATE_TYPE, List.of(newEvent), 0L))
                .isInstanceOf(OptimisticConcurrencyException.class)
                .hasMessageContaining(aggregateId);
        }

        @Test
        @DisplayName("should provide correct version info in exception")
        void shouldProvideCorrectVersionInfoInException() {
            // Arrange
            String aggregateId = generateAggregateId();
            eventStore.saveEvents(aggregateId, AGGREGATE_TYPE, 
                List.of(createEmployeeCreatedEvent(aggregateId)), 0L);
            eventStore.saveEvents(aggregateId, AGGREGATE_TYPE, 
                List.of(createSalaryChangedEvent(aggregateId, 2, "100000", "110000")), 1L);
            eventStore.saveEvents(aggregateId, AGGREGATE_TYPE, 
                List.of(createEmployeePromotedEvent(aggregateId, 3)), 2L);

            // Current version is 3, try to save with expected version 1
            long expectedVersion = 1L;
            SalaryChanged newEvent = createSalaryChangedEvent(aggregateId, 5, "110000", "120000");

            // Act & Assert
            assertThatThrownBy(() -> eventStore.saveEvents(aggregateId, AGGREGATE_TYPE, List.of(newEvent), expectedVersion))
                .isInstanceOf(OptimisticConcurrencyException.class)
                .satisfies(ex -> {
                    OptimisticConcurrencyException ocEx = (OptimisticConcurrencyException) ex;
                    assertThat(ocEx.getAggregateId()).isEqualTo(aggregateId);
                    assertThat(ocEx.getExpectedVersion()).isEqualTo(expectedVersion);
                    assertThat(ocEx.getActualVersion()).isEqualTo(3L);
                });
        }

        @Test
        @DisplayName("should allow retry with correct version")
        void shouldAllowRetryWithCorrectVersion() {
            // Arrange
            String aggregateId = generateAggregateId();
            eventStore.saveEvents(aggregateId, AGGREGATE_TYPE, 
                List.of(createEmployeeCreatedEvent(aggregateId)), 0L);
            eventStore.saveEvents(aggregateId, AGGREGATE_TYPE, 
                List.of(createSalaryChangedEvent(aggregateId, 2, "100000", "110000")), 1L);

            // First attempt with wrong version fails
            long currentVersion = eventStore.getCurrentVersion(aggregateId, AGGREGATE_TYPE);
            
            // Act - Retry with correct version
            SalaryChanged newEvent = createSalaryChangedEvent(aggregateId, 3, "110000", "120000");
            assertThatCode(() -> eventStore.saveEvents(aggregateId, AGGREGATE_TYPE, List.of(newEvent), currentVersion))
                .doesNotThrowAnyException();

            // Assert
            assertThat(eventStore.getCurrentVersion(aggregateId, AGGREGATE_TYPE)).isEqualTo(3L);
        }

        @Test
        @DisplayName("should handle concurrent updates by allowing only one to succeed")
        void shouldHandleConcurrentUpdates() throws InterruptedException {
            // Arrange
            String aggregateId = generateAggregateId();
            eventStore.saveEvents(aggregateId, AGGREGATE_TYPE, 
                List.of(createEmployeeCreatedEvent(aggregateId)), 0L);

            int threadCount = 5;
            ExecutorService executor = Executors.newFixedThreadPool(threadCount);
            CountDownLatch startLatch = new CountDownLatch(1);
            CountDownLatch finishLatch = new CountDownLatch(threadCount);
            AtomicInteger successCount = new AtomicInteger(0);
            AtomicInteger failureCount = new AtomicInteger(0);

            // Act - Multiple threads try to save with same expected version
            for (int i = 0; i < threadCount; i++) {
                final int threadIndex = i;
                executor.submit(() -> {
                    try {
                        startLatch.await(); // Wait for all threads to be ready
                        
                        SalaryChanged event = createSalaryChangedEvent(
                            aggregateId, 
                            2, 
                            "100000", 
                            String.valueOf(110000 + threadIndex * 1000)
                        );
                        
                        try {
                            eventStore.saveEvents(aggregateId, AGGREGATE_TYPE, List.of(event), 1L);
                            successCount.incrementAndGet();
                        } catch (OptimisticConcurrencyException e) {
                            failureCount.incrementAndGet();
                        }
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    } finally {
                        finishLatch.countDown();
                    }
                });
            }

            startLatch.countDown(); // Start all threads
            finishLatch.await(10, TimeUnit.SECONDS);
            executor.shutdown();

            // Assert - Only one should succeed (first one to commit)
            assertThat(successCount.get()).isEqualTo(1);
            assertThat(failureCount.get()).isEqualTo(threadCount - 1);
        }

        @Test
        @DisplayName("should enforce unique constraint on version through optimistic locking")
        void shouldEnforceUniqueConstraintOnVersion() {
            // Arrange
            String aggregateId = generateAggregateId();
            
            // Save initial events
            eventStore.saveEvents(aggregateId, AGGREGATE_TYPE, 
                List.of(createEmployeeCreatedEvent(aggregateId)), 0L);
            eventStore.saveEvents(aggregateId, AGGREGATE_TYPE, 
                List.of(createSalaryChangedEvent(aggregateId, 2, "100000", "110000")), 1L);

            // Act - Try to save with version that's already used (by expecting wrong version)
            EmployeePromoted duplicateEvent = createEmployeePromotedEvent(aggregateId, 2);
            
            // Assert - Should fail because actual version is 2, not 0
            assertThatThrownBy(() -> eventStore.saveEvents(aggregateId, AGGREGATE_TYPE, List.of(duplicateEvent), 0L))
                .isInstanceOf(OptimisticConcurrencyException.class);
            
            // Verify database state is unchanged
            List<DomainEvent> events = eventStore.loadEvents(aggregateId, AGGREGATE_TYPE);
            assertThat(events).hasSize(2);
        }
    }

    // ==================== Nested Test Class 4: Performance ====================

    @Nested
    @DisplayName("Performance Tests")
    class Performance {

        @Test
        @DisplayName("should handle large event lists efficiently")
        void shouldHandleLargeEventListsEfficiently() {
            // Arrange
            String aggregateId = generateAggregateId();
            int eventCount = 1000;
            List<DomainEvent> events = createMultipleEvents(aggregateId, eventCount);

            // Act
            long startTime = System.currentTimeMillis();
            eventStore.saveEvents(aggregateId, AGGREGATE_TYPE, events, 0L);
            long saveDuration = System.currentTimeMillis() - startTime;

            // Assert
            assertThat(eventStore.getCurrentVersion(aggregateId, AGGREGATE_TYPE)).isEqualTo(eventCount);
            assertThat(saveDuration).isLessThan(10000); // Should complete within 10 seconds

            // Verify data integrity
            List<DomainEvent> loadedEvents = eventStore.loadEvents(aggregateId, AGGREGATE_TYPE);
            assertThat(loadedEvents).hasSize(eventCount);
        }

        @Test
        @DisplayName("should retrieve large event history quickly")
        void shouldRetrieveLargeEventHistoryQuickly() {
            // Arrange
            String aggregateId = generateAggregateId();
            int eventCount = 500;
            List<DomainEvent> events = createMultipleEvents(aggregateId, eventCount);
            eventStore.saveEvents(aggregateId, AGGREGATE_TYPE, events, 0L);

            // Act
            long startTime = System.currentTimeMillis();
            List<DomainEvent> loadedEvents = eventStore.loadEvents(aggregateId, AGGREGATE_TYPE);
            long loadDuration = System.currentTimeMillis() - startTime;

            // Assert
            assertThat(loadedEvents).hasSize(eventCount);
            assertThat(loadDuration).isLessThan(5000); // Should load within 5 seconds
        }

        @Test
        @DisplayName("should scale with multiple aggregates")
        void shouldScaleWithMultipleAggregates() {
            // Arrange
            int aggregateCount = 100;
            int eventsPerAggregate = 10;
            List<String> aggregateIds = new ArrayList<>();

            // Act - Create multiple aggregates with events
            long startTime = System.currentTimeMillis();
            
            for (int i = 0; i < aggregateCount; i++) {
                String aggregateId = UUID.randomUUID().toString();
                aggregateIds.add(aggregateId);
                
                List<DomainEvent> events = new ArrayList<>();
                events.add(createEmployeeCreatedEvent(aggregateId));
                
                for (int j = 1; j < eventsPerAggregate; j++) {
                    events.add(createSalaryChangedEvent(
                        aggregateId,
                        j + 1,
                        String.valueOf(100000 + j * 1000),
                        String.valueOf(100000 + (j + 1) * 1000)
                    ));
                }
                
                eventStore.saveEvents(aggregateId, AGGREGATE_TYPE, events, 0L);
            }
            
            long saveDuration = System.currentTimeMillis() - startTime;

            // Assert - All aggregates should be created
            assertThat(saveDuration).isLessThan(30000); // Should complete within 30 seconds

            // Verify random samples
            for (int i = 0; i < 10; i++) {
                String randomId = aggregateIds.get((int) (Math.random() * aggregateIds.size()));
                List<DomainEvent> events = eventStore.loadEvents(randomId, AGGREGATE_TYPE);
                assertThat(events).hasSize(eventsPerAggregate);
            }

            // Verify total count in database
            long totalEvents = database.getCollection(TEST_COLLECTION).countDocuments(new Document());
            assertThat(totalEvents).isEqualTo((long) aggregateCount * eventsPerAggregate);
        }
    }

    // ==================== Test Infrastructure Properties ====================

    /**
     * Test implementation of InfrastructureProperties that uses the test container settings.
     */
    private class TestInfrastructureProperties extends InfrastructureProperties {
        
        @Override
        public String getMongoUri() {
            return getConnectionString();
        }

        @Override
        public String getMongoDatabase() {
            return getDatabaseName();
        }

        @Override
        public String getEventStoreCollection() {
            return TEST_COLLECTION;
        }
    }
}
