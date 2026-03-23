package com.hr.analytics.salary.infrastructure.config;

import jakarta.enterprise.context.ApplicationScoped;

import java.time.Duration;

/**
 * Configuration properties for the analytics module.
 * Uses system properties or defaults.
 */
@ApplicationScoped
public class AnalyticsProperties {

    // SQS Configuration
    private final String sqsQueueUrl;
    private final int sqsMaxMessages;
    private final int sqsWaitTimeSeconds;

    // Redis Configuration
    private final String redisHost;
    private final int redisPort;
    private final String redisPassword;
    private final int redisPoolSize;
    private final Duration cacheTtl;

    // PostgreSQL Configuration
    private final String postgresUrl;
    private final String postgresUsername;
    private final String postgresPassword;
    private final int postgresPoolSize;

    // Processing Configuration
    private final int batchSize;
    private final Duration processingTimeout;
    private final int maxRetries;

    public AnalyticsProperties() {
        // SQS defaults
        this.sqsQueueUrl = getProperty("sqs.queue.url", 
                "http://localhost:4566/000000000000/analytics-events");
        this.sqsMaxMessages = getIntProperty("sqs.max.messages", 10);
        this.sqsWaitTimeSeconds = getIntProperty("sqs.wait.time", 20);

        // Redis defaults
        this.redisHost = getProperty("redis.host", "localhost");
        this.redisPort = getIntProperty("redis.port", 6379);
        this.redisPassword = getProperty("redis.password", "hr_redis_password");
        this.redisPoolSize = getIntProperty("redis.pool.size", 10);
        this.cacheTtl = Duration.ofMinutes(getIntProperty("cache.ttl.minutes", 5));

        // PostgreSQL defaults
        this.postgresUrl = getProperty("postgres.url", 
                "jdbc:postgresql://localhost:5432/hr_analytics");
        this.postgresUsername = getProperty("postgres.username", "hr_analytics");
        this.postgresPassword = getProperty("postgres.password", "hr_analytics_password");
        this.postgresPoolSize = getIntProperty("postgres.pool.size", 10);

        // Processing defaults
        this.batchSize = getIntProperty("batch.size", 10);
        this.processingTimeout = Duration.ofSeconds(getIntProperty("processing.timeout.seconds", 30));
        this.maxRetries = getIntProperty("max.retries", 3);
    }

    private String getProperty(String key, String defaultValue) {
        String value = System.getProperty(key);
        if (value == null || value.isBlank()) {
            value = System.getenv(key.toUpperCase().replace(".", "_"));
        }
        return value != null && !value.isBlank() ? value : defaultValue;
    }

    private int getIntProperty(String key, int defaultValue) {
        String value = System.getProperty(key);
        if (value == null || value.isBlank()) {
            value = System.getenv(key.toUpperCase().replace(".", "_"));
        }
        if (value != null && !value.isBlank()) {
            try {
                return Integer.parseInt(value);
            } catch (NumberFormatException e) {
                return defaultValue;
            }
        }
        return defaultValue;
    }

    // Getters

    public String getSqsQueueUrl() {
        return sqsQueueUrl;
    }

    public int getSqsMaxMessages() {
        return sqsMaxMessages;
    }

    public int getSqsWaitTimeSeconds() {
        return sqsWaitTimeSeconds;
    }

    public String getRedisHost() {
        return redisHost;
    }

    public int getRedisPort() {
        return redisPort;
    }

    public String getRedisPassword() {
        return redisPassword;
    }

    public int getRedisPoolSize() {
        return redisPoolSize;
    }

    public Duration getCacheTtl() {
        return cacheTtl;
    }

    public String getPostgresUrl() {
        return postgresUrl;
    }

    public String getPostgresUsername() {
        return postgresUsername;
    }

    public String getPostgresPassword() {
        return postgresPassword;
    }

    public int getPostgresPoolSize() {
        return postgresPoolSize;
    }

    public int getBatchSize() {
        return batchSize;
    }

    public Duration getProcessingTimeout() {
        return processingTimeout;
    }

    public int getMaxRetries() {
        return maxRetries;
    }

    @Override
    public String toString() {
        return "AnalyticsProperties{" +
                "sqsQueueUrl='" + sqsQueueUrl + '\'' +
                ", redisHost='" + redisHost + '\'' +
                ", redisPort=" + redisPort +
                ", postgresUrl='" + postgresUrl + '\'' +
                ", cacheTtl=" + cacheTtl +
                '}';
    }
}
