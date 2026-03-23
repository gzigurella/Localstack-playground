package com.hr.analytics.career.domain.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Aggregate Root representing an employee's career timeline.
 * 
 * <p>The CareerTimeline is the central aggregate for event sourcing and replay
 * functionality. It maintains a chronologically ordered list of timeline events
 * and provides methods for replaying events to reconstruct employee state.</p>
 * 
 * <h2>Responsibilities:</h2>
 * <ul>
 *   <li>Store and manage timeline events chronologically</li>
 *   <li>Replay events to reconstruct state at any point in time</li>
 *   <li>Manage snapshot lifecycle for performance optimization</li>
 *   <li>Track event count for snapshot threshold detection</li>
 * </ul>
 * 
 * <h2>Invariants:</h2>
 * <ul>
 *   <li>Events must be ordered by version/timestamp</li>
 *   <li>Cannot have duplicate events</li>
 *   <li>Snapshots must be for the same employee</li>
 * </ul>
 * 
 * <h2>Usage:</h2>
 * <pre>{@code
 * CareerTimeline timeline = CareerTimeline.create(employeeId);
 * timeline.addEvent(domainEvent);
 * 
 * EmployeeState state = timeline.replayTo(Instant.parse("2024-06-01T00:00:00Z"));
 * 
 * if (timeline.shouldCreateSnapshot(50)) {
 *     TimelineSnapshot snapshot = timeline.createSnapshot();
 * }
 * }</pre>
 */
public final class CareerTimeline {

    private final String employeeId;
    private final List<TimelineEvent> events;
    private TimelineSnapshot latestSnapshot;
    private long currentVersion;

    private CareerTimeline(String employeeId) {
        this.employeeId = Objects.requireNonNull(employeeId, "Employee ID cannot be null");
        this.events = new ArrayList<>();
        this.latestSnapshot = null;
        this.currentVersion = 0L;
    }

    /**
     * Creates a new empty timeline for an employee.
     * 
     * @param employeeId the employee ID
     * @return a new CareerTimeline instance
     */
    public static CareerTimeline create(String employeeId) {
        return new CareerTimeline(employeeId);
    }

    /**
     * Reconstitutes a timeline from existing events and optional snapshot.
     * 
     * @param employeeId the employee ID
     * @param events the list of timeline events
     * @param snapshot the latest snapshot (can be null)
     * @return a CareerTimeline instance with the provided state
     */
    public static CareerTimeline reconstitute(
            String employeeId,
            List<TimelineEvent> events,
            TimelineSnapshot snapshot) {
        
        CareerTimeline timeline = new CareerTimeline(employeeId);
        
        if (events != null) {
            timeline.events.addAll(events);
            timeline.events.sort(Comparator.comparingLong(TimelineEvent::version));
            timeline.currentVersion = events.isEmpty() ? 0 : 
                events.get(events.size() - 1).version();
        }
        
        timeline.latestSnapshot = snapshot;
        
        return timeline;
    }

    /**
     * Adds an event to the timeline.
     * 
     * @param event the timeline event to add
     * @throws NullPointerException if event is null
     * @throws IllegalStateException if event version is not sequential
     */
    public void addEvent(TimelineEvent event) {
        Objects.requireNonNull(event, "Event cannot be null");
        
        if (!event.aggregateId().equals(employeeId)) {
            throw new IllegalArgumentException(
                "Event belongs to different employee: " + event.aggregateId());
        }
        
        // Validate version sequence
        if (event.version() != currentVersion + 1) {
            throw new IllegalStateException(
                String.format("Event version %d is not sequential (expected %d)",
                    event.version(), currentVersion + 1));
        }
        
        events.add(event);
        currentVersion = event.version();
    }

    /**
     * Replays all events to get the current employee state.
     * 
     * @param asOf the timestamp for the state
     * @return the current EmployeeState
     */
    public EmployeeState replayAll(Instant asOf) {
        return replayTo(currentVersion, asOf);
    }

    /**
     * Replays events up to a specific point in time.
     * 
     * @param timestamp the point in time
     * @return the EmployeeState at that point in time
     */
    public EmployeeState replayToTimestamp(Instant timestamp) {
        Objects.requireNonNull(timestamp, "Timestamp cannot be null");
        
        // Find the version at the timestamp
        long targetVersion = events.stream()
            .filter(e -> !e.occurredAt().isAfter(timestamp))
            .mapToLong(TimelineEvent::version)
            .max()
            .orElse(0L);
        
        return replayTo(targetVersion, timestamp);
    }

    /**
     * Replays events up to a specific version.
     * 
     * @param targetVersion the target version
     * @param asOf the as-of timestamp for the state
     * @return the EmployeeState at that version
     */
    public EmployeeState replayTo(long targetVersion, Instant asOf) {
        // Start from snapshot if available and beneficial
        EmployeeState state;
        int startEventIndex;
        
        if (latestSnapshot != null && latestSnapshot.isUsableFor(targetVersion)) {
            state = latestSnapshot.getState();
            startEventIndex = findEventIndexAfterVersion(latestSnapshot.getVersion());
        } else {
            state = EmployeeState.empty(employeeId, asOf);
            startEventIndex = 0;
        }
        
        // Replay events up to target version
        for (int i = startEventIndex; i < events.size(); i++) {
            TimelineEvent event = events.get(i);
            if (event.version() > targetVersion) {
                break;
            }
            state = applyEvent(state, event);
        }
        
        return state;
    }

