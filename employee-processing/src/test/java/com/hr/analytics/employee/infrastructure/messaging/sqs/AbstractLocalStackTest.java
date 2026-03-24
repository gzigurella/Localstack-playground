package com.hr.analytics.employee.infrastructure.messaging.sqs;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.testcontainers.containers.localstack.LocalStackContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.ListQueuesResponse;
import software.amazon.awssdk.services.sqs.model.PurgeQueueRequest;

import java.net.URI;
import java.util.List;

/**
 * Base class for LocalStack (AWS) integration tests using TestContainers.
 * 
 * <p>This abstract class provides a reusable LocalStack test container configuration
 * that can be extended by any test class requiring AWS service emulation (SQS, S3).</p>
 * 
 * <h2>Features:</h2>
 * <ul>
 *   <li>Automatic LocalStack container lifecycle management</li>
 *   <li>SQS and S3 client initialization</li>
 *   <li>Automatic purge of all queues after each test</li>
 *   <li>System property configuration for AWS SDK configuration</li>
 * </ul>
 * 
 * <h2>Usage:</h2>
 * <pre>{@code
 * class MySqsTest extends AbstractLocalStackTest {
 *     
 *     @Test
 *     void shouldSendMessage() {
 *         SqsClient sqs = getSqsClient();
 *         // ... test code
 *     }
 * }
 * }</pre>
 * 
 * @see LocalStackContainer
 * @see Testcontainers
 */
@Testcontainers
public abstract class AbstractLocalStackTest {
    
    private static final String LOCALSTACK_IMAGE = "localstack/localstack:3.2.0";
    private static final String TEST_REGION = "us-east-1";
    
    /**
     * LocalStack container instance shared across all test classes.
     * Configured with SQS and S3 services enabled.
     */
    @Container
    protected static final LocalStackContainer localstack = 
        new LocalStackContainer(DockerImageName.parse(LOCALSTACK_IMAGE))
            .withServices(
                LocalStackContainer.Service.SQS,
                LocalStackContainer.Service.S3
            );
    
    protected static SqsClient sqsClient;
    protected static S3Client s3Client;
    
    /**
     * Initializes the AWS SDK clients (SQS and S3).
     * Sets system properties for configuration injection.
     */
    @BeforeAll
    static void setupLocalStack() {
        localstack.start();
        
        // Set system properties for AWS SDK configuration
        System.setProperty("aws.endpoint", 
            localstack.getEndpointOverride(LocalStackContainer.Service.SQS).toString());
        System.setProperty("aws.region", localstack.getRegion());
        System.setProperty("aws.accessKeyId", localstack.getAccessKey());
        System.setProperty("aws.secretAccessKey", localstack.getSecretKey());
        
        // Create credentials provider
        StaticCredentialsProvider credentialsProvider = StaticCredentialsProvider.create(
            AwsBasicCredentials.create(
                localstack.getAccessKey(),
                localstack.getSecretKey()
            )
        );
        
        // Initialize SQS client
        sqsClient = SqsClient.builder()
            .endpointOverride(localstack.getEndpointOverride(LocalStackContainer.Service.SQS))
            .credentialsProvider(credentialsProvider)
            .region(Region.of(localstack.getRegion()))
            .build();
        
        // Initialize S3 client
        s3Client = S3Client.builder()
            .endpointOverride(localstack.getEndpointOverride(LocalStackContainer.Service.S3))
            .credentialsProvider(credentialsProvider)
            .region(Region.of(localstack.getRegion()))
            .build();
    }
    
    /**
     * Purges all SQS queues after each test to ensure isolation.
     * This removes all messages from queues without deleting the queues themselves.
     */
    @AfterEach
    void cleanup() {
        if (sqsClient != null) {
            // Purge all queues
            ListQueuesResponse queuesResponse = sqsClient.listQueues();
            List<String> queueUrls = queuesResponse.queueUrls();
            
            for (String queueUrl : queueUrls) {
                try {
                    sqsClient.purgeQueue(PurgeQueueRequest.builder()
                        .queueUrl(queueUrl)
                        .build());
                } catch (Exception e) {
                    // Log but don't fail - queue might be in purge cooldown
                    System.err.println("Warning: Could not purge queue " + queueUrl + ": " + e.getMessage());
                }
            }
        }
    }
    
    /**
     * Returns the SQS client for message queue operations.
     * 
     * @return the SqsClient instance
     */
    protected SqsClient getSqsClient() {
        return sqsClient;
    }
    
    /**
     * Returns the S3 client for object storage operations.
     * 
     * @return the S3Client instance
     */
    protected S3Client getS3Client() {
        return s3Client;
    }
    
    /**
     * Returns the SQS endpoint URL.
     * 
     * @return the SQS endpoint URL
     */
    protected String getSqsEndpoint() {
        return localstack.getEndpointOverride(LocalStackContainer.Service.SQS).toString();
    }
    
    /**
     * Returns the S3 endpoint URL.
     * 
     * @return the S3 endpoint URL
     */
    protected String getS3Endpoint() {
        return localstack.getEndpointOverride(LocalStackContainer.Service.S3).toString();
    }
    
    /**
     * Returns the AWS region for the LocalStack instance.
     * 
     * @return the region string
     */
    protected String getRegion() {
        return localstack.getRegion();
    }
    
    /**
     * Returns the AWS access key ID for authentication.
     * 
     * @return the access key ID
     */
    protected String getAccessKeyId() {
        return localstack.getAccessKey();
    }
    
    /**
     * Returns the AWS secret access key for authentication.
     * 
     * @return the secret access key
     */
    protected String getSecretAccessKey() {
        return localstack.getSecretKey();
    }
    
    /**
     * Creates a new SQS queue with the given name.
     * 
     * @param queueName the name of the queue to create
     * @return the queue URL
     */
    protected String createQueue(String queueName) {
        return sqsClient.createQueue(builder -> builder.queueName(queueName))
            .queueUrl();
    }
    
    /**
     * Creates a new S3 bucket with the given name.
     * 
     * @param bucketName the name of the bucket to create
     */
    protected void createBucket(String bucketName) {
        s3Client.createBucket(builder -> builder.bucket(bucketName));
    }
}
