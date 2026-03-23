package com.hr.analytics.career.domain.query;

import java.time.Instant;
import java.util.Objects;

/**
 * Query to retrieve the employee state at a specific point in time.
 * 
 * <p>This query triggers event replay up to the specified timestamp
 * or version, reconstructing the employee state as it existed at that
 * moment in time.</p>
 * 
 * <h2>Query Options:</h2>
 * <ul>
 *   <li>asOf - Replay up to this timestamp</li>
 *   <li>atVersion - Replay up to this version</li>
 * </ul>
 * 
 * <p>Only one of asOf or atVersion should be specified. If both are
 * provided, asOf takes precedence.</p>
 */
public final class GetStateAtQuery {

    private final String employeeId;
    private final Instant asOf;
    private final Long atVersion;
    private final boolean includeMetadata;

    private GetStateAtQuery(Builder builder) {
        this.employeeId = builder.employeeId;
        this.asOf = builder.asOf;
        this.atVersion = builder.atVersion;
        this.includeMetadata = builder.includeMetadata;
    }

    /**
     * Creates a query for the current employee state.
     * 
     * @param employeeId the employee ID
     * @return the query
     */
    public static GetStateAtQuery current(String employeeId) {
        return builder()
            .employeeId(employeeId)
            .asOf(Instant.now())
            .build();
    }

    /**
     * Creates a query for the state at a specific timestamp.
     * 
     * @param employeeId the employee ID
     * @param asOf the timestamp
     * @return the query
     */
    public static GetStateAtQuery atTimestamp(String employeeId, Instant asOf) {
        return builder()
            .employeeId(employeeId)
            .asOf(asOf)
            .build();
    }

    /**
     * Creates a query for the state at a specific version.
     * 
     * @param employeeId the employee ID
     * @param version the version
     * @return the query
     */
    public static GetStateAtQuery atVersion(String employeeId, long version) {
        return builder()
            .employeeId(employeeId)
            .atVersion(version)
            .build();
    }

    /**
     * Checks if this is a point-in-time query (asOf is specified).
     * 
     * @return true if asOf is specified
     */
    public boolean isPointInTimeQuery() {
        return asOf != null;
    }

    /**
     * Checks if this is a version-based query.
     * 
     * @return true if atVersion is specified
     */
    public boolean isVersionQuery() {
        return atVersion != null;
    }

    /**
     * Checks if this is a current state query (no specific time/version).
     * 
     * @return true if neither asOf nor atVersion is specified
     */
    public boolean isCurrentQuery() {
        return asOf == null && atVersion == null;
    }

    // Getters

    public String getEmployeeId() {
        return employeeId;
    }

    public Instant getAsOf() {
        return asOf;
    }

    public Long getAtVersion() {
        return atVersion;
    }

    public boolean isIncludeMetadata() {
        return includeMetadata;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private String employeeId;
        private Instant asOf;
        private Long atVersion;
        private boolean includeMetadata = true;

        private Builder() {
        }

        public Builder employeeId(String employeeId) {
            this.employeeId = employeeId;
            return this;
        }

        public Builder asOf(Instant asOf) {
            this.asOf = asOf;
            return this;
        }

        public Builder atVersion(Long atVersion) {
            this.atVersion = atVersion;
            return this;
        }

        public Builder includeMetadata(boolean includeMetadata) {
            this.includeMetadata = includeMetadata;
            return this;
        }

        public GetStateAtQuery build() {
            if (employeeId == null || employeeId.isBlank()) {
                throw new IllegalArgumentException("Employee ID is required");
            }
            return new GetStateAtQuery(this);
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        GetStateAtQuery that = (GetStateAtQuery) o;
        return Objects.equals(employeeId, that.employeeId) &&
               Objects.equals(asOf, that.asOf) &&
               Objects.equals(atVersion, that.atVersion);
    }

    @Override
    public int hashCode() {
        return Objects.hash(employeeId, asOf, atVersion);
    }

    @Override
    public String toString() {
        return String.format(
            "GetStateAtQuery{employeeId='%s', asOf=%s, atVersion=%s}",
            employeeId, asOf, atVersion
        );
    }
}
