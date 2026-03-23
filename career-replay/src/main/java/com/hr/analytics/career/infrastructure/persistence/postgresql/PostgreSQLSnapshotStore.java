package com.hr.analytics.career.infrastructure.persistence.postgresql;

import com.hr.analytics.career.domain.model.EmployeeState;
import com.hr.analytics.career.domain.model.TimelineSnapshot;
import com.hr.analytics.career.infrastructure.config.ReplayProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Logger;

/**
 * PostgreSQL implementation of the snapshot store.
 * 
 * <p>This class manages the persistence of timeline snapshots in PostgreSQL,
 * providing fast retrieval for replay optimization.</p>
 * 
 * <h2>Schema:</h2>
 * <pre>
 * CREATE TABLE IF NOT EXISTS timeline_snapshots (
 *     id SERIAL PRIMARY KEY,
 *     snapshot_id VARCHAR(36) NOT NULL UNIQUE,
 *     employee_id VARCHAR(36) NOT NULL,
 *     version BIGINT NOT NULL,
 *     state_data JSONB NOT NULL,
 *     captured_at TIMESTAMP WITH TIME ZONE NOT NULL,
 *     events_since_last INTEGER NOT NULL DEFAULT 0,
 *     reason VARCHAR(50) NOT NULL,
 *     s3_backup_key VARCHAR(255),
 *     s3_backup_at TIMESTAMP WITH TIME ZONE,
 *     created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
 * );
 * 
 * CREATE INDEX idx_snapshots_employee_id ON timeline_snapshots(employee_id);
 * CREATE INDEX idx_snapshots_employee_version ON timeline_snapshots(employee_id, version DESC);
 * </pre>
 */
@ApplicationScoped
public class PostgreSQLSnapshotStore {

    private static final Logger LOGGER = Logger.getLogger(PostgreSQLSnapshotStore.class.getName());

    private static final String CREATE_TABLE_SQL = """
        CREATE TABLE IF NOT EXISTS timeline_snapshots (
            id SERIAL PRIMARY KEY,
            snapshot_id VARCHAR(36) NOT NULL UNIQUE,
            employee_id VARCHAR(36) NOT NULL,
            version BIGINT NOT NULL,
            state_data JSONB NOT NULL,
            captured_at TIMESTAMP WITH TIME ZONE NOT NULL,
            events_since_last INTEGER NOT NULL DEFAULT 0,
            reason VARCHAR(50) NOT NULL,
            s3_backup_key VARCHAR(255),
            s3_backup_at TIMESTAMP WITH TIME ZONE,
            created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
        )
        """;

    private static final String CREATE_INDEX_SQL = """
        DO $$
        BEGIN
            IF NOT EXISTS (SELECT 1 FROM pg_indexes WHERE indexname = 'idx_snapshots_employee_id') THEN
                CREATE INDEX idx_snapshots_employee_id ON timeline_snapshots(employee_id);
            END IF;
            IF NOT EXISTS (SELECT 1 FROM pg_indexes WHERE indexname = 'idx_snapshots_employee_version') THEN
                CREATE INDEX idx_snapshots_employee_version ON timeline_snapshots(employee_id, version DESC);
            END IF;
        END $$
        """;

    private static final String INSERT_SQL = """
        INSERT INTO timeline_snapshots 
        (snapshot_id, employee_id, version, state_data, captured_at, events_since_last, reason)
        VALUES (?, ?, ?, ?::jsonb, ?, ?, ?)
        ON CONFLICT (snapshot_id) DO UPDATE SET
            state_data = EXCLUDED.state_data,
            captured_at = EXCLUDED.captured_at,
            events_since_last = EXCLUDED.events_since_last
        """;

    private static final String FIND_LATEST_SQL = """
        SELECT snapshot_id, employee_id, version, state_data, captured_at, events_since_last, reason, s3_backup_key
        FROM timeline_snapshots
        WHERE employee_id = ?
        ORDER BY version DESC
        LIMIT 1
        """;

    private static final String FIND_ALL_SQL = """
        SELECT snapshot_id, employee_id, version, state_data, captured_at, events_since_last, reason, s3_backup_key
        FROM timeline_snapshots
        WHERE employee_id = ?
        ORDER BY version DESC
        """;

    private static final String DELETE_OLD_SQL = """
        DELETE FROM timeline_snapshots
        WHERE employee_id = ? AND snapshot_id NOT IN (
            SELECT snapshot_id FROM timeline_snapshots
            WHERE employee_id = ?
            ORDER BY version DESC
            LIMIT ?
        )
        """;

    private static final String UPDATE_S3_BACKUP_SQL = """
        UPDATE timeline_snapshots
        SET s3_backup_key = ?, s3_backup_at = ?
        WHERE snapshot_id = ?
        """;

    private static final String COUNT_SQL = """
        SELECT COUNT(*) FROM timeline_snapshots WHERE employee_id = ?
        """;

    private final DataSource dataSource;
    private final ObjectMapper objectMapper;

    @Inject
    public PostgreSQLSnapshotStore(DataSource dataSource) {
        this.dataSource = dataSource;
        this.objectMapper = createObjectMapper();
    }

