package com.hr.analytics.career.domain.service;

import com.hr.analytics.career.domain.model.CareerTimeline;
import com.hr.analytics.career.domain.model.EmployeeState;
import com.hr.analytics.career.domain.model.TimelineSnapshot;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Domain service for replaying events and reconstructing employee state.
 * 
 * <p>This service encapsulates the core event sourcing replay logic,
 * providing methods to reconstruct employee state at any point in time
 * by replaying domain events from the event store.</p>
 * 
 * <h2>Core Capabilities:</h2>
 * <ul>
 *   <li>Load timeline from event store</li>
 *   <li>Replay events to reconstruct state</li>
 *   <li>Optimize replay using snapshots</li>
 *   <li>Query state at any point in time</li>
 * </ul>
 * 
 * <h2>Performance Optimization:</h2>
 * <p>The service uses snapshots to optimize replay performance. Instead of
 * replaying all events from the beginning, it loads the latest snapshot
 * and only replays events that occurred after the snapshot was taken.</p>
 */
public interface TimelineReplayService {

    /**
     * Loads the complete timeline for an employee.
     * 
     * @param employeeId the employee ID
     * @return the career timeline
     * @throws TimelineNotFoundException if no events exist for the employee
     */
    CareerTimeline loadTimeline(String employeeId);

    /**
     * Replays all events and returns the current employee state.
     * 
     * @param employeeId the employee ID
     * @return the current employee state
     * @throws TimelineNotFoundException if no events exist for the employee
     */
    EmployeeState replayCurrentState(String employeeId);

    /**
     * Replays events up to a specific point in time.
     * 
     * @param employeeId the employee ID
     * @param asOf the point in time
     * @return the employee state at that point in time
     * @throws TimelineNotFoundException if no events exist for the employee
     */
    EmployeeState replayStateAt(String employeeId, Instant asOf);

    /**
     * Replays events up to a specific version.
     * 
     * @param employeeId the employee ID
     * @param version the target version
     * @return the employee state at that version
     * @throws TimelineNotFoundException if no events exist for the employee
     */
    EmployeeState replayStateAtVersion(String employeeId, long version);

    /**
     * Gets the event history for an employee.
     * 
     * @param employeeId the employee ID
     * @return a list of timeline events
     */
    List<CareerTimeline.TimelineEvent> getEventHistory(String employeeId);

    /**
     * Gets events within a time range.
     * 
     * @param employeeId the employee ID
     * @param start the start timestamp (inclusive)
     * @param end the end timestamp (exclusive)
     * @return a list of events in the range
     */
    List<CareerTimeline.TimelineEvent> getEventsInRange(
        String employeeId, 
        Instant start, 
        Instant end
    );

    /**
     * Gets statistics about an employee's timeline.
     * 
     * @param employeeId the employee ID
     * @return a map of statistics (eventCount, currentVersion, etc.)
     */
    Map<String, Object> getTimelineStats(String employeeId);

    /**
     * Checks if a timeline exists for an employee.
     * 
     * @param employeeId the employee ID
     * @return true if timeline exists
     */
    boolean timelineExists(String employeeId);

    /**
     * Gets the latest snapshot for an employee.
     * 
     * @param employeeId the employee ID
     * @return the latest snapshot, or empty if none exists
     */
    Optional<TimelineSnapshot> getLatestSnapshot(String employeeId);

    /**
     * Exception thrown when a timeline is not found.
     */
    class TimelineNotFoundException extends RuntimeException {
        private final String employeeId;

        public TimelineNotFoundException(String employeeId) {
            super("Timeline not found for employee: " + employeeId);
            this.employeeId = employeeId;
        }

        public String getEmployeeId() {
            return employeeId;
        }
    }
}
