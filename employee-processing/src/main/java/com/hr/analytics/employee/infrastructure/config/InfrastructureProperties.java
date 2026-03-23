package com.hr.analytics.employee.infrastructure.config;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.util.Objects;
import java.util.Optional;
import java.util.logging.Logger;

/**
 * Infrastructure configuration properties using MicroProfile Config.
 * 
 * <p>This class provides type-safe access to all infrastructure configuration
 * values needed by the employee-processing module. It uses MicroProfile Config
 * for environment variable injection with sensible defaults for local development.</p>
 * 
 * <p>Configuration can be provided via:</p>
 * <ul>
 *   <li>Environment variables (highest priority)</li>
 *   <li>System properties</li>
 *   <li>application.properties file (lowest priority)</li>
 * </ul>
 * 
 * <p>For local development with LocalStack, use:</p>
 * <pre>
 * # MongoDB (local)
 * MONGODB_URI=mongodb://localhost:27017
 * MONGODB_DATABASE=employee_db
 * 
 * # PostgreSQL (local)
 * POSTGRESQL_URL=jdbc:postgresql://localhost:5432/postgres
 * POSTGRESQL_USERNAME=postgres
 * POSTGRESQL_PASSWORD=postgres
 * POSTGRESQL_SCHEMA=public
 * 
 * # LocalStack SQS
 * LOCALSTACK_ENDPOINT=http://localhost:4566
 * SQS_QUEUE_URL=http://localhost:4566/000000000000/employee-events
 * </pre>
 */
@ApplicationScoped
public class InfrastructureProperties {

    private static final Logger LOGGER = Logger.getLogger(InfrastructureProperties.class.getName());

    // ==================== MongoDB Configuration ====================

    /**
     * Gets the MongoDB connection URI.
     * Default: mongodb://localhost:27017
     */
    public String getMongoUri() {
        String uri = System.getProperty("mongodb.uri");
        if (uri != null && !uri.isBlank()) {
            return uri;
        }
        uri = System.getenv("MONGODB_URI");
        if (uri != null && !uri.isBlank()) {
            return uri;
        }
        return "mongodb://localhost:27017";
    }

    
    /**
     * Gets the MongoDB database name.
     * Default: employee_db
     */
    public String getMongoDatabase() {
        String database = System.getProperty("mongodb.database");
        if (database != null && !database.isBlank()) {
            return database;
        }
        database = System.getenv("MONGODB_DATABASE");
        if (database != null && !database.isBlank()) {
            return database;
        }
        return "employee_db";
    }

    
    /**
     * Gets the MongoDB event store collection name.
     * Default: employee_events
     */
    public String getEventStoreCollection() {
        String collection = System.getProperty("mongodb.collection.events");
        if (collection != null && !collection.isBlank()) {
            return collection;
        }
        collection = System.getenv("MONGODB_COLLECTION_EVENTS");
        if (collection != null && !collection.isBlank()) {
            return collection;
        }
        return "employee_events";
    }
    
    /**
     * Gets the MongoDB outbox collection name.
     * Default: event_outbox
     */
    public String getOutboxCollection() {
        String collection = System.getProperty("mongodb.collection.outbox");
        if (collection != null && !collection.isBlank()) {
            return collection;
        }
        collection = System.getenv("MONGODB_COLLECTION_OUTBOX");
        if (collection != null && !collection.isBlank()) {
            return collection;
        }
        return "event_outbox";
    }

    // ==================== PostgreSQL Configuration ====================

    /**
     * Gets the PostgreSQL connection URL.
     * Default: jdbc:postgresql://localhost:5432/postgres
     */
    public String getPostgresUrl() {
        String url = System.getProperty("postgresql.url");
        if (url != null && !url.isBlank()) {
            return url;
        }
        url = System.getenv("POSTGRESQL_URL");
        if (url != null && !url.isBlank()) {
            return url;
        }
        return "jdbc:postgresql://localhost:5432/postgres";
    }
    
    /**
     * Gets the PostgreSQL username.
     * Default: postgres
     */
    public String getPostgresUsername() {
        String username = System.getProperty("postgresql.username");
        if (username != null && !username.isBlank()) {
            return username;
        }
        username = System.getenv("POSTGRESQL_USERNAME");
        if (username != null && !username.isBlank()) {
            return username;
        }
        return "postgres";
    }
    
