package com.hr.analytics.employee.infrastructure.config;

import jakarta.enterprise.context.ApplicationScoped;

import java.util.logging.Logger;

@ApplicationScoped
public class InfrastructureProperties {

    private static final Logger LOGGER = Logger.getLogger(InfrastructureProperties.class.getName());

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

    public long getPostgresPoolIdleTimeout() {
        String timeout = System.getProperty("postgresql.pool.idle.timeout");
        if (timeout != null && !timeout.isBlank()) {
            try {
                return Long.parseLong(timeout);
            } catch (NumberFormatException e) {
                LOGGER.warning("Invalid postgresql.pool.idle.timeout value: " + timeout + ", using default: 300000");
            }
        }
        timeout = System.getenv("POSTGRESQL_POOL_IDLE_TIMEOUT");
        if (timeout != null && !timeout.isBlank()) {
            try {
                return Long.parseLong(timeout);
            } catch (NumberFormatException e) {
                LOGGER.warning("Invalid POSTGRESQL_POOL_IDLE_TIMEOUT value: " + timeout + ", using default: 300000");
            }
        }
        return 300000L;
    }

    public String getAwsRegion() {
        String region = System.getProperty("aws.region");
        if (region != null && !region.isBlank()) {
            return region;
        }
        region = System.getenv("AWS_REGION");
        if (region != null && !region.isBlank()) {
            return region;
        }
        return "us-east-1";
    }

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

    public void logConfiguration() {
        LOGGER.info("Infrastructure Configuration:");
        LOGGER.info("  MongoDB URI: " + maskSensitive(getMongoUri()));
        LOGGER.info("  MongoDB Database: " + getMongoDatabase());
        LOGGER.info("  PostgreSQL URL: " + maskSensitive(getPostgresUrl()));
        LOGGER.info("  PostgreSQL Schema: " + getPostgresSchema());
        LOGGER.info("  SQS Queue URL: " + getSqsQueueUrl());
        LOGGER.info("  LocalStack Enabled: " + isLocalStackEnabled());
        LOGGER.info("  Circuit Breaker Enabled: " + isCircuitBreakerEnabled());
        LOGGER.info("  Max Retry Attempts: " + getMaxRetryAttempts());
        LOGGER.info("  Retry Wait Duration: " + getRetryWaitDurationMs() + "ms");
    }

    private String maskSensitive(String value) {
        if (value == null || value.length() < 10) {
            return "***";
        }
        if (value.contains("password=") || value.contains("Password=")) {
            return value.substring(0, value.indexOf("=") + 1) + "***";
        }
        if (value.contains("@")) {
            int atIndex = value.indexOf("@");
            int protocolEnd = value.indexOf("://") + 3;
            return value.substring(0, protocolEnd) + "://***@" + value.substring(atIndex);
        }
        return value;
    }
}