    /**
     * Checks if a snapshot should be created based on event threshold.
     * 
     * @param threshold the event count threshold
     * @return true if a snapshot should be created
     */
    public boolean shouldCreateSnapshot(int threshold) {
        if (latestSnapshot == null) {
            return events.size() >= threshold;
        }
        
        int eventsSinceSnapshot = (int) (currentVersion - latestSnapshot.getVersion());
        return eventsSinceSnapshot >= threshold;
    }

    /**
     * Creates a snapshot of the current state.
     * 
     * @param reason the reason for creating the snapshot
     * @return a new TimelineSnapshot
     */
    public TimelineSnapshot createSnapshot(TimelineSnapshot.SnapshotReason reason) {
        EmployeeState currentState = replayAll(Instant.now());
        
        int eventsSinceLastSnapshot = latestSnapshot == null ? 
            events.size() : 
            (int) (currentVersion - latestSnapshot.getVersion());
        
        this.latestSnapshot = TimelineSnapshot.of(currentState, eventsSinceLastSnapshot, reason);
        return this.latestSnapshot;
    }

    /**
     * Sets the latest snapshot for this timeline.
     * 
     * @param snapshot the snapshot to set
     */
    public void setSnapshot(TimelineSnapshot snapshot) {
        if (snapshot != null && !snapshot.getEmployeeId().equals(employeeId)) {
            throw new IllegalArgumentException(
                "Snapshot belongs to different employee: " + snapshot.getEmployeeId());
        }
        this.latestSnapshot = snapshot;
    }

    /**
     * Gets all events in the timeline.
     * 
     * @return an unmodifiable list of events
     */
    public List<TimelineEvent> getEvents() {
        return Collections.unmodifiableList(events);
    }

    /**
     * Gets events after a specific version.
     * 
     * @param version the version to start after
     * @return a list of events after the version
     */
    public List<TimelineEvent> getEventsAfter(long version) {
        return events.stream()
            .filter(e -> e.version() > version)
            .toList();
    }

    /**
     * Gets events within a time range.
     * 
     * @param start the start timestamp (inclusive)
     * @param end the end timestamp (exclusive)
     * @return a list of events in the range
     */
    public List<TimelineEvent> getEventsInRange(Instant start, Instant end) {
        return events.stream()
            .filter(e -> !e.occurredAt().isBefore(start) && e.occurredAt().isBefore(end))
            .toList();
    }

    /**
     * Gets the number of events in the timeline.
     * 
     * @return the event count
     */
    public int getEventCount() {
        return events.size();
    }

    /**
     * Gets the current version of the timeline.
     * 
     * @return the current version
     */
    public long getCurrentVersion() {
        return currentVersion;
    }

    /**
     * Gets the employee ID for this timeline.
     * 
     * @return the employee ID
     */
    public String getEmployeeId() {
        return employeeId;
    }

    /**
     * Gets the latest snapshot.
     * 
     * @return the latest snapshot, or empty if none exists
     */
    public Optional<TimelineSnapshot> getLatestSnapshot() {
        return Optional.ofNullable(latestSnapshot);
    }

    /**
     * Checks if the timeline has any events.
     * 
     * @return true if there are events
     */
    public boolean hasEvents() {
        return !events.isEmpty();
    }

    /**
     * Gets the first event timestamp (hire date proxy).
     * 
     * @return the first event timestamp, or empty if no events
     */
    public Optional<Instant> getFirstEventTimestamp() {
        return events.isEmpty() ? Optional.empty() : 
            Optional.of(events.get(0).occurredAt());
    }

    /**
     * Gets the last event timestamp.
     * 
     * @return the last event timestamp, or empty if no events
     */
    public Optional<Instant> getLastEventTimestamp() {
        return events.isEmpty() ? Optional.empty() : 
            Optional.of(events.get(events.size() - 1).occurredAt());
    }

    // Private helper methods

    private int findEventIndexAfterVersion(long version) {
        for (int i = 0; i < events.size(); i++) {
            if (events.get(i).version() > version) {
                return i;
            }
        }
        return events.size();
    }

    private EmployeeState applyEvent(EmployeeState state, TimelineEvent event) {
        return switch (event.eventType()) {
            case "EmployeeCreated" -> applyEmployeeCreated(state, event);
            case "SalaryChanged" -> applySalaryChanged(state, event);
            case "EmployeePromoted" -> applyEmployeePromoted(state, event);
            case "PositionChanged" -> applyPositionChanged(state, event);
            case "EmployeeTerminated" -> applyEmployeeTerminated(state, event);
            default -> state;
        };
    }