    /**
     * Gets the PostgreSQL password.
     * Default: postgres
     */
    public String getPostgresPassword() {
        String password = System.getProperty("postgresql.password");
        if (password != null && !password.isBlank()) {
            return password;
        }
        password = System.getenv("POSTGRESQL_PASSWORD");
        if (password != null && !password.isBlank()) {
            return password;
        }
        return "postgres";
    }
    
    /**
     * Gets the PostgreSQL schema name.
     * Default: public
     */
    public String getPostgresSchema() {
        String schema = System.getProperty("postgresql.schema");
        if (schema != null && !schema.isBlank()) {
            return schema;
        }
        schema = System.getenv("POSTGRESQL_SCHEMA");
        if (schema != null && !schema.isBlank()) {
            return schema;
        }
        return "public";
    }
    
    /**
     * Gets the PostgreSQL connection pool size.
     * Default: 10
     */
    public int getPostgresPoolSize() {
        String poolSize = System.getProperty("postgresql.pool.size");
        if (poolSize != null && !poolSize.isBlank()) {
            try {
                return Integer.parseInt(poolSize);
            } catch (NumberFormatException e) {
                LOGGER.warning("Invalid postgresql.pool.size value: " + poolSize + ", using default: 10");
            }
        }
        poolSize = System.getenv("POSTGRESQL_POOL_SIZE");
        if (poolSize != null && !poolSize.isBlank()) {
            try {
                return Integer.parseInt(poolSize);
            } catch (NumberFormatException e) {
                LOGGER.warning("Invalid POSTGRESQL_POOL_SIZE value: " + poolSize + ", using default: 10");
            }
        }
        return 10;
    }
    
    // ==================== SQS Configuration ====================

    /**
     * Gets the SQS queue URL for event publishing.
     * Default: http://localhost:4566/000000000000/employee-events
     */
    public String getSqsQueueUrl() {
        String queueUrl = System.getProperty("sqs.queue.url");
        if (queueUrl != null && !queueUrl.isBlank()) {
            return queueUrl;
        }
        queueUrl = System.getenv("SQS_QUEUE_URL");
        if (queueUrl != null && !queueUrl.isBlank()) {
            return queueUrl;
        }
        return "http://localhost:4566/000000000000/employee-events";
    }
    
    /**
     * Gets the LocalStack endpoint URL.
     * Default: http://localhost:4566
     */
    public String getLocalStackEndpoint() {
        String endpoint = System.getProperty("localstack.endpoint");
        if (endpoint != null && !endpoint.isBlank()) {
            return endpoint;
        }
        endpoint = System.getenv("LOCALSTACK_ENDPOINT");
        if (endpoint != null && !endpoint.isBlank()) {
            return endpoint;
        }
        return "http://localhost:4566";
    }
    
    /**
     * Checks if LocalStack mode is enabled.
     * When true, SQS client will use LocalStack endpoint instead of AWS.
     * Default: true (for local development)
     */
    public boolean isLocalStackEnabled() {
        String enabled = System.getProperty("localstack.enabled");
        if (enabled != null && !enabled.isBlank()) {
            return Boolean.parseBoolean(enabled);
        }
        enabled = System.getenv("LOCALSTACK_ENABLED");
        if (enabled != null && !enabled.isBlank()) {
            return Boolean.parseBoolean(enabled);
        }
        return true;
    }
    
    // ==================== Event Store Configuration ====================

    /**
     * Gets the snapshot threshold for event sourcing.
     * When an aggregate has more than this many events, a snapshot should be created.
     * Default: 100
     */
    public int getSnapshotThreshold() {
        String threshold = System.getProperty("eventstore.snapshot.threshold");
        if (threshold != null && !threshold.isBlank()) {
            try {
                return Integer.parseInt(threshold);
            } catch (NumberFormatException e) {
                LOGGER.warning("Invalid eventstore.snapshot.threshold value: " + threshold + ", using default: 100");
            }
        }
        threshold = System.getenv("EVENTSTORE_SNAPSHOT_THRESHOLD");
        if (threshold != null && !threshold.isBlank()) {
            try {
                return Integer.parseInt(threshold);
            } catch (NumberFormatException e) {
                LOGGER.warning("Invalid EVENTSTORE_SNAPSHOT_THRESHOLD value: " + threshold + ", using default: 100");
            }
        }
        return 100;
    }
    
