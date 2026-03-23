package com.hr.analytics.career.domain.query;

import java.time.Instant;

/**
 * Query to retrieve the complete career timeline for an employee.
 * 
 * <p>This query returns all events in the employee's career history,
 * optionally filtered by time range or version range.</p>
 */
public final class GetTimelineQuery {

    private final String employeeId;
    private final Instant fromTimestamp;
    private final Instant toTimestamp;
    private final Long fromVersion;
    private final Long toVersion;
    private final boolean includeSnapshots;

    private GetTimelineQuery(Builder builder) {
        this.employeeId = builder.employeeId;
        this.fromTimestamp = builder.fromTimestamp;
        this.toTimestamp = builder.toTimestamp;
        this.fromVersion = builder.fromVersion;
        this.toVersion = builder.toVersion;
        this.includeSnapshots = builder.includeSnapshots;
    }

    /**
     * Creates a query for the complete timeline of an employee.
     * 
     * @param employeeId the employee ID
     * @return the query
     */
    public static GetTimelineQuery forEmployee(String employeeId) {
        return builder().employeeId(employeeId).build();
    }

    /**
     * Creates a query for events within a time range.
     * 
     * @param employeeId the employee ID
     * @param from the start timestamp
     * @param to the end timestamp
     * @return the query
     */
    public static GetTimelineQuery forTimeRange(String employeeId, Instant from, Instant to) {
        return builder()
            .employeeId(employeeId)
            .fromTimestamp(from)
            .toTimestamp(to)
            .build();
    }

    /**
     * Creates a query for events within a version range.
     * 
     * @param employeeId the employee ID
     * @param fromVersion the start version
     * @param toVersion the end version
     * @return the query
     */
    public static GetTimelineQuery forVersionRange(String employeeId, long fromVersion, long toVersion) {
        return builder()
            .employeeId(employeeId)
            .fromVersion(fromVersion)
            .toVersion(toVersion)
            .build();
    }

    /**
     * Checks if time range filtering is applied.
     * 
     * @return true if time range is specified
     */
    public boolean hasTimeRange() {
        return fromTimestamp != null || toTimestamp != null;
    }

    /**
     * Checks if version range filtering is applied.
     * 
     * @return true if version range is specified
     */
    public boolean hasVersionRange() {
        return fromVersion != null || toVersion != null;
    }

    // Getters

    public String getEmployeeId() {
        return employeeId;
    }

    public Instant getFromTimestamp() {
        return fromTimestamp;
    }

    public Instant getToTimestamp() {
        return toTimestamp;
    }

    public Long getFromVersion() {
        return fromVersion;
    }

    public Long getToVersion() {
        return toVersion;
    }

    public boolean isIncludeSnapshots() {
        return includeSnapshots;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private String employeeId;
        private Instant fromTimestamp;
        private Instant toTimestamp;
        private Long fromVersion;
        private Long toVersion;
        private boolean includeSnapshots = true;

        private Builder() {
        }

        public Builder employeeId(String employeeId) {
            this.employeeId = employeeId;
            return this;
        }

        public Builder fromTimestamp(Instant fromTimestamp) {
            this.fromTimestamp = fromTimestamp;
            return this;
        }

        public Builder toTimestamp(Instant toTimestamp) {
            this.toTimestamp = toTimestamp;
            return this;
        }

        public Builder fromVersion(Long fromVersion) {
            this.fromVersion = fromVersion;
            return this;
        }

        public Builder toVersion(Long toVersion) {
            this.toVersion = toVersion;
            return this;
        }

        public Builder includeSnapshots(boolean includeSnapshots) {
            this.includeSnapshots = includeSnapshots;
            return this;
        }

        public GetTimelineQuery build() {
            if (employeeId == null || employeeId.isBlank()) {
                throw new IllegalArgumentException("Employee ID is required");
            }
            return new GetTimelineQuery(this);
        }
    }
}
