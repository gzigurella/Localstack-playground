package com.hr.analytics.employee.infrastructure.persistence.mongodb;

import com.mongodb.ConnectionString;
import com.mongodb.MongoClientSettings;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.MongoIterable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.util.ArrayList;
import java.util.List;

/**
 * Base class for MongoDB integration tests using TestContainers.
 * 
 * <p>This abstract class provides a reusable MongoDB test container configuration
 * that can be extended by any test class requiring MongoDB integration.</p>
 * 
 * <h2>Features:</h2>
 * <ul>
 *   <li>Automatic MongoDB container lifecycle management</li>
 *   <li>Connection string and client initialization</li>
 *   <li>Automatic cleanup of all collections after each test</li>
 *   <li>System property configuration for test configuration</li>
 * </ul>
 * 
 * <h2>Usage:</h2>
 * <pre>{@code
 * class MyRepositoryTest extends AbstractMongoTest {
 *     
 *     @Test
 *     void shouldSaveEmployee() {
 *         MongoCollection<Document> collection = database.getCollection("employees");
 *         // ... test code
 *     }
 * }
 * }</pre>
 * 
 * @see MongoDBContainer
 * @see Testcontainers
 */
@Testcontainers
public abstract class AbstractMongoTest {
    
    private static final String MONGODB_IMAGE = "mongo:7.0";
    private static final String TEST_DATABASE_NAME = "hr_analytics_test";
    
    /**
     * MongoDB container instance shared across all test classes.
     * Uses the mongo:7.0 Docker image.
     */
    @Container
    protected static final MongoDBContainer mongoDBContainer = 
        new MongoDBContainer(DockerImageName.parse(MONGODB_IMAGE));
    
    protected static MongoClient mongoClient;
    protected static MongoDatabase database;
    
    /**
     * Initializes the MongoDB client and database connection.
     * Sets system properties for configuration injection.
     */
    @BeforeAll
    static void setupMongo() {
        mongoDBContainer.start();
        
        // Set system properties for configuration
        System.setProperty("mongodb.host", mongoDBContainer.getHost());
        System.setProperty("mongodb.port", String.valueOf(mongoDBContainer.getFirstMappedPort()));
        System.setProperty("mongodb.database", TEST_DATABASE_NAME);
        
        // Initialize MongoDB client with connection settings
        ConnectionString connectionString = new ConnectionString(mongoDBContainer.getConnectionString());
        MongoClientSettings settings = MongoClientSettings.builder()
            .applyConnectionString(connectionString)
            .build();
        
        mongoClient = MongoClients.create(settings);
        database = mongoClient.getDatabase(TEST_DATABASE_NAME);
    }
    
    /**
     * Cleans up all collections in the test database after each test.
     * This ensures test isolation and prevents data leakage between tests.
     */
    @AfterEach
    void cleanup() {
        if (database != null) {
            // Drop all collections to ensure clean state
            MongoIterable<String> collectionNames = database.listCollectionNames();
            List<String> collections = new ArrayList<>();
            collectionNames.into(collections);
            
            for (String collectionName : collections) {
                // Skip system collections
                if (!collectionName.startsWith("system.")) {
                    database.getCollection(collectionName).drop();
                }
            }
        }
    }
    
    /**
     * Returns the MongoDB connection string for the test container.
     * 
     * @return the connection string
     */
    protected String getConnectionString() {
        return mongoDBContainer.getConnectionString();
    }
    
    /**
     * Returns the host address of the MongoDB container.
     * 
     * @return the host address
     */
    protected String getHost() {
        return mongoDBContainer.getHost();
    }
    
    /**
     * Returns the mapped port for MongoDB connections.
     * 
     * @return the mapped port number
     */
    protected int getPort() {
        return mongoDBContainer.getFirstMappedPort();
    }
    
    /**
     * Returns the test database name.
     * 
     * @return the database name
     */
    protected String getDatabaseName() {
        return TEST_DATABASE_NAME;
    }
    
    /**
     * Returns the MongoDB database instance for direct operations.
     * 
     * @return the MongoDatabase instance
     */
    protected MongoDatabase getDatabase() {
        return database;
    }
    
    /**
     * Returns the MongoDB client instance.
     * 
     * @return the MongoClient instance
     */
    protected MongoClient getMongoClient() {
        return mongoClient;
    }
}
