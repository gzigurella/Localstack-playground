package com.hr.analytics.career.domain.model;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Value Object representing a snapshot of an employee's career timeline.
 * 
 * <p>Snapshots are periodic captures of the employee state used to optimize
 * event replay performance. Instead of replaying all events from the beginning,
 * the system can load a snapshot and only replay events that occurred after it.</p>
 * 
 * <h2>Snapshot Strategy:</h2>
 * <ul>
 *   <li>Snapshots are created every N events (configurable, default 50)</li>
 *   <li>Each snapshot captures the complete employee state at that version</li>
 *   <li>Snapshots are stored in PostgreSQL for fast retrieval</li>
 *   <li>Snapshots are backed up to S3 for disaster recovery</li>
 * </ul>
 * 
 * <h2>Usage:</h2>
 * <pre>{@code
 * TimelineSnapshot snapshot = TimelineSnapshot.of(
 *     employeeState,
 *     50,  // events since last snapshot
 *     SnapshotReason.THRESHOLD_REACHED
 * );
 * }</pre>
 */
public final class TimelineSnapshot {

    private final String snapshotId;
    private final String employeeId;
    private final long version;
    private final EmployeeState state;
    private final Instant capturedAt;
    private final int eventsSinceLastSnapshot;
    private final SnapshotReason reason;

    private TimelineSnapshot(Builder builder) {
        this.snapshotId = Objects.requireNonNull(builder.snapshotId, "Snapshot ID cannot be null");
        this.employeeId = Objects.requireNonNull(builder.employeeId, "Employee ID cannot be null");
        this.version = builder.version;
        this.state = Objects.requireNonNull(builder.state, "State cannot be null");
        this.capturedAt = Objects.requireNonNull(builder.capturedAt, "Captured at cannot be null");
        this.eventsSinceLastSnapshot = builder.eventsSinceLastSnapshot;
        this.reason = Objects.requireNonNull(builder.reason, "Reason cannot be null");
    }

    /**
     * Creates a snapshot from an employee state.
     * 
     * @param state the employee state to capture
     * @param eventsSinceLastSnapshot number of events since the last snapshot
     * @param reason the reason for creating this snapshot
     * @return a new TimelineSnapshot
     */
    public static TimelineSnapshot of(
            EmployeeState state,
            int eventsSinceLastSnapshot,
            SnapshotReason reason) {
        
        return builder()
            .snapshotId(UUID.randomUUID().toString())
            .employeeId(state.getEmployeeId())
            .version(state.getVersion())
            .state(state)
            .capturedAt(Instant.now())
            .eventsSinceLastSnapshot(eventsSinceLastSnapshot)
            .reason(reason)
            .build();
    }

    /**
     * Creates a snapshot for an employee at a specific version.
     * 
     * @param employeeId the employee ID
     * @param version the version number
     * @param state the employee state
     * @return a new TimelineSnapshot
     */
    public static TimelineSnapshot forVersion(String employeeId, long version, EmployeeState state) {
        return builder()
            .snapshotId(UUID.randomUUID().toString())
            .employeeId(employeeId)
            .version(version)
            .state(state)
            .capturedAt(Instant.now())
            .eventsSinceLastSnapshot(0)
            .reason(SnapshotReason.MANUAL)
            .build();
    }

    /**
     * Checks if this snapshot should be used for replay optimization.
     * 
     * <p>A snapshot is usable if it's not too old and has a valid state.</p>
     * 
     * @param currentVersion the current version of the aggregate
     * @return true if this snapshot can be used for optimization
     */
    public boolean isUsableFor(long currentVersion) {
        return state.isInitialized() && version > 0 && version <= currentVersion;
    }

    /**
     * Calculates how many events need to be replayed after this snapshot.
     * 
     * @param currentVersion the current version of the aggregate
     * @return the number of events to replay
     */
    public int eventsToReplay(long currentVersion) {
        if (currentVersion <= version) {
            return 0;
        }
        return (int) (currentVersion - version);
    }

    /**
     * Calculates the performance gain from using this snapshot.
     * 
     * @param currentVersion the current version of the aggregate
     * @return the percentage of events saved (0-100)
     */
    public double performanceGain(long currentVersion) {
        if (currentVersion <= 0) {
            return 0.0;
        }
        return (version * 100.0) / currentVersion;
    }

    // Getters

    public String getSnapshotId() {
        return snapshotId;
    }

    public String getEmployeeId() {
        return employeeId;
    }

    public long getVersion() {
        return version;
    }

    public EmployeeState getState() {
        return state;
    }

    public Instant getCapturedAt() {
        return capturedAt;
    }

    public int getEventsSinceLastSnapshot() {
        return eventsSinceLastSnapshot;
    }

    public SnapshotReason getReason() {
        return reason;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        TimelineSnapshot that = (TimelineSnapshot) o;
        return Objects.equals(snapshotId, that.snapshotId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(snapshotId);
    }

    @Override
    public String toString() {
        return String.format(
            "TimelineSnapshot{snapshotId='%s', employeeId='%s', version=%d, capturedAt=%s, reason=%s}",
            snapshotId, employeeId, version, capturedAt, reason
        );
    }

    /**
     * Builder for TimelineSnapshot.
     */
    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private String snapshotId;
        private String employeeId;
        private long version;
        private EmployeeState state;
        private Instant capturedAt;
        private int eventsSinceLastSnapshot;
        private SnapshotReason reason;

        private Builder() {
        }

        public Builder snapshotId(String snapshotId) {
            this.snapshotId = snapshotId;
            return this;
        }

        public Builder employeeId(String employeeId) {
            this.employeeId = employeeId;
            return this;
        }

        public Builder version(long version) {
            this.version = version;
            return this;
        }

        public Builder state(EmployeeState state) {
            this.state = state;
            return this;
        }

        public Builder capturedAt(Instant capturedAt) {
            this.capturedAt = capturedAt;
            return this;
        }

        public Builder eventsSinceLastSnapshot(int eventsSinceLastSnapshot) {
            this.eventsSinceLastSnapshot = eventsSinceLastSnapshot;
            return this;
        }

        public Builder reason(SnapshotReason reason) {
            this.reason = reason;
            return this;
        }

        public TimelineSnapshot build() {
            return new TimelineSnapshot(this);
        }
    }

    /**
     * Enumeration of reasons for creating a snapshot.
     */
    public enum SnapshotReason {
        /** Snapshot created because event threshold was reached */
        THRESHOLD_REACHED,
        
        /** Snapshot created manually by user request */
        MANUAL,
        
        /** Snapshot created during system maintenance */
        SCHEDULED,
        
        /** Snapshot created as part of data migration */
        MIGRATION,
        
        /** Snapshot created before a major state change */
        PRE_CHANGE
    }
}