    @PostConstruct
    public void initialize() {
        try (Connection conn = dataSource.getConnection();
             PreparedStatement createTable = conn.prepareStatement(CREATE_TABLE_SQL);
             PreparedStatement createIndex = conn.prepareStatement(CREATE_INDEX_SQL)) {
            
            createTable.execute();
            createIndex.execute();
            
            LOGGER.info("PostgreSQL snapshot store initialized");
        } catch (SQLException e) {
            LOGGER.severe("Failed to initialize snapshot store: " + e.getMessage());
            throw new RuntimeException("Failed to initialize snapshot store", e);
        }
    }

    private ObjectMapper createObjectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        return mapper;
    }

    /**
     * Saves a snapshot to the database.
     * 
     * @param snapshot the snapshot to save
     */
    public void save(TimelineSnapshot snapshot) {
        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(INSERT_SQL)) {
            
            String stateJson = objectMapper.writeValueAsString(snapshot.getState());
            
            stmt.setString(1, snapshot.getSnapshotId());
            stmt.setString(2, snapshot.getEmployeeId());
            stmt.setLong(3, snapshot.getVersion());
            stmt.setString(4, stateJson);
            stmt.setTimestamp(5, Timestamp.from(snapshot.getCapturedAt()));
            stmt.setInt(6, snapshot.getEventsSinceLastSnapshot());
            stmt.setString(7, snapshot.getReason().name());
            
            stmt.executeUpdate();
            
            LOGGER.fine("Saved snapshot " + snapshot.getSnapshotId() + " for employee " + snapshot.getEmployeeId());
        } catch (Exception e) {
            LOGGER.severe("Failed to save snapshot: " + e.getMessage());
            throw new RuntimeException("Failed to save snapshot", e);
        }
    }

    /**
     * Gets the latest snapshot for an employee.
     * 
     * @param employeeId the employee ID
     * @return the latest snapshot, or empty if none exists
     */
    public Optional<TimelineSnapshot> findLatest(String employeeId) {
        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(FIND_LATEST_SQL)) {
            
            stmt.setString(1, employeeId);
            
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapToSnapshot(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            LOGGER.severe("Failed to find latest snapshot: " + e.getMessage());
            throw new RuntimeException("Failed to find latest snapshot", e);
        }
    }

    /**
     * Gets all snapshots for an employee.
     * 
     * @param employeeId the employee ID
     * @return list of all snapshots, ordered by version descending
     */
    public List<TimelineSnapshot> findAll(String employeeId) {
        List<TimelineSnapshot> snapshots = new ArrayList<>();
        
        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(FIND_ALL_SQL)) {
            
            stmt.setString(1, employeeId);
            
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    snapshots.add(mapToSnapshot(rs));
                }
            }
            
            return snapshots;
        } catch (SQLException e) {
            LOGGER.severe("Failed to find snapshots: " + e.getMessage());
            throw new RuntimeException("Failed to find snapshots", e);
        }
    }

    /**
     * Deletes old snapshots, keeping only the latest N.
     * 
     * @param employeeId the employee ID
     * @param keepCount the number of snapshots to keep
     * @return the number of snapshots deleted
     */
    public int deleteOldSnapshots(String employeeId, int keepCount) {
        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(DELETE_OLD_SQL)) {
            
            stmt.setString(1, employeeId);
            stmt.setString(2, employeeId);
            stmt.setInt(3, keepCount);
            
            int deleted = stmt.executeUpdate();
            
            if (deleted > 0) {
                LOGGER.fine("Deleted " + deleted + " old snapshots for employee " + employeeId);
            }
            
            return deleted;
        } catch (SQLException e) {
            LOGGER.severe("Failed to delete old snapshots: " + e.getMessage());
            throw new RuntimeException("Failed to delete old snapshots", e);
        }
    }

    /**
     * Updates the S3 backup information for a snapshot.
     * 
     * @param snapshotId the snapshot ID
     * @param s3Key the S3 object key
     */
    public void updateS3BackupInfo(String snapshotId, String s3Key) {
        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(UPDATE_S3_BACKUP_SQL)) {
            
            stmt.setString(1, s3Key);
            stmt.setTimestamp(2, Timestamp.from(Instant.now()));
            stmt.setString(3, snapshotId);
            
            stmt.executeUpdate();
            
            LOGGER.fine("Updated S3 backup info for snapshot " + snapshotId);
        } catch (SQLException e) {
            LOGGER.warning("Failed to update S3 backup info: " + e.getMessage());
        }
    }

    /**
     * Counts the number of snapshots for an employee.
     * 
     * @param employeeId the employee ID
     * @return the count
     */
    public int count(String employeeId) {
        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(COUNT_SQL)) {
            
            stmt.setString(1, employeeId);
            
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
                return 0;
            }
        } catch (SQLException e) {
            LOGGER.severe("Failed to count snapshots: " + e.getMessage());
            return 0;
        }
    }

    private TimelineSnapshot mapToSnapshot(ResultSet rs) throws SQLException {
        try {
            String stateJson = rs.getString("state_data");
            EmployeeState state = objectMapper.readValue(stateJson, EmployeeState.class);
            
            return TimelineSnapshot.builder()
                .snapshotId(rs.getString("snapshot_id"))
                .employeeId(rs.getString("employee_id"))
                .version(rs.getLong("version"))
                .state(state)
                .capturedAt(rs.getTimestamp("captured_at").toInstant())
                .eventsSinceLastSnapshot(rs.getInt("events_since_last"))
                .reason(TimelineSnapshot.SnapshotReason.valueOf(rs.getString("reason")))
                .build();
        } catch (Exception e) {
            throw new SQLException("Failed to map snapshot", e);
        }
    }
}
