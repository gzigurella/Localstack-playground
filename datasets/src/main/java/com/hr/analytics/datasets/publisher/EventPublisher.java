package com.hr.analytics.datasets.publisher;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.hr.analytics.datasets.config.LoaderConfig;
import com.hr.analytics.datasets.model.EmployeeRecord;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.SendMessageBatchRequest;
import software.amazon.awssdk.services.sqs.model.SendMessageBatchRequestEntry;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;
import software.amazon.awssdk.services.sqs.model.SqsException;

import java.io.IOException;
import java.net.URI;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.logging.Level;
import java.util.logging.Logger;

import jakarta.annotation.PreDestroy;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

/**
 * Publishes EmployeeCreated events to SQS queue.
 * 
 * <p>Supports three publishing modes:</p>
 * <ul>
 *   <li><strong>burst</strong>: Load all records as fast as possible (for testing)</li>
 *   <li><strong>normal</strong>: Simulate realistic time flow with delays</li>
 *   <li><strong>batch</strong>: Send in batches of 100 for efficiency</li>
 * </ul>
 * 
 * <p>Thread-safe and supports concurrent publishing.</p>
 */
@ApplicationScoped
public class EventPublisher {

    private static final Logger LOGGER = Logger.getLogger(EventPublisher.class.getName());
    private static final int BATCH_SIZE = 10;  // SQS max batch size
    private static final int MAX_RETRIES = 3;
    private static final long RETRY_DELAY_MS = 100;

    private final SqsClient sqsClient;
    private final ObjectMapper objectMapper;
    private final LoaderConfig config;
    private final ExecutorService executor;
    
    private final AtomicInteger publishedCount = new AtomicInteger(0);
    private final AtomicInteger errorCount = new AtomicInteger(0);
    private final AtomicLong totalPublishTimeMs = new AtomicLong(0);

    @Inject
    public EventPublisher(LoaderConfig config) {
        this.config = config;
        this.sqsClient = createSqsClient();
        this.objectMapper = createObjectMapper();
        this.executor = Executors.newFixedThreadPool(config.getPublisherThreads());
        
        LOGGER.info("EventPublisher initialized with mode: " + config.getLoadingMode());
    }

    /**
     * Publishes a single EmployeeCreated event.
     * 
     * @param rowIndex the row index for generating IDs
     * @param record the employee record
     * @return true if published successfully
     */
    public boolean publishEvent(int rowIndex, EmployeeRecord record) {
        Objects.requireNonNull(record, "Record cannot be null");
        
        Map<String, Object> event = createEmployeeCreatedEvent(rowIndex, record);
        
        for (int attempt = 1; attempt <= MAX_RETRIES; attempt++) {
            try {
                long startTime = System.currentTimeMillis();
                
                String messageBody = objectMapper.writeValueAsString(event);
                
                SendMessageRequest request = SendMessageRequest.builder()
                    .queueUrl(config.getSqsQueueUrl())
                    .messageBody(messageBody)
                    .messageGroupId("employee-events")
                    .messageDeduplicationId(event.get("eventId").toString())
                    .build();
                
                sqsClient.sendMessage(request);
                
                long duration = System.currentTimeMillis() - startTime;
                totalPublishTimeMs.addAndGet(duration);
                publishedCount.incrementAndGet();
                
                if (publishedCount.get() % config.getProgressLogInterval() == 0) {
                    LOGGER.info(String.format("Published %,d events (last took %d ms)", 
                        publishedCount.get(), duration));
                }
                
                return true;
                
            } catch (SqsException e) {
                LOGGER.log(Level.WARNING, 
                    String.format("SQS error on attempt %d for record %d: %s", 
                        attempt, rowIndex, e.getMessage()));
                
                if (attempt < MAX_RETRIES) {
                    sleep(RETRY_DELAY_MS * attempt);
                }
            } catch (Exception e) {
                LOGGER.log(Level.SEVERE, 
                    String.format("Failed to serialize event for record %d", rowIndex), e);
                errorCount.incrementAndGet();
                return false;
            }
        }
        
        errorCount.incrementAndGet();
        return false;
    }

