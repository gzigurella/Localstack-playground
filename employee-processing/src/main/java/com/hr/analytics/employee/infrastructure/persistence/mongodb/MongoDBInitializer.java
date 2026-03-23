package com.hr.analytics.employee.infrastructure.persistence.mongodb;

import com.mongodb.MongoCommandException;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.IndexOptions;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import jakarta.enterprise.context.ApplicationScoped;
import org.bson.Document;

import java.util.Arrays;

@ApplicationScoped
public class MongoDBInitializer {

    private static final String HOST = getConfig("mongodb.host", "localhost");
    private static final int PORT = Integer.parseInt(getConfig("mongodb.port", "27017"));
    private static final String DATABASE = getConfig("mongodb.database", "hr_analytics");
    private static final String USERNAME = getConfig("mongodb.username", "hr_admin");
    private static final String PASSWORD = getConfig("mongodb.password", "hr_admin_password");

    private static final String EVENTS_COLLECTION = "events";
    private static final String PROJECTIONS_COLLECTION = "projections";

    private MongoClient mongoClient;
    private MongoDatabase database;

    public MongoClient getMongoClient() {
        return mongoClient;
    }

    public MongoDatabase getDatabase() {
        return database;
    }

    @PostConstruct
    public void initialize() {
        String connectionString = buildConnectionString();
        mongoClient = MongoClients.create(connectionString);
        database = mongoClient.getDatabase(DATABASE);

        createCollectionIfNotExists(EVENTS_COLLECTION);
        createCollectionIfNotExists(PROJECTIONS_COLLECTION);
        createIndexes();
    }

    @PreDestroy
    public void shutdown() {
        if (mongoClient != null) {
            mongoClient.close();
        }
    }

    private String buildConnectionString() {
        return String.format(
                "mongodb://%s:%s@%s:%d/%s?authSource=admin",
                USERNAME, PASSWORD, HOST, PORT, DATABASE
        );
    }

    private void createCollectionIfNotExists(String collectionName) {
        boolean collectionExists = database.listCollectionNames()
                .into(new java.util.ArrayList<>())
                .contains(collectionName);

        if (!collectionExists) {
            database.createCollection(collectionName);
        }
    }

    private void createIndexes() {
        createUniqueIndex(
                EVENTS_COLLECTION,
                Arrays.asList("aggregateType", "aggregateId", "version")
        );

        createIndex(
                EVENTS_COLLECTION,
                Arrays.asList("eventType", "occurredAt")
        );

        createIndex(
                EVENTS_COLLECTION,
                Arrays.asList("aggregateType", "occurredAt")
        );
    }

    private void createIndex(String collectionName, java.util.List<String> fields) {
        try {
            var collection = database.getCollection(collectionName);
            Document indexKeys = new Document();
            for (String field : fields) {
                indexKeys.append(field, 1);
            }
            collection.createIndex(indexKeys);
        } catch (MongoCommandException e) {
            if (!e.getErrorMessage().contains("already exists")) {
                throw new RuntimeException("Failed to create index on " + collectionName + ": " + fields, e);
            }
        }
    }

    private void createUniqueIndex(String collectionName, java.util.List<String> fields) {
        try {
            var collection = database.getCollection(collectionName);
            Document indexKeys = new Document();
            for (String field : fields) {
                indexKeys.append(field, 1);
            }
            IndexOptions indexOptions = new IndexOptions().unique(true);
            collection.createIndex(indexKeys, indexOptions);
        } catch (MongoCommandException e) {
            if (!e.getErrorMessage().contains("already exists")) {
                throw new RuntimeException("Failed to create unique index on " + collectionName + ": " + fields, e);
            }
        }
    }

    private static String getConfig(String key, String defaultValue) {
        String value = System.getProperty(key);
        if (value != null && !value.isBlank()) {
            return value;
        }
        value = System.getenv(key);
        if (value != null && !value.isBlank()) {
            return value;
        }
        return defaultValue;
    }
}
