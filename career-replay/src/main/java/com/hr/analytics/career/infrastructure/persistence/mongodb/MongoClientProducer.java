package com.hr.analytics.career.infrastructure.persistence.mongodb;

import com.hr.analytics.career.infrastructure.config.ReplayProperties;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.MongoClientSettings;
import com.mongodb.ConnectionString;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Singleton;

import java.util.logging.Logger;

/**
 * CDI producer for MongoDB client.
 * 
 * <p>Creates and manages the MongoDB client instance for the career-replay module.
 * This client connects to the same MongoDB instance used by employee-processing
 * to access the shared event store.</p>
 */
@ApplicationScoped
public class MongoClientProducer {

    private static final Logger LOGGER = Logger.getLogger(MongoClientProducer.class.getName());

    private final ReplayProperties properties;

    public MongoClientProducer(ReplayProperties properties) {
        this.properties = properties;
    }

    @Produces
    @Singleton
    public MongoClient createMongoClient() {
        String mongoUri = buildMongoUri();
        
        LOGGER.info("Creating MongoDB client for: " + maskUri(mongoUri));
        
        ConnectionString connectionString = new ConnectionString(mongoUri);
        MongoClientSettings settings = MongoClientSettings.builder()
            .applyConnectionString(connectionString)
            .build();
        
        MongoClient client = MongoClients.create(settings);
        
        LOGGER.info("MongoDB client created successfully");
        return client;
    }

    /**
     * Builds the MongoDB URI from configuration properties.
     */
    private String buildMongoUri() {
        String uri = properties.getMongoUri();
        
        // If the URI is not a full connection string, build one from components
        if (!uri.startsWith("mongodb://") && !uri.startsWith("mongodb+srv://")) {
            uri = String.format("mongodb://%s:%d/%s",
                properties.getMongoHost(),
                properties.getMongoPort(),
                properties.getMongoDatabase());
        }
        
        return uri;
    }

    /**
     * Masks sensitive parts of the URI for logging.
     */
    private String maskUri(String uri) {
        if (uri == null) {
            return "null";
        }
        if (uri.contains("@")) {
            int atIndex = uri.indexOf("@");
            int protocolEnd = uri.indexOf("://") + 3;
            return uri.substring(0, protocolEnd) + "***:***@" + uri.substring(atIndex + 1);
        }
        return uri;
    }
}