    /**
     * Publishes a batch of EmployeeCreated events.
     * 
     * @param records list of record-index pairs
     * @return number of successfully published events
     */
    public int publishBatch(List<RecordIndexPair> records) {
        Objects.requireNonNull(records, "Records cannot be null");
        
        if (records.isEmpty()) {
            return 0;
        }
        
        List<SendMessageBatchRequestEntry> entries = new ArrayList<>();
        
        for (RecordIndexPair pair : records) {
            try {
                Map<String, Object> event = createEmployeeCreatedEvent(pair.index(), pair.record());
                String messageBody = objectMapper.writeValueAsString(event);
                
                entries.add(SendMessageBatchRequestEntry.builder()
                    .id(String.valueOf(pair.index()))
                    .messageBody(messageBody)
                    .messageGroupId("employee-events")
                    .messageDeduplicationId(event.get("eventId").toString())
                    .build());
                    
            } catch (Exception e) {
                LOGGER.log(Level.WARNING, 
                    String.format("Failed to create event for record %d", pair.index()), e);
                errorCount.incrementAndGet();
            }
        }
        
        if (entries.isEmpty()) {
            return 0;
        }
        
        // SQS supports max 10 messages per batch
        int successCount = 0;
        for (int i = 0; i < entries.size(); i += BATCH_SIZE) {
            int end = Math.min(i + BATCH_SIZE, entries.size());
            List<SendMessageBatchRequestEntry> batch = entries.subList(i, end);
            
            for (int attempt = 1; attempt <= MAX_RETRIES; attempt++) {
                try {
                    long startTime = System.currentTimeMillis();
                    
                    SendMessageBatchRequest request = SendMessageBatchRequest.builder()
                        .queueUrl(config.getSqsQueueUrl())
                        .entries(batch)
                        .build();
                    
                    var response = sqsClient.sendMessageBatch(request);
                    
                    long duration = System.currentTimeMillis() - startTime;
                    totalPublishTimeMs.addAndGet(duration);
                    
                    int batchSuccess = batch.size() - response.failed().size();
                    successCount += batchSuccess;
                    publishedCount.addAndGet(batchSuccess);
                    
                    if (!response.failed().isEmpty()) {
                        LOGGER.warning(String.format(
                            "Batch had %d failures out of %d messages",
                            response.failed().size(), batch.size()));
                        errorCount.addAndGet(response.failed().size());
                    }
                    
                    break;  // Success, no retry needed
                    
                } catch (SqsException e) {
                    LOGGER.log(Level.WARNING, 
                        String.format("SQS batch error on attempt %d: %s", attempt, e.getMessage()));
                    
                    if (attempt < MAX_RETRIES) {
                        sleep(RETRY_DELAY_MS * attempt);
                    } else {
                        errorCount.addAndGet(batch.size());
                    }
                }
            }
        }
        
        return successCount;
    }

    /**
     * Publishes events asynchronously with streaming rate control.
     * 
     * @param records stream of record-index pairs
     * @param mode loading mode (burst, normal, batch)
     * @return publishing statistics
     */
    public PublishingStats publishWithMode(
            Iterable<RecordIndexPair> records, 
            LoaderConfig.LoadingMode mode) {
        
        LOGGER.info("Starting to publish events with mode: " + mode);
        long startTime = System.currentTimeMillis();
        
        // Reset counters
        publishedCount.set(0);
        errorCount.set(0);
        totalPublishTimeMs.set(0);
        
        switch (mode) {
            case BURST -> publishBurst(records);
            case NORMAL -> publishNormal(records);
            case BATCH -> publishBatchMode(records);
        }
        
        long duration = System.currentTimeMillis() - startTime;
        
        return new PublishingStats(
            publishedCount.get(),
            errorCount.get(),
            duration,
            totalPublishTimeMs.get()
        );
    }

    private void publishBurst(Iterable<RecordIndexPair> records) {
        LOGGER.info("Publishing in BURST mode - maximum speed");
        
        List<CompletableFuture<Void>> futures = new ArrayList<>();
        int batchSize = 100;
        List<RecordIndexPair> batch = new ArrayList<>();
        
        for (RecordIndexPair pair : records) {
            batch.add(pair);
            
            if (batch.size() >= batchSize) {
                final List<RecordIndexPair> batchToPublish = new ArrayList<>(batch);
                futures.add(CompletableFuture.runAsync(
                    () -> publishBatch(batchToPublish), executor));
                batch.clear();
            }
        }
        
        // Publish remaining
        if (!batch.isEmpty()) {
            publishBatch(batch);
        }
        
        // Wait for all futures
        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
    }

    private void publishNormal(Iterable<RecordIndexPair> records) {
        LOGGER.info("Publishing in NORMAL mode - simulating realistic flow");
        
        int count = 0;
        for (RecordIndexPair pair : records) {
            publishEvent(pair.index(), pair.record());
            count++;
            
            // Apply rate limiting delay
            if (count % config.getBatchSize() == 0) {
                sleep(config.getNormalModeDelayMs());
            }
            
            // Log progress
            if (count % config.getProgressLogInterval() == 0) {
                LOGGER.info(String.format("Normal mode progress: %,d records", count));
            }
        }
    }

