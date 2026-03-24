package com.hr.analytics.career.infrastructure.aws;

import com.hr.analytics.career.domain.model.TimelineSnapshot;
import com.hr.analytics.career.infrastructure.config.ReplayProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fasterxml.jackson.databind.SerializationFeature;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import java.util.logging.Logger;

/**
 * S3 service for backing up timeline snapshots.
 * 
 * <p>This service provides backup and restore functionality for snapshots
 * using AWS S3 (or LocalStack for local development).</p>
 * 
 * <h2>Backup Structure:</h2>
 * <pre>
 * s3://employee-snapshots/
 *   ├── {employeeId}/
 *   │   ├── snapshot-{version}-{timestamp}.json
 *   │   └── snapshot-{version}-{timestamp}.json
 *   └── latest/
 *       └── {employeeId}.json
 * </pre>
 */
@ApplicationScoped
public class S3BackupService {

    private static final Logger LOGGER = Logger.getLogger(S3BackupService.class.getName());
    private static final String LATEST_PREFIX = "latest/";

    private final ReplayProperties properties;
    private S3Client s3Client;
    private final ObjectMapper objectMapper;

    @Inject
    public S3BackupService(ReplayProperties properties) {
        this.properties = properties;
        this.objectMapper = createObjectMapper();
    }

    @PostConstruct
    public void initialize() {
        this.s3Client = createS3Client();
        ensureBucketExists();
        LOGGER.info("S3BackupService initialized with bucket: " + properties.getS3Bucket());
    }

