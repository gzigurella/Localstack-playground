package com.hr.analytics.salary.infrastructure.messaging;

 
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.hr.analytics.salary.domain.event.handler.EmployeeCreatedHandler;
import com.hr.analytics.salary.domain.event.handler.EmployeePromotedHandler;
import com.hr.analytics.salary.domain.event.handler.SalaryChangedHandler;
import com.hr.analytics.salary.infrastructure.config.AnalyticsProperties;
import com.hr.analytics.salary.infrastructure.persistence.StatisticsRepository;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.*;

import java.math.BigDecimal;
import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * SQS event consumer for analytics events.
 * Consumes events from employee-processing module and dispatches to handlers.
 * Uses Java 21 virtual threads for async processing.
 */
@ApplicationScoped
public class SqsEventConsumer {

    private static final Logger LOG = LoggerFactory.getLogger(SqsEventConsumer.class);

    // Event types from employee-processing
    private static final String EMPLOYEE_CREATED = "EmployeeCreated";
    private static final String SALARY_CHANGED = "SalaryChanged";
    private static final String EMPLOYEE_PROMOTED = "EmployeePromoted";

    private final AnalyticsProperties properties;
    private final EmployeeCreatedHandler employeeCreatedHandler;
    private final SalaryChangedHandler salaryChangedHandler;
    private final EmployeePromotedHandler employeePromotedHandler;
    private final StatisticsRepository repository;
    private final ObjectMapper objectMapper;

    private SqsClient sqsClient;
    private ExecutorService virtualThreadExecutor;
    private final AtomicBoolean running = new AtomicBoolean(false);

    @Inject
    public SqsEventConsumer(
            AnalyticsProperties properties,
            EmployeeCreatedHandler employeeCreatedHandler,
            SalaryChangedHandler salaryChangedHandler,
            EmployeePromotedHandler employeePromotedHandler,
            StatisticsRepository repository) {
        this.properties = properties;
        this.employeeCreatedHandler = employeeCreatedHandler;
        this.salaryChangedHandler = salaryChangedHandler;
        this.employeePromotedHandler = employeePromotedHandler;
        this.repository = repository;
        this.objectMapper = createObjectMapper();
    }