    private void publishBatchMode(Iterable<RecordIndexPair> records) {
        LOGGER.info("Publishing in BATCH mode - batched with delays");
        
        List<RecordIndexPair> batch = new ArrayList<>();
        int batchNumber = 0;
        
        for (RecordIndexPair pair : records) {
            batch.add(pair);
            
            if (batch.size() >= config.getBatchSize()) {
                publishBatch(batch);
                batchNumber++;
                batch.clear();
                
                // Delay between batches
                if (config.getBatchDelayMs() > 0) {
                    sleep(config.getBatchDelayMs());
                }
                
                // Log progress
                if (batchNumber % 10 == 0) {
                    LOGGER.info(String.format("Batch mode progress: %,d batches", batchNumber));
                }
            }
        }
        
        // Publish remaining
        if (!batch.isEmpty()) {
            publishBatch(batch);
        }
    }

    private Map<String, Object> createEmployeeCreatedEvent(int rowIndex, EmployeeRecord record) {
        Map<String, Object> event = new HashMap<>();
        
        event.put("@type", "EmployeeCreated");
        event.put("eventId", UUID.randomUUID().toString());
        event.put("occurredAt", Instant.now().toString());
        event.put("aggregateId", record.generateEmployeeId(rowIndex));
        event.put("aggregateType", "Employee");
        event.put("version", 1L);
        
        // Employee data
        event.put("firstName", record.generateFirstName(rowIndex));
        event.put("lastName", record.generateLastName(rowIndex));
        event.put("email", record.generateEmail(rowIndex));
        event.put("positionTitle", record.jobTitle());
        event.put("level", record.deriveLevel());
        event.put("departmentId", record.deriveDepartmentId());
        event.put("salaryAmount", String.valueOf(record.salary()));
        event.put("salaryCurrency", "USD");
        
        // Extended data from CSV
        Map<String, Object> extendedData = new HashMap<>();
        extendedData.put("experienceYears", record.experienceYears());
        extendedData.put("educationLevel", record.educationLevel());
        extendedData.put("skillsCount", record.skillsCount());
        extendedData.put("industry", record.industry());
        extendedData.put("companySize", record.companySize());
        extendedData.put("location", record.location());
        extendedData.put("remoteWork", record.remoteWork());
        extendedData.put("certifications", record.certifications());
        event.put("extendedData", extendedData);
        
        return event;
    }

    private SqsClient createSqsClient() {
        if (config.isLocalStackEnabled()) {
            LOGGER.info("Creating SQS client for LocalStack: " + config.getLocalStackEndpoint());
            return SqsClient.builder()
                .endpointOverride(URI.create(config.getLocalStackEndpoint()))
                .region(Region.of(config.getAwsRegion()))
                .credentialsProvider(StaticCredentialsProvider.create(
                    AwsBasicCredentials.create("test", "test")))
                .build();
        } else {
            LOGGER.info("Creating SQS client for AWS: " + config.getAwsRegion());
            return SqsClient.builder()
                .region(Region.of(config.getAwsRegion()))
                .build();
        }
    }

    private ObjectMapper createObjectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        return mapper;
    }

    private void sleep(long ms) {
        try {
            TimeUnit.MILLISECONDS.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Returns current publishing statistics.
     * 
     * @return current stats
     */
    public CurrentStats getCurrentStats() {
        return new CurrentStats(
            publishedCount.get(),
            errorCount.get(),
            totalPublishTimeMs.get()
        );
    }

    @PreDestroy
    public void shutdown() {
        LOGGER.info("Shutting down EventPublisher...");
        executor.shutdown();
        try {
            if (!executor.awaitTermination(30, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
        sqsClient.close();
        LOGGER.info("EventPublisher shutdown complete");
    }

    /**
     * Record-index pair for batch processing.
     */
    public record RecordIndexPair(int index, EmployeeRecord record) {}

    /**
     * Final publishing statistics.
     * 
     * @param published number of events published
     * @param errors number of errors
     * @param totalDurationMs total duration
     * @param totalPublishTimeMs time spent in SQS calls
     */
    public record PublishingStats(
        int published,
        int errors,
        long totalDurationMs,
        long totalPublishTimeMs
    ) {
        public double eventsPerSecond() {
            if (totalDurationMs == 0) return 0;
            return (published * 1000.0) / totalDurationMs;
        }
        
        public double successRate() {
            int total = published + errors;
            if (total == 0) return 0;
            return (published * 100.0) / total;
        }
        
        public void logSummary() {
            LOGGER.info("=== Publishing Summary ===");
            LOGGER.info(String.format("  Events Published: %,d", published));
            LOGGER.info(String.format("  Errors: %,d", errors));
            LOGGER.info(String.format("  Success Rate: %.2f%%", successRate()));
            LOGGER.info(String.format("  Total Duration: %,d ms", totalDurationMs));
            LOGGER.info(String.format("  Events/Second: %.2f", eventsPerSecond()));
            LOGGER.info(String.format("  SQS Call Time: %,d ms", totalPublishTimeMs));
        }
    }

    /**
     * Current publishing statistics (snapshot).
     */
    public record CurrentStats(int published, int errors, long totalPublishTimeMs) {}
}
