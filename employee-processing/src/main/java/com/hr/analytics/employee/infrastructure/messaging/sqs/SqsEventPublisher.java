package com.hr.analytics.employee.infrastructure.messaging.sqs;

import com.hr.analytics.employee.domain.event.DomainEvent;
import com.hr.analytics.employee.domain.service.EventPublisher;
import com.hr.analytics.employee.infrastructure.config.InfrastructureProperties;
import com.hr.analytics.employee.infrastructure.serialization.DomainEventSerializer;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;

import java.net.URI;
import java.util.List;
import java.util.logging.Logger;

@ApplicationScoped
public class SqsEventPublisher implements EventPublisher {

    private static final Logger LOGGER = Logger.getLogger(SqsEventPublisher.class.getName());

    private final SqsClient sqsClient;
    private final String queueUrl;
    private final DomainEventSerializer eventSerializer;

    @Inject
    public SqsEventPublisher(InfrastructureProperties properties, DomainEventSerializer eventSerializer) {
        this.eventSerializer = eventSerializer;
        this.queueUrl = properties.getSqsQueueUrl();

        if (properties.isLocalStackEnabled()) {
            String endpoint = properties.getLocalStackEndpoint();
            this.sqsClient = SqsClient.builder()
                .endpointOverride(URI.create(endpoint))
                .region(Region.of(properties.getAwsRegion()))
                .credentialsProvider(StaticCredentialsProvider.create(
                    AwsBasicCredentials.create("test", "test")))
                .build();
            LOGGER.info("SqsEventPublisher initialized with LocalStack endpoint: " + endpoint);
        } else {
            this.sqsClient = SqsClient.builder()
                .region(Region.of(properties.getAwsRegion()))
                .build();
            LOGGER.info("SqsEventPublisher initialized with AWS region: " + properties.getAwsRegion());
        }
    }

    @Override
    public void publish(DomainEvent event) {
        try {
            String messageBody = eventSerializer.serialize(event);
            
            SendMessageRequest request = SendMessageRequest.builder()
                .queueUrl(queueUrl)
                .messageBody(messageBody)
                .messageGroupId(event.aggregateId())
                .messageDeduplicationId(event.eventId())
                .build();

            sqsClient.sendMessage(request);
            LOGGER.fine("Published event: " + event.eventType() + " for aggregate: " + event.aggregateId());
        } catch (Exception e) {
            LOGGER.severe("Failed to publish event: " + event.eventType() + " - " + e.getMessage());
            throw new RuntimeException("Failed to publish event to SQS", e);
        }
    }

    @Override
    public void publishAll(List<DomainEvent> events) {
        for (DomainEvent event : events) {
            publish(event);
        }
    }
}
