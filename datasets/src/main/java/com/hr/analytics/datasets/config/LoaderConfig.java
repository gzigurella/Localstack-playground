package com.hr.analytics.datasets.config;

import java.util.Arrays;
import java.util.logging.Logger;

import jakarta.enterprise.context.ApplicationScoped;

/**
 * Configuration for the dataset loader.
 * 
 * <p>Configuration is loaded from system properties or environment variables,
 * with sensible defaults for LocalStack development.</p>
 * 
 * <p>Supported properties:</p>
 * <ul>
 *   <li>loader.mode - Loading mode (burst, normal, batch)</li>
 *   <li>loader.csv.path - Path to CSV file</li>
 *   <li>loader.batch.size - Batch size for batch mode</li>
 *   <li>loader.batch.delay.ms - Delay between batches</li>
 *   <li>loader.normal.delay.ms - Delay in normal mode</li>
 *   <li>loader.threads - Number of publisher threads</li>
 * </ul>
 */
@ApplicationScoped
public class LoaderConfig {

    private static final Logger LOGGER = Logger.getLogger(LoaderConfig.class.getName());

    /**
     * Loading mode enum.
     */
    public enum LoadingMode {
        /**
         * Load all records as fast as possible (for testing).
         */
        BURST,
        
        /**
         * Simulate realistic time flow with delays.
         */
        NORMAL,
        
        /**
         * Send in batches with configurable delays.
         */
        BATCH
    }

    // Core configuration
    public LoadingMode getLoadingMode() {
        String mode = getProperty("loader.mode", "normal").toUpperCase();
        try {
            return LoadingMode.valueOf(mode);
        } catch (IllegalArgumentException e) {
            LOGGER.warning("Invalid loader.mode: " + mode + ", using NORMAL");
            return LoadingMode.NORMAL;
        }
    }

    public String getCsvPath() {
        return getProperty("loader.csv.path", 
            "/home/gabriele/Development/LocalStack-Playground/job_salary_prediction_dataset.csv");
    }

    // AWS/SQS Configuration
    public String getAwsRegion() {
        return getProperty("aws.region", "us-east-1");
    }

    public String getSqsQueueUrl() {
        return getProperty("sqs.queue.url", 
            "http://localhost:4566/000000000000/employee-events");
    }

    public String getLocalStackEndpoint() {
        return getProperty("localstack.endpoint", "http://localhost:4566");
    }

    public boolean isLocalStackEnabled() {
        return Boolean.parseBoolean(getProperty("localstack.enabled", "true"));
    }

    // Loading behavior
    public int getBatchSize() {
        return getIntProperty("loader.batch.size", 100);
    }

    public long getBatchDelayMs() {
        return getLongProperty("loader.batch.delay.ms", 50L);
    }

    public long getNormalModeDelayMs() {
        return getLongProperty("loader.normal.delay.ms", 10L);
    }

    public int getPublisherThreads() {
        return getIntProperty("loader.threads", 8);
    }

    public int getProgressLogInterval() {
        return getIntProperty("loader.progress.log.interval", 5000);
    }

    public int getMaxRecords() {
        return getIntProperty("loader.max.records", -1);  // -1 means all records
    }

    public boolean isDryRun() {
        return Boolean.parseBoolean(getProperty("loader.dry.run", "false"));
    }

    public boolean isValidateOnly() {
        return Boolean.parseBoolean(getProperty("loader.validate.only", "false"));
    }

    // Helper methods
    private String getProperty(String key, String defaultValue) {
        // Try system property first
        String value = System.getProperty(key);
        if (value != null && !value.isBlank()) {
            return value;
        }
        
        // Try environment variable
        String envKey = key.replace(".", "_").toUpperCase();
        value = System.getenv(envKey);
        if (value != null && !value.isBlank()) {
            return value;
        }
        
        return defaultValue;
    }

    private int getIntProperty(String key, int defaultValue) {
        String value = getProperty(key, String.valueOf(defaultValue));
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            LOGGER.warning("Invalid value for " + key + ": " + value + ", using default: " + defaultValue);
            return defaultValue;
        }
    }

    private long getLongProperty(String key, long defaultValue) {
        String value = getProperty(key, String.valueOf(defaultValue));
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            LOGGER.warning("Invalid value for " + key + ": " + value + ", using default: " + defaultValue);
            return defaultValue;
        }
    }

    /**
     * Validates the configuration.
     * 
     * @throws IllegalStateException if configuration is invalid
     */
    public void validate() {
        if (getBatchSize() < 1 || getBatchSize() > 1000) {
            throw new IllegalStateException("Batch size must be between 1 and 1000");
        }
        
        if (getPublisherThreads() < 1 || getPublisherThreads() > 32) {
            throw new IllegalStateException("Publisher threads must be between 1 and 32");
        }
        
        LOGGER.info("Configuration validated successfully");
    }

    /**
     * Logs the current configuration.
     */
    public void logConfiguration() {
        LOGGER.info("=== Dataset Loader Configuration ===");
        LOGGER.info("  Loading Mode: " + getLoadingMode());
        LOGGER.info("  CSV Path: " + getCsvPath());
        LOGGER.info("  SQS Queue URL: " + getSqsQueueUrl());
        LOGGER.info("  LocalStack Enabled: " + isLocalStackEnabled());
        LOGGER.info("  LocalStack Endpoint: " + getLocalStackEndpoint());
        LOGGER.info("  AWS Region: " + getAwsRegion());
        LOGGER.info("  Batch Size: " + getBatchSize());
        LOGGER.info("  Batch Delay (ms): " + getBatchDelayMs());
        LOGGER.info("  Normal Mode Delay (ms): " + getNormalModeDelayMs());
        LOGGER.info("  Publisher Threads: " + getPublisherThreads());
        LOGGER.info("  Max Records: " + (getMaxRecords() < 0 ? "All" : getMaxRecords()));
        LOGGER.info("  Dry Run: " + isDryRun());
        LOGGER.info("  Validate Only: " + isValidateOnly());
        LOGGER.info("====================================");
    }

    /**
     * Creates a summary string for display.
     * 
     * @return configuration summary
     */
    public String summary() {
        return String.format(
            "LoaderConfig{mode=%s, csv='%s', queue='%s', batchSize=%d, threads=%d}",
            getLoadingMode(),
            getCsvPath().substring(Math.max(0, getCsvPath().lastIndexOf('/') + 1)),
            getSqsQueueUrl().substring(Math.max(0, getSqsQueueUrl().lastIndexOf('/') + 1)),
            getBatchSize(),
            getPublisherThreads()
        );
    }
}