    /**
     * Gets the batch size for event loading.
     * Default: 100
     */
    public int getEventBatchSize() {
        String batchSize = System.getProperty("eventstore.batch.size");
        if (batchSize != null && !batchSize.isBlank()) {
            try {
                return Integer.parseInt(batchSize);
            } catch (NumberFormatException e) {
                LOGGER.warning("Invalid eventstore.batch.size value: " + batchSize + ", using default: 100");
            }
        }
        batchSize = System.getenv("EVENTSTORE_BATCH_SIZE");
        if (batchSize != null && !batchSize.isBlank()) {
            try {
                return Integer.parseInt(batchSize);
            } catch (NumberFormatException e) {
                LOGGER.warning("Invalid EVENTSTORE_BATCH_SIZE value: " + batchSize + ", using default: 100");
            }
        }
        return 100;
    }
    
    // ==================== Resilience Configuration ====================

    /**
     * Checks if circuit breaker is enabled.
     * Default: true
     */
    public boolean isCircuitBreakerEnabled() {
        String enabled = System.getProperty("resilience.circuit.breaker.enabled");
        if (enabled != null && !enabled.isBlank()) {
            return Boolean.parseBoolean(enabled);
        }
        enabled = System.getenv("RESILIENCE_CIRCUIT_BREAKER_ENABLED");
        if (enabled != null && !enabled.isBlank()) {
            return Boolean.parseBoolean(enabled);
        }
        return true;
    }
    
    /**
     * Gets the maximum retry attempts for operations.
     * Default: 3
     */
    public int getMaxRetryAttempts() {
        String attempts = System.getProperty("resilience.retry.max.attempts");
        if (attempts != null && !attempts.isBlank()) {
            try {
                return Integer.parseInt(attempts);
            } catch (NumberFormatException e) {
                LOGGER.warning("Invalid resilience.retry.max.attempts value: " + attempts + ", using default: 3");
            }
        }
        attempts = System.getenv("RESILIENCE_RETRY_MAX_ATTEMPTS");
        if (attempts != null && !attempts.isBlank()) {
            try {
                return Integer.parseInt(attempts);
            } catch (NumberFormatException e) {
                LOGGER.warning("Invalid RESILIENCE_RETRY_MAX_ATTEMPTS value: " + attempts + ", using default: 3");
            }
        }
        return 3;
    }
    
    /**
     * Gets the retry wait duration in milliseconds.
     * Default: 500ms
     */
    public long getRetryWaitDurationMs() {
        String duration = System.getProperty("resilience.retry.wait.duration");
        if (duration != null && !duration.isBlank()) {
            return parseDuration(duration);
        }
        duration = System.getenv("RESILIENCE_RETRY_WAIT_DURATION");
        if (duration != null && !duration.isBlank()) {
            return parseDuration(duration);
        }
        return 500L;
    }
    
    /**
     * Parses a duration string (e.g., "500ms", "1s", "1000ms") to milliseconds.
     */
    private long parseDuration(String duration) {
        if (duration == null || duration.isBlank()) {
            return 500L;
        }
        duration = duration.trim().toLowerCase();
        try {
            if (duration.endsWith("ms")) {
                return Long.parseLong(duration.substring(0, duration.length() - 2));
            } else if (duration.endsWith("s")) {
                return Long.parseLong(duration.substring(0, duration.length() - 1)) * 1000;
            } else {
                return Long.parseLong(duration);
            }
        } catch (NumberFormatException e) {
            LOGGER.warning("Invalid duration format: " + duration + ", using default: 500ms");
            return 500L;
        }
    }
    
    // ==================== Validation ====================

    /**
     * Validates that required configuration values are present.
     * Throws an IllegalStateException if any required values are missing.
     */
    public void validate() {
        validateRequired("MongoDB URI", getMongoUri());
        validateRequired("MongoDB Database", getMongoDatabase());
        validateRequired("PostgreSQL URL", getPostgresUrl());
        validateRequired("PostgreSQL Username", getPostgresUsername());
        validateRequired("SQS Queue URL", getSqsQueueUrl());
        
        LOGGER.info("Infrastructure configuration validated successfully");
    }
    
