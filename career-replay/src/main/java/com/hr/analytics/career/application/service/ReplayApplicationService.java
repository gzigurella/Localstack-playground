package com.hr.analytics.career.application.service;

import com.hr.analytics.career.domain.model.CareerTimeline;
import com.hr.analytics.career.domain.model.EmployeeState;
import com.hr.analytics.career.domain.model.TimelineSnapshot;
import com.hr.analytics.career.domain.service.SnapshotManager;
import com.hr.analytics.career.domain.service.TimelineReplayService;
import com.hr.analytics.career.infrastructure.config.ReplayProperties;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Logger;

/**
 * Application service for career replay operations.
 * 
 * <p>This service orchestrates the replay of domain events and snapshot
 * management, providing a unified API for timeline queries and state
 * reconstruction.</p>
 * 
 * <h2>Key Operations:</h2>
 * <ul>
 *   <li>Replay events to reconstruct employee state</li>
 *   <li>Create snapshots for performance optimization</li>
 *   <li>Query timeline and state at any point in time</li>
 *   <li>Manage snapshot lifecycle</li>
 * </ul>
 */
@ApplicationScoped
public class ReplayApplicationService {

    private static final Logger LOGGER = Logger.getLogger(ReplayApplicationService.class.getName());

    private final TimelineReplayService replayService;
    private final SnapshotManager snapshotManager;
    private final ReplayProperties properties;

    @Inject
    public ReplayApplicationService(
            TimelineReplayService replayService,
            SnapshotManager snapshotManager,
            ReplayProperties properties) {
        this.replayService = replayService;
        this.snapshotManager = snapshotManager;
        this.properties = properties;
    }

    /**
     * Gets the complete timeline for an employee.
     * 
     * @param employeeId the employee ID
     * @return the career timeline
     */
    public CareerTimeline getTimeline(String employeeId) {
        LOGGER.info("Getting timeline for employee: " + employeeId);
        return replayService.loadTimeline(employeeId);
    }

    /**
     * Gets the timeline with events in a time range.
     * 
     * @param employeeId the employee ID
     * @param from the start timestamp
     * @param to the end timestamp
     * @return the timeline with filtered events
     */
    public CareerTimeline getTimelineInRange(String employeeId, Instant from, Instant to) {
        LOGGER.info("Getting timeline for employee " + employeeId + " from " + from + " to " + to);
        CareerTimeline timeline = replayService.loadTimeline(employeeId);
        // The filtering is done at the handler level
        return timeline;
    }

    /**
     * Gets the current employee state.
     * 
     * @param employeeId the employee ID
     * @return the current employee state
     */
    public EmployeeState getCurrentState(String employeeId) {
        LOGGER.info("Getting current state for employee: " + employeeId);
        return replayService.replayCurrentState(employeeId);
    }

    /**
     * Gets the employee state at a specific point in time.
     * 
     * @param employeeId the employee ID
     * @param asOf the timestamp
     * @return the employee state at that time
     */
    public EmployeeState getStateAt(String employeeId, Instant asOf) {
        LOGGER.info("Getting state for employee " + employeeId + " as of " + asOf);
        return replayService.replayStateAt(employeeId, asOf);
    }

    /**
     * Gets the employee state at a specific version.
     * 
     * @param employeeId the employee ID
     * @param version the version
     * @return the employee state at that version
     */
    public EmployeeState getStateAtVersion(String employeeId, long version) {
        LOGGER.info("Getting state for employee " + employeeId + " at version " + version);
        return replayService.replayStateAtVersion(employeeId, version);
    }

    /**
     * Triggers a full replay for an employee.
     * 
     * <p>This operation replays all events from the beginning, bypassing
     * any cached state. Useful for validation or debugging.</p>
     * 
     * @param employeeId the employee ID
     * @return the replayed employee state
     */
    public EmployeeState triggerFullReplay(String employeeId) {
        LOGGER.info("Triggering full replay for employee: " + employeeId);
        
        CareerTimeline timeline = replayService.loadTimeline(employeeId);
        EmployeeState state = timeline.replayAll(Instant.now());
        
        LOGGER.info("Full replay completed for employee " + employeeId + 
            " with " + timeline.getEventCount() + " events");
        
        return state;
    }