    private EmployeeState applyEmployeeCreated(EmployeeState state, TimelineEvent event) {
        var data = event.eventData();
        return EmployeeState.builder()
            .employeeId(state.getEmployeeId())
            .firstName((String) data.get("firstName"))
            .lastName((String) data.get("lastName"))
            .email((String) data.get("email"))
            .positionTitle((String) data.get("positionTitle"))
            .level((String) data.get("level"))
            .departmentId((String) data.get("departmentId"))
            .salaryAmount(parseAmount((String) data.get("salaryAmount")))
            .salaryCurrency((String) data.get("salaryCurrency"))
            .hireDate(event.occurredAt())
            .terminated(false)
            .version(event.version())
            .asOf(state.getAsOf())
            .build();
    }

    private EmployeeState applySalaryChanged(EmployeeState state, TimelineEvent event) {
        var data = event.eventData();
        return EmployeeState.builder()
            .employeeId(state.getEmployeeId())
            .firstName(state.getFirstName())
            .lastName(state.getLastName())
            .email(state.getEmail())
            .positionTitle(state.getPositionTitle())
            .level(state.getLevel())
            .departmentId(state.getDepartmentId())
            .salaryAmount(parseAmount((String) data.get("newSalary")))
            .salaryCurrency((String) data.get("currency"))
            .hireDate(state.getHireDate())
            .lastSalaryChangeDate(event.occurredAt())
            .terminated(state.isTerminated())
            .terminationDate(state.getTerminationDate())
            .version(event.version())
            .asOf(state.getAsOf())
            .build();
    }

    private EmployeeState applyEmployeePromoted(EmployeeState state, TimelineEvent event) {
        var data = event.eventData();
        return EmployeeState.builder()
            .employeeId(state.getEmployeeId())
            .firstName(state.getFirstName())
            .lastName(state.getLastName())
            .email(state.getEmail())
            .positionTitle((String) data.get("newTitle"))
            .level((String) data.get("newLevel"))
            .departmentId(state.getDepartmentId())
            .salaryAmount(state.getSalaryAmount())
            .salaryCurrency(state.getSalaryCurrency())
            .hireDate(state.getHireDate())
            .lastSalaryChangeDate(state.getLastSalaryChangeDate())
            .terminated(state.isTerminated())
            .terminationDate(state.getTerminationDate())
            .version(event.version())
            .asOf(state.getAsOf())
            .build();
    }

    private EmployeeState applyPositionChanged(EmployeeState state, TimelineEvent event) {
        var data = event.eventData();
        return EmployeeState.builder()
            .employeeId(state.getEmployeeId())
            .firstName(state.getFirstName())
            .lastName(state.getLastName())
            .email(state.getEmail())
            .positionTitle((String) data.get("newPositionTitle"))
            .level(state.getLevel())
            .departmentId((String) data.get("newDepartmentId"))
            .salaryAmount(state.getSalaryAmount())
            .salaryCurrency(state.getSalaryCurrency())
            .hireDate(state.getHireDate())
            .lastSalaryChangeDate(state.getLastSalaryChangeDate())
            .terminated(state.isTerminated())
            .terminationDate(state.getTerminationDate())
            .version(event.version())
            .asOf(state.getAsOf())
            .build();
    }

    private EmployeeState applyEmployeeTerminated(EmployeeState state, TimelineEvent event) {
        var data = event.eventData();
        return EmployeeState.builder()
            .employeeId(state.getEmployeeId())
            .firstName(state.getFirstName())
            .lastName(state.getLastName())
            .email(state.getEmail())
            .positionTitle(state.getPositionTitle())
            .level(state.getLevel())
            .departmentId(state.getDepartmentId())
            .salaryAmount(state.getSalaryAmount())
            .salaryCurrency(state.getSalaryCurrency())
            .hireDate(state.getHireDate())
            .lastSalaryChangeDate(state.getLastSalaryChangeDate())
            .terminated(true)
            .terminationDate(event.occurredAt())
            .version(event.version())
            .asOf(state.getAsOf())
            .build();
    }

    private java.math.BigDecimal parseAmount(String amount) {
        if (amount == null || amount.isBlank()) {
            return null;
        }
        try {
            return new java.math.BigDecimal(amount);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        CareerTimeline that = (CareerTimeline) o;
        return Objects.equals(employeeId, that.employeeId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(employeeId);
    }

    @Override
    public String toString() {
        return String.format(
            "CareerTimeline{employeeId='%s', eventCount=%d, version=%d}",
            employeeId, events.size(), currentVersion
        );
    }

    /**
     * Record representing a single event in the timeline.
     */
    public record TimelineEvent(
        String eventId,
        String aggregateId,
        String aggregateType,
        long version,
        String eventType,
        Instant occurredAt,
        java.util.Map<String, Object> eventData
    ) {
        public TimelineEvent {
            Objects.requireNonNull(eventId, "Event ID cannot be null");
            Objects.requireNonNull(aggregateId, "Aggregate ID cannot be null");
            Objects.requireNonNull(eventType, "Event type cannot be null");
            Objects.requireNonNull(occurredAt, "Occurred at cannot be null");
            eventData = eventData != null ? new java.util.HashMap<>(eventData) : new java.util.HashMap<>();
        }
    }
}