    private void validateRequired(String name, String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(name + " is required but not configured");
        }
    }
    
    /**
     * Creates a configuration report for logging.
     */
    public void logConfiguration() {
        LOGGER.info("Infrastructure Configuration:");
        LOGGER.info("  MongoDB URI: " + maskSensitive(getMongoUri()));
        LOGGER.info("  MongoDB Database: " + getMongoDatabase());
        LOGGER.info("  PostgreSQL URL: " + maskSensitive(getPostgresUrl()));
        LOGGER.info("  PostgreSQL Schema: " + getPostgresSchema());
        LOGGER.info("  SQS Queue URL: " + maskSensitive(getSqsQueueUrl()));
        LOGGER.info("  LocalStack Enabled: " + isLocalStackEnabled());
        LOGGER.info("  Circuit Breaker Enabled: " + isCircuitBreakerEnabled());
        LOGGER.info("  Max Retry Attempts: " + getMaxRetryAttempts());
        LOGGER.info("  Retry Wait Duration: " + getRetryWaitDurationMs() + "ms");
    }
    
    /**
     * Masks sensitive information in configuration values.
     */
    private String maskSensitive(String value) {
        if (value == null || value.length() < 10) {
            return "***";
        }
        // Mask passwords and connection strings
        if (value.contains("password=") || value.contains("Password=")) {
            return value.substring(0, value.indexOf("=") + 1) + "***";
        }
        // Mask connection URLs with credentials
        if (value.contains("@")) {
            int atIndex = value.indexOf("@");
            int protocolEnd = value.indexOf("://") + 3;
            return value.substring(0, protocolEnd) + "://***@" + value.substring(atIndex);
        }
        return value;
    }
}


    /**
     * Gets the MongoDB database name.
     * Default: employee_db
     */
    public String getMongoDatabase() {
        return getConfigValue("mongodb.database", "employee_db");
    }

    /**
     * Gets the MongoDB event store collection name.
     * Default: employee_events
     */
    public String getEventStoreCollection() {
        return getConfigValue("mongodb.collection.events", "employee_events");
    }

    /**
     * Gets the MongoDB outbox collection name.
     * Default: event_outbox
     */
    public String getOutboxCollection() {
        return getConfigValue("mongodb.collection.outbox", "event_outbox");
    }

    // ==================== PostgreSQL Configuration ====================

    /**
     * Gets the PostgreSQL connection URL.
     * Default: jdbc:postgresql://localhost:5432/postgres
     */
    public String getPostgresUrl() {
        return getConfigValue("postgresql.url", "jdbc:postgresql://localhost:5432/postgres");
    }

    /**
     * Gets the PostgreSQL username.
     * Default: postgres
     */
    public String getPostgresUsername() {
        return getConfigValue("postgresql.username", "postgres");
    }

    /**
     * Gets the PostgreSQL password.
     * Default: postgres
     */
    public String getPostgresPassword() {
        return getConfigValue("postgresql.password", "postgres");
    }

    /**
     * Gets the PostgreSQL schema name.
     * Default: public
     */
    public String getPostgresSchema() {
        return getConfigValue("postgresql.schema", "public");
    }

    /**
     * Gets the PostgreSQL connection pool size.
     * Default: 10
     */
    public int getPostgresPoolSize() {
        return getConfigValue("postgresql.pool.size", 10);
    }

    /**
     * Gets the PostgreSQL connection pool idle timeout in milliseconds.
     * Default: 300000 (5 minutes)
     */
    public long getPostgresPoolIdleTimeout() {
        return getConfigValue("postgresql.pool.idle.timeout", 300000L);
    }

    // ==================== AWS SQS Configuration ====================

    /**
     * Gets the AWS region.
     * Default: us-east-1
     */
    public String getAwsRegion() {
        return getConfigValue("aws.region", "us-east-1");
    }

    /**
     * Gets the SQS queue URL for event publishing.
     * For LocalStack, this would be the LocalStack endpoint + queue path.
     * Default: http://localhost:4566/000000000000/employee-events
     */
    public String getSqsQueueUrl() {
        return getConfigValue("sqs.queue.url", "http://localhost:4566/000000000000/employee-events");
    }

    /**
     * Gets the LocalStack endpoint URL.
     * Default: http://localhost:4566
     */
    public String getLocalStackEndpoint() {
        return getConfigValue("localstack.endpoint", "http://localhost:4566");
    }

    /**
     * Checks if LocalStack mode is enabled.
     * When true, SQS client will use LocalStack endpoint instead of AWS.
     * Default: true (for local development)
     */
    public boolean isLocalStackEnabled() {
        return getConfigValue("localstack.enabled", true);
    }

    // ==================== Event Store Configuration ====================

    /**
     * Gets the snapshot threshold for event sourcing.
     * When an aggregate has more than this many events, a snapshot should be created.
     * Default: 100
     */
    public int getSnapshotThreshold() {
        return getConfigValue("eventstore.snapshot.threshold", 100);
    }

    /**
     * Gets the batch size for event loading.
     * Default: 100
     */
    public int getEventBatchSize() {
        return getConfigValue("eventstore.batch.size", 100);
    }

    // ==================== Resilience Configuration ====================

    /**
     * Checks if circuit breaker is enabled.
     * Default: true
     */
    public boolean isCircuitBreakerEnabled() {
        return getConfigValue("resilience.circuit.breaker.enabled", true);
    }

    /**
     * Gets the maximum retry attempts for operations.
     * Default: 3
     */
    public int getMaxRetryAttempts() {
        return getConfigValue("resilience.retry.max.attempts", 3);
    }

    /**
     * Gets the retry wait duration as a string (e.g., "500ms", "1s").
     * Default: 500ms
     */
    public String getRetryWaitDuration() {
        return getConfigValue("resilience.retry.wait.duration", "500ms");
    }

    // ==================== Helper Methods ====================

    /**
     * Gets a configuration value with a default.
     * 
     * @param key the configuration key
     * @param defaultValue the default value
     * @return the configuration value or default
     */
    private String getConfigValue(String key, String defaultValue) {
        return config.getOptionalValue(key).orElse(defaultValue);
    }

    /**
     * Gets an integer configuration value with a default.
     * 
     * @param key the configuration key
     * @param defaultValue the default value
     * @return the configuration value or default
     */
    private int getConfigValue(String key, int defaultValue) {
        return config.getOptionalValue(key, Integer.class).orElse(defaultValue);
    }

    /**
     * Gets a long configuration value with a default.
     * 
     * @param key the configuration key
     * @param defaultValue the default value
     * @return the configuration value or default
     */
    private long getConfigValue(String key, long defaultValue) {
        return config.getOptionalValue(key, Long.class).orElse(defaultValue);
    }

    /**
     * Gets a boolean configuration value with a default.
     * 
     * @param key the configuration key
     * @param defaultValue the default value
     * @return the configuration value or default
     */
    private boolean getConfigValue(String key, boolean defaultValue) {
        return config.getOptionalValue(key, Boolean.class).orElse(defaultValue);
    }

    /**
     * Validates that all required configuration values are present.
     * 
     * @throws IllegalStateException if any required configuration is missing
     */
    public void validate() {
        // Validate SQS queue URL
        String queueUrl = getSqsQueueUrl();
        if (queueUrl == null || queueUrl.isBlank()) {
            throw new IllegalStateException("SQS queue URL must be configured via 'sqs.queue.url'");
        }

        // Validate MongoDB URI
        String mongoUri = getMongoUri();
        if (mongoUri == null || mongoUri.isBlank()) {
            throw new IllegalStateException("MongoDB URI must be configured via 'mongodb.uri'");
        }

        // Validate PostgreSQL URL
        String postgresUrl = getPostgresUrl();
        if (postgresUrl == null || postgresUrl.isBlank()) {
            throw new IllegalStateException("PostgreSQL URL must be configured via 'postgresql.url'");
        }
    }

    /**
     * Creates a validation report of all configuration values.
     * Useful for debugging and startup logging.
     * 
     * @return a formatted string with all configuration values
     */
    public String createConfigurationReport() {
        StringBuilder report = new StringBuilder();
        report.append("Infrastructure Configuration Report:\n");
        report.append("=".repeat(50)).append("\n");
        report.append(String.format("MongoDB URI: %s\n", maskSensitive(getMongoUri())));
        report.append(String.format("MongoDB Database: %s\n", getMongoDatabase()));
        report.append(String.format("PostgreSQL URL: %s\n", maskSensitive(getPostgresUrl())));
        report.append(String.format("PostgreSQL Schema: %s\n", getPostgresSchema()));
        report.append(String.format("SQS Queue URL: %s\n", getSqsQueueUrl()));
        report.append(String.format("LocalStack Enabled: %s\n", isLocalStackEnabled()));
        report.append(String.format("Circuit Breaker Enabled: %s\n", isCircuitBreakerEnabled()));
        report.append(String.format("Max Retry Attempts: %d\n", getMaxRetryAttempts()));
        return report.toString();
    }

    /**
     * Masks sensitive information in configuration values.
     * 
     * @param value the value to mask
     * @return the masked value
     */
    private String maskSensitive(String value) {
        if (value == null || value.length() < 10) {
            return "***";
        }
        return value.substring(0, 10) + "***";
    }

    // ==================== CDI Constructor ====================

    @Inject
    public InfrastructureProperties(Config config) {
        this.config = Objects.requireNonNull(config, "Config cannot be null");
    }
}
