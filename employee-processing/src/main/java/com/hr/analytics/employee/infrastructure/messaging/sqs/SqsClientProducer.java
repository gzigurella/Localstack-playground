package com.hr.analytics.employee.infrastructure.messaging.sqs;

import com.hr.analytics.employee.infrastructure.config.InfrastructureProperties;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Singleton;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sqs.SqsClient;

import java.net.URI;

@ApplicationScoped
public class SqsClientProducer {

    private final InfrastructureProperties properties;

    public SqsClientProducer(InfrastructureProperties properties) {
        this.properties = properties;
    }

    @Produces
    @Singleton
    public SqsClient createSqsClient() {
        if (properties.isLocalStackEnabled()) {
            String endpoint = properties.getLocalStackEndpoint();
            return SqsClient.builder()
                .endpointOverride(URI.create(endpoint))
                .region(Region.of(properties.getAwsRegion()))
                .credentialsProvider(StaticCredentialsProvider.create(
                    AwsBasicCredentials.create("test", "test")))
                .build();
        } else {
            return SqsClient.builder()
                .region(Region.of(properties.getAwsRegion()))
                .build();
        }
    }
}
