package com.hr.analytics.career.infrastructure.config;

import jakarta.enterprise.context.ApplicationScoped;

import java.util.logging.Logger;

/**
 * Configuration properties for the Career Replay module.
 * 
 * <p>This class manages all configuration settings for the replay module,
 * including MongoDB, PostgreSQL, S3, and snapshot settings.</p>
 */
@ApplicationScoped
public class ReplayProperties {

    private static final Logger LOGGER = Logger.getLogger(ReplayProperties.class.getName());

    // Default values
    private static final int DEFAULT_SNAPSHOT_THRESHOLD = 50;
    private static final int DEFAULT_MAX_SNAPSHOTS = 10;
    private static final int DEFAULT_QUERY_TIMEOUT_SECONDS = 30;

    // ==================== MongoDB Configuration ====================

    public String getMongoUri() {
        return getEnvOrProperty("mongodb.uri", "MONGODB_URI", 
            "mongodb://localhost:27017");
    }

    public String getMongoHost() {
        return getEnvOrProperty("mongodb.host", "MONGODB_HOST", "localhost");
    }

    public int getMongoPort() {
        return getIntEnvOrProperty("mongodb.port", "MONGODB_PORT", 27017);
    }

    public String getMongoDatabase() {
        return getEnvOrProperty("mongodb.database", "MONGODB_DATABASE", "hr_analytics");
    }

    public String getEventsCollection() {
        return getEnvOrProperty("mongodb.collection.events", "MONGODB_COLLECTION_EVENTS", 
            "employee_events");
    }

    // ==================== PostgreSQL Configuration ====================

    public String getPostgresUrl() {
        return getEnvOrProperty("postgres.url", "POSTGRES_URL", 
            "jdbc:postgresql://localhost:5432/hr_analytics");
    }

    public String getPostgresUsername() {
        return getEnvOrProperty("postgres.username", "POSTGRES_USERNAME", "hr_analytics");
    }

    public String getPostgresPassword() {
        return getEnvOrProperty("postgres.password", "POSTGRES_PASSWORD", "hr_analytics_password");
    }

    public int getPostgresPoolSize() {
        return getIntEnvOrProperty("postgres.pool.size", "POSTGRES_POOL_SIZE", 10);
    }

    public long getPostgresPoolIdleTimeout() {
        return getLongEnvOrProperty("postgres.pool.idle.timeout", "POSTGRES_POOL_IDLE_TIMEOUT", 
            300000L);
    }

    // ==================== S3 Configuration ====================

    public String getS3Bucket() {
        return getEnvOrProperty("s3.bucket", "S3_BUCKET", "employee-snapshots");
    }

    public String getS3Endpoint() {
        return getEnvOrProperty("s3.endpoint", "S3_ENDPOINT", "http://localhost:4566");
    }

    public String getAwsRegion() {
        return getEnvOrProperty("aws.region", "AWS_REGION", "us-east-1");
    }

    public boolean isLocalStackEnabled() {
        return getBooleanEnvOrProperty("localstack.enabled", "LOCALSTACK_ENABLED", true);
    }

    // ==================== Snapshot Configuration ====================

    public int getSnapshotThreshold() {
        return getIntEnvOrProperty("snapshot.threshold", "SNAPSHOT_THRESHOLD", 
            DEFAULT_SNAPSHOT_THRESHOLD);
    }

    public int getMaxSnapshotsToKeep() {
        return getIntEnvOrProperty("snapshot.max.keep", "SNAPSHOT_MAX_KEEP", 
            DEFAULT_MAX_SNAPSHOTS);
    }

    public boolean isSnapshotBackupEnabled() {
        return getBooleanEnvOrProperty("snapshot.backup.enabled", "SNAPSHOT_BACKUP_ENABLED", true);
    }

    // ==================== Query Configuration ====================

    public int getQueryTimeoutSeconds() {
        return getIntEnvOrProperty("query.timeout.seconds", "QUERY_TIMEOUT_SECONDS", 
            DEFAULT_QUERY_TIMEOUT_SECONDS);
    }

    public int getMaxEventsPerQuery() {
        return getIntEnvOrProperty("query.max.events", "QUERY_MAX_EVENTS", 10000);
    }

    // ==================== Helper Methods ====================

    private String getEnvOrProperty(String propertyKey, String envKey, String defaultValue) {
        // Check system property first
        String value = System.getProperty(propertyKey);
        if (value != null && !value.isBlank()) {
            return value;
        }
        
        // Check environment variable
        value = System.getenv(envKey);
        if (value != null && !value.isBlank()) {
            return value;
        }
        
        return defaultValue;
    }

    private int getIntEnvOrProperty(String propertyKey, String envKey, int defaultValue) {
        String value = getEnvOrProperty(propertyKey, envKey, null);
        if (value != null) {
            try {
                return Integer.parseInt(value);
            } catch (NumberFormatException e) {
                LOGGER.warning("Invalid integer value for " + propertyKey + ": " + value);
            }
        }
        return defaultValue;
    }

    private long getLongEnvOrProperty(String propertyKey, String envKey, long defaultValue) {
        String value = getEnvOrProperty(propertyKey, envKey, null);
        if (value != null) {
            try {
                return Long.parseLong(value);
            } catch (NumberFormatException e) {
                LOGGER.warning("Invalid long value for " + propertyKey + ": " + value);
            }
        }
        return defaultValue;
    }

    private boolean getBooleanEnvOrProperty(String propertyKey, String envKey, boolean defaultValue) {
        String value = getEnvOrProperty(propertyKey, envKey, null);
        if (value != null) {
            return Boolean.parseBoolean(value);
        }
        return defaultValue;
    }

    /**
     * Validates the configuration.
     * 
     * @throws IllegalStateException if required configuration is missing
     */
    public void validate() {
        validateRequired("MongoDB URI", getMongoUri());
        validateRequired("MongoDB Database", getMongoDatabase());
        validateRequired("PostgreSQL URL", getPostgresUrl());
        validateRequired("S3 Bucket", getS3Bucket());
        
        LOGGER.info("Career Replay configuration validated successfully");
    }

    private void validateRequired(String name, String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(name + " is required but not configured");
        }
    }

    /**
     * Logs the current configuration.
     */
    public void logConfiguration() {
        LOGGER.info("Career Replay Configuration:");
        LOGGER.info("  MongoDB URI: " + maskSensitive(getMongoUri()));
        LOGGER.info("  MongoDB Database: " + getMongoDatabase());
        LOGGER.info("  PostgreSQL URL: " + maskSensitive(getPostgresUrl()));
        LOGGER.info("  S3 Bucket: " + getS3Bucket());
        LOGGER.info("  S3 Endpoint: " + getS3Endpoint());
        LOGGER.info("  LocalStack Enabled: " + isLocalStackEnabled());
        LOGGER.info("  Snapshot Threshold: " + getSnapshotThreshold());
        LOGGER.info("  Max Snapshots to Keep: " + getMaxSnapshotsToKeep());
        LOGGER.info("  Snapshot Backup Enabled: " + isSnapshotBackupEnabled());
    }

    private String maskSensitive(String value) {
        if (value == null || value.length() < 10) {
            return "***";
        }
        if (value.contains("password=") || value.contains("Password=")) {
            return value.substring(0, value.indexOf("password=") + 9) + "***";
        }
        if (value.contains("@")) {
            int atIndex = value.indexOf("@");
            int protocolEnd = value.indexOf("://") + 3;
            if (protocolEnd > 2 && atIndex > protocolEnd) {
                return value.substring(0, protocolEnd) + "***@" + value.substring(atIndex);
            }
        }
        return value;
    }
}
