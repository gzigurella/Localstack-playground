package com.hr.analytics.career.domain.service;

import com.hr.analytics.career.domain.model.CareerTimeline;
import com.hr.analytics.career.domain.model.EmployeeState;
import com.hr.analytics.career.domain.model.TimelineSnapshot;

import java.util.List;
import java.util.Optional;

/**
 * Domain service for managing timeline snapshots.
 * 
 * <p>This service handles the creation, storage, and retrieval of snapshots
 * that optimize event replay performance. Snapshots capture the complete
 * employee state at a specific version, reducing the number of events
 * that need to be replayed.</p>
 * 
 * <h2>Snapshot Strategy:</h2>
 * <ul>
 *   <li>Snapshots are created when event count reaches threshold (default 50)</li>
 *   <li>Snapshots are stored in PostgreSQL for fast retrieval</li>
 *   <li>Snapshots are backed up to S3 for durability</li>
 *   <li>Old snapshots are archived after a configurable period</li>
 * </ul>
 * 
 * <h2>Performance Benefits:</h2>
 * <p>With a snapshot threshold of 50 events, replay time is reduced by
 * approximately 98% for employees with 1000+ events, as only the events
 * after the last snapshot need to be replayed.</p>
 */
public interface SnapshotManager {

    /**
     * Gets the latest snapshot for an employee.
     * 
     * @param employeeId the employee ID
     * @return the latest snapshot, or empty if none exists
     */
    Optional<TimelineSnapshot> getLatestSnapshot(String employeeId);

    /**
     * Gets a snapshot at a specific version.
     * 
     * @param employeeId the employee ID
     * @param version the version
     * @return the snapshot, or empty if not found
     */
    Optional<TimelineSnapshot> getSnapshotAtVersion(String employeeId, long version);

    /**
     * Gets all snapshots for an employee.
     * 
     * @param employeeId the employee ID
     * @return a list of all snapshots, ordered by version descending
     */
    List<TimelineSnapshot> getAllSnapshots(String employeeId);

    /**
     * Creates a new snapshot from the current timeline state.
     * 
     * @param timeline the career timeline
     * @param reason the reason for creating the snapshot
     * @return the created snapshot
     */
    TimelineSnapshot createSnapshot(
        CareerTimeline timeline, 
        TimelineSnapshot.SnapshotReason reason
    );

    /**
     * Creates a snapshot if the event threshold is reached.
     * 
     * @param timeline the career timeline
     * @return the created snapshot, or empty if threshold not reached
     */
    Optional<TimelineSnapshot> createSnapshotIfNeeded(CareerTimeline timeline);

    /**
     * Saves a snapshot to persistent storage.
     * 
     * @param snapshot the snapshot to save
     */
    void saveSnapshot(TimelineSnapshot snapshot);

    /**
     * Backs up a snapshot to S3.
     * 
     * @param snapshot the snapshot to backup
     * @return the S3 object key
     */
    String backupToS3(TimelineSnapshot snapshot);

    /**
     * Restores a snapshot from S3.
     * 
     * @param employeeId the employee ID
     * @param snapshotId the snapshot ID
     * @return the restored snapshot
     */
    Optional<TimelineSnapshot> restoreFromS3(String employeeId, String snapshotId);

    /**
     * Deletes old snapshots, keeping only the latest N.
     * 
     * @param employeeId the employee ID
     * @param keepCount the number of snapshots to keep
     * @return the number of snapshots deleted
     */
    int cleanupOldSnapshots(String employeeId, int keepCount);

    /**
     * Gets the snapshot threshold (events between snapshots).
     * 
     * @return the threshold
     */
    int getSnapshotThreshold();

    /**
     * Checks if a snapshot should be created for the given timeline.
     * 
     * @param timeline the career timeline
     * @return true if a snapshot should be created
     */
    boolean shouldCreateSnapshot(CareerTimeline timeline);

    /**
     * Gets snapshot statistics for an employee.
     * 
     * @param employeeId the employee ID
     * @return statistics about snapshots
     */
    SnapshotStats getSnapshotStats(String employeeId);

    /**
     * Statistics about snapshots for an employee.
     */
    record SnapshotStats(
        String employeeId,
        int totalSnapshots,
        long latestSnapshotVersion,
        int eventsSinceLatestSnapshot,
        double estimatedReplaySavings
    ) {
        /**
         * Returns the percentage of events that don't need to be replayed
         * when using the latest snapshot.
         */
        public double getSavingsPercentage() {
            return estimatedReplaySavings;
        }
    }
}