    private ObjectMapper createObjectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        return mapper;
    }

    private S3Client createS3Client() {
        if (properties.isLocalStackEnabled()) {
            LOGGER.info("Creating S3 client for LocalStack at: " + properties.getS3Endpoint());
            return S3Client.builder()
                .endpointOverride(URI.create(properties.getS3Endpoint()))
                .region(Region.of(properties.getAwsRegion()))
                .credentialsProvider(StaticCredentialsProvider.create(
                    AwsBasicCredentials.create("test", "test")))
                .forcePathStyle(true)
                .build();
        } else {
            LOGGER.info("Creating S3 client for AWS");
            return S3Client.builder()
                .region(Region.of(properties.getAwsRegion()))
                .build();
        }
    }

    private void ensureBucketExists() {
        String bucket = properties.getS3Bucket();
        
        try {
            HeadBucketRequest request = HeadBucketRequest.builder()
                .bucket(bucket)
                .build();
            s3Client.headBucket(request);
            LOGGER.fine("Bucket exists: " + bucket);
        } catch (NoSuchBucketException e) {
            LOGGER.info("Creating bucket: " + bucket);
            CreateBucketRequest request = CreateBucketRequest.builder()
                .bucket(bucket)
                .build();
            s3Client.createBucket(request);
            LOGGER.info("Bucket created: " + bucket);
        } catch (S3Exception e) {
            LOGGER.warning("Error checking bucket: " + e.getMessage());
        }
    }

    /**
     * Backs up a snapshot to S3.
     * 
     * @param snapshot the snapshot to backup
     * @return the S3 object key
     */
    public String backupSnapshot(TimelineSnapshot snapshot) {
        if (!properties.isSnapshotBackupEnabled()) {
            LOGGER.fine("Snapshot backup is disabled");
            return null;
        }

        try {
            String snapshotKey = generateSnapshotKey(snapshot);
            String json = objectMapper.writeValueAsString(snapshot);

            // Upload to employee-specific path
            PutObjectRequest putRequest = PutObjectRequest.builder()
                .bucket(properties.getS3Bucket())
                .key(snapshotKey)
                .contentType("application/json")
                .metadata(java.util.Map.of(
                    "employee-id", snapshot.getEmployeeId(),
                    "version", String.valueOf(snapshot.getVersion()),
                    "captured-at", snapshot.getCapturedAt().toString()
                ))
                .build();

            s3Client.putObject(putRequest, RequestBody.fromString(json));

            // Also upload to "latest" path
            String latestKey = LATEST_PREFIX + snapshot.getEmployeeId() + ".json";
            PutObjectRequest latestRequest = PutObjectRequest.builder()
                .bucket(properties.getS3Bucket())
                .key(latestKey)
                .contentType("application/json")
                .build();

            s3Client.putObject(latestRequest, RequestBody.fromString(json));

            LOGGER.info("Backed up snapshot to S3: " + snapshotKey);
            return snapshotKey;

        } catch (Exception e) {
            LOGGER.severe("Failed to backup snapshot to S3: " + e.getMessage());
            return null;
        }
    }

    /**
     * Restores a snapshot from S3.
     * 
     * @param employeeId the employee ID
     * @param snapshotId the snapshot ID
     * @return the restored snapshot, or empty if not found
     */
    public Optional<TimelineSnapshot> restoreSnapshot(String employeeId, String snapshotId) {
        try {
            String key = generateSnapshotKeyFromId(employeeId, snapshotId);
            
            GetObjectRequest getRequest = GetObjectRequest.builder()
                .bucket(properties.getS3Bucket())
                .key(key)
                .build();

            ResponseBytes<GetObjectResponse> responseBytes = s3Client.getObjectAsBytes(getRequest);
            String json = responseBytes.asUtf8String();
            TimelineSnapshot snapshot = objectMapper.readValue(json, TimelineSnapshot.class);
            
            LOGGER.info("Restored snapshot from S3: " + key);
            return Optional.of(snapshot);

        } catch (Exception e) {
            LOGGER.warning("Failed to restore snapshot from S3: " + e.getMessage());
            return Optional.empty();
        }
    }

    /**
     * Gets the latest snapshot for an employee from S3.
     * 
     * @param employeeId the employee ID
     * @return the latest snapshot, or empty if not found
     */
    public Optional<TimelineSnapshot> getLatestSnapshot(String employeeId) {
        try {
            String latestKey = LATEST_PREFIX + employeeId + ".json";
            
            GetObjectRequest getRequest = GetObjectRequest.builder()
                .bucket(properties.getS3Bucket())
                .key(latestKey)
                .build();

            ResponseBytes<GetObjectResponse> responseBytes = s3Client.getObjectAsBytes(getRequest);
            String json = responseBytes.asUtf8String();
            TimelineSnapshot snapshot = objectMapper.readValue(json, TimelineSnapshot.class);
            
            LOGGER.fine("Retrieved latest snapshot from S3 for employee: " + employeeId);
            return Optional.of(snapshot);

        } catch (Exception e) {
            LOGGER.fine("Failed to get latest snapshot from S3: " + e.getMessage());
            return Optional.empty();
        }
    }

    /**
     * Generates an S3 key for a snapshot.
     */
    private String generateSnapshotKey(TimelineSnapshot snapshot) {
        String timestamp = DateTimeFormatter.ISO_INSTANT.format(snapshot.getCapturedAt());
        return String.format("%s/snapshot-v%d-%s.json",
            snapshot.getEmployeeId(),
            snapshot.getVersion(),
            timestamp.replace(":", "-"));
    }

    /**
     * Generates an S3 key from employee ID and snapshot ID.
     */
    private String generateSnapshotKeyFromId(String employeeId, String snapshotId) {
        // This is a simplified version - in production, you might need to list objects
        return String.format("%s/%s.json", employeeId, snapshotId);
    }

    /**
     * Checks if S3 backup is enabled.
     * 
     * @return true if backup is enabled
     */
    public boolean isBackupEnabled() {
        return properties.isSnapshotBackupEnabled();
    }

    /**
     * Gets the S3 bucket name.
     * 
     * @return the bucket name
     */
    public String getBucketName() {
        return properties.getS3Bucket();
    }
}