    /**
     * Creates a new snapshot for an employee.
     * 
     * @param employeeId the employee ID
     * @return the created snapshot
     */
    public TimelineSnapshot createSnapshot(String employeeId) {
        return createSnapshot(employeeId, TimelineSnapshot.SnapshotReason.MANUAL);
    }

    /**
     * Creates a new snapshot with a specific reason.
     * 
     * @param employeeId the employee ID
     * @param reason the reason for the snapshot
     * @return the created snapshot
     */
    public TimelineSnapshot createSnapshot(String employeeId, TimelineSnapshot.SnapshotReason reason) {
        LOGGER.info("Creating snapshot for employee: " + employeeId);
        
        CareerTimeline timeline = replayService.loadTimeline(employeeId);
        TimelineSnapshot snapshot = snapshotManager.createSnapshot(timeline, reason);
        
        // Save to PostgreSQL
        snapshotManager.saveSnapshot(snapshot);
        
        // Backup to S3
        try {
            String s3Key = snapshotManager.backupToS3(snapshot);
            LOGGER.info("Snapshot backed up to S3: " + s3Key);
        } catch (Exception e) {
            LOGGER.warning("Failed to backup snapshot to S3: " + e.getMessage());
            // Don't fail the operation if S3 backup fails
        }
        
        return snapshot;
    }

    /**
     * Creates snapshots for all employees that need one.
     * 
     * @return the number of snapshots created
     */
    public int createSnapshotsIfNeeded() {
        LOGGER.info("Checking for employees that need snapshots");
        
        // This would typically iterate over all employees and check
        // if they need a snapshot. For now, return 0 as this is
        // typically handled by a scheduled job.
        return 0;
    }

    /**
     * Gets the latest snapshot for an employee.
     * 
     * @param employeeId the employee ID
     * @return the latest snapshot, or empty if none
     */
    public Optional<TimelineSnapshot> getLatestSnapshot(String employeeId) {
        return snapshotManager.getLatestSnapshot(employeeId);
    }

    /**
     * Gets all snapshots for an employee.
     * 
     * @param employeeId the employee ID
     * @return list of all snapshots
     */
    public List<TimelineSnapshot> getAllSnapshots(String employeeId) {
        return snapshotManager.getAllSnapshots(employeeId);
    }

    /**
     * Gets timeline statistics for an employee.
     * 
     * @param employeeId the employee ID
     * @return statistics map
     */
    public Map<String, Object> getTimelineStats(String employeeId) {
        return replayService.getTimelineStats(employeeId);
    }

    /**
     * Gets snapshot statistics for an employee.
     * 
     * @param employeeId the employee ID
     * @return snapshot statistics
     */
    public SnapshotManager.SnapshotStats getSnapshotStats(String employeeId) {
        return snapshotManager.getSnapshotStats(employeeId);
    }

    /**
     * Cleans up old snapshots for an employee.
     * 
     * @param employeeId the employee ID
     * @return the number of snapshots deleted
     */
    public int cleanupSnapshots(String employeeId) {
        return snapshotManager.cleanupOldSnapshots(employeeId, properties.getMaxSnapshotsToKeep());
    }

    /**
     * Checks if a timeline exists for an employee.
     * 
     * @param employeeId the employee ID
     * @return true if timeline exists
     */
    public boolean timelineExists(String employeeId) {
        return replayService.timelineExists(employeeId);
    }

    /**
     * Gets the event history for an employee.
     * 
     * @param employeeId the employee ID
     * @return list of timeline events
     */
    public List<CareerTimeline.TimelineEvent> getEventHistory(String employeeId) {
        return replayService.getEventHistory(employeeId);
    }

    /**
     * Gets events within a time range.
     * 
     * @param employeeId the employee ID
     * @param start the start timestamp
     * @param end the end timestamp
     * @return list of events in the range
     */
    public List<CareerTimeline.TimelineEvent> getEventsInRange(
            String employeeId, 
            Instant start, 
            Instant end) {
        return replayService.getEventsInRange(employeeId, start, end);
    }
}