    @PostConstruct
    public void init() {
        LOG.info("Initializing SQS consumer for queue: {}", properties.getSqsQueueUrl());

        // Create SQS client for LocalStack
        sqsClient = SqsClient.builder()
                .endpointOverride(URI.create(properties.getSqsQueueUrl()).resolve("/"))
                .region(Region.US_EAST_1)
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create("test", "test")
                ))
                .build();

        // Create virtual thread executor
        virtualThreadExecutor = Executors.newVirtualThreadPerTaskExecutor();

        LOG.info("SQS client initialized");
    }

    @PreDestroy
    public void destroy() {
        LOG.info("Shutting down SQS consumer");
        stop();

        if (sqsClient != null) {
            sqsClient.close();
        }

        if (virtualThreadExecutor != null) {
            virtualThreadExecutor.shutdown();
        }

        LOG.info("SQS consumer shutdown complete");
    }

    /**
     * Start consuming messages.
     */
    public void start() {
        if (running.compareAndSet(false, true)) {
            LOG.info("Starting SQS message consumption");
            virtualThreadExecutor.submit(this::consumeLoop);
        }
    }

    /**
     * Stop consuming messages.
     */
    public void stop() {
        LOG.info("Stopping SQS message consumption");
        running.set(false);
    }

    /**
     * Main consumption loop running in a virtual thread.
     */
    private void consumeLoop() {
        while (running.get()) {
            try {
                processBatch();
            } catch (Exception e) {
                LOG.error("Error in consumption loop", e);
                // Brief pause before retrying
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
        LOG.info("Consumption loop ended");
    }

    /**
     * Process a batch of messages from SQS.
     */
    public void processBatch() {
        ReceiveMessageRequest request = ReceiveMessageRequest.builder()
                .queueUrl(properties.getSqsQueueUrl())
                .maxNumberOfMessages(properties.getSqsMaxMessages())
                .waitTimeSeconds(properties.getSqsWaitTimeSeconds())
                .attributeNames(QueueAttributeName.ALL)
                .messageAttributeNames("All")
                .build();

        try {
            ReceiveMessageResponse response = sqsClient.receiveMessage(request);
            List<Message> messages = response.messages();

            if (!messages.isEmpty()) {
                LOG.debug("Received {} messages", messages.size());

                // Process each message in a separate virtual thread
                List<CompletableFuture<Void>> futures = messages.stream()
                        .map(msg -> CompletableFuture.runAsync(
                                () -> processMessage(msg),
                                virtualThreadExecutor
                        ))
                        .toList();

                // Wait for all to complete
                CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
            }

        } catch (Exception e) {
            LOG.error("Error receiving messages from SQS", e);
        }
    }

    /**
     * Process a single message.
     */
    private void processMessage(Message message) {
        String messageId = message.messageId();
        String body = message.body();

        LOG.debug("Processing message: {}", messageId);

        try {
            // Parse the event
            JsonNode eventNode = objectMapper.readTree(body);
            String eventType = eventNode.path("eventType").asText();

            // Dispatch to appropriate handler
            switch (eventType) {
                case EMPLOYEE_CREATED -> handleEmployeeCreated(eventNode);
                case SALARY_CHANGED -> handleSalaryChanged(eventNode);
                case EMPLOYEE_PROMOTED -> handleEmployeePromoted(eventNode);
                default -> LOG.warn("Unknown event type: {}", eventType);
            }

            // Delete the message after successful processing
            deleteMessage(message);

            LOG.debug("Successfully processed message: {}", messageId);

        } catch (Exception e) {
            LOG.error("Error processing message: {}", messageId, e);
            // Message will be retried based on queue visibility timeout
        }
    }

    /**
     * Handle EmployeeCreated event.
     */
    private void handleEmployeeCreated(JsonNode eventNode) {
        String employeeId = eventNode.path("employeeId").asText();
        String department = eventNode.path("department").asText(null);
        String location = eventNode.path("location").asText(null);
        String industry = eventNode.path("industry").asText(null);
        BigDecimal salary = new BigDecimal(eventNode.path("salary").asText("0"));
        String firstName = eventNode.path("firstName").asText();
        String lastName = eventNode.path("lastName").asText();
        String email = eventNode.path("email").asText();
        String eventId = eventNode.path("eventId").asText();
        Instant occurredAt = Instant.parse(eventNode.path("occurredAt").asText());

        // Save employee salary for future calculations
        repository.saveEmployeeSalary(employeeId, department, location, industry, null, salary);

        // Create and dispatch event
        EmployeeCreatedHandler.EmployeeCreatedEvent event =
                new EmployeeCreatedHandler.EmployeeCreatedEvent(
                        eventId, employeeId, firstName, lastName, email,
                        department, location, industry, salary, occurredAt
                );

        employeeCreatedHandler.handle(event);
    }

    /**
     * Handle SalaryChanged event.
     */
    private void handleSalaryChanged(JsonNode eventNode) {
        String employeeId = eventNode.path("employeeId").asText();
        String department = eventNode.path("department").asText(null);
        String location = eventNode.path("location").asText(null);
        String industry = eventNode.path("industry").asText(null);
        BigDecimal oldSalary = new BigDecimal(eventNode.path("oldSalary").asText("0"));
        BigDecimal newSalary = new BigDecimal(eventNode.path("newSalary").asText("0"));
        String changeReason = eventNode.path("changeReason").asText(null);
        String eventId = eventNode.path("eventId").asText();
        Instant occurredAt = Instant.parse(eventNode.path("occurredAt").asText());

        // Update employee salary
        repository.saveEmployeeSalary(employeeId, department, location, industry, null, newSalary);

        // Create and dispatch event
        SalaryChangedHandler.SalaryChangedEvent event =
                new SalaryChangedHandler.SalaryChangedEvent(
                        eventId, employeeId, department, location, industry,
                        oldSalary, newSalary, changeReason, occurredAt
                );

        salaryChangedHandler.handle(event);
    }

    /**
     * Handle EmployeePromoted event.
     */
    private void handleEmployeePromoted(JsonNode eventNode) {
        String employeeId = eventNode.path("employeeId").asText();
        String oldTitle = eventNode.path("oldTitle").asText(null);
        String newTitle = eventNode.path("newTitle").asText();
        String oldDepartment = eventNode.path("oldDepartment").asText(null);
        String newDepartment = eventNode.path("newDepartment").asText(null);
        String location = eventNode.path("location").asText(null);
        String industry = eventNode.path("industry").asText(null);
        BigDecimal oldSalary = new BigDecimal(eventNode.path("oldSalary").asText("0"));
        BigDecimal newSalary = new BigDecimal(eventNode.path("newSalary").asText("0"));
        String promotionReason = eventNode.path("promotionReason").asText(null);
        String eventId = eventNode.path("eventId").asText();
        Instant occurredAt = Instant.parse(eventNode.path("occurredAt").asText());

        // Update employee salary and title
        repository.saveEmployeeSalary(employeeId, newDepartment, location, industry, newTitle, newSalary);

        // Create and dispatch event
        EmployeePromotedHandler.EmployeePromotedEvent event =
                new EmployeePromotedHandler.EmployeePromotedEvent(
                        eventId, employeeId, oldTitle, newTitle, oldDepartment, newDepartment,
                        location, industry, oldSalary, newSalary, promotionReason, occurredAt
                );

        employeePromotedHandler.handle(event);
    }

    /**
     * Delete a processed message.
     */
    private void deleteMessage(Message message) {
        try {
            DeleteMessageRequest request = DeleteMessageRequest.builder()
                    .queueUrl(properties.getSqsQueueUrl())
                    .receiptHandle(message.receiptHandle())
                    .build();

            sqsClient.deleteMessage(request);
            LOG.debug("Deleted message: {}", message.messageId());
        } catch (Exception e) {
            LOG.warn("Failed to delete message: {}", message.messageId(), e);
        }
    }

    /**
     * Create configured ObjectMapper.
     */
    private ObjectMapper createObjectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        return mapper;
    }
}
