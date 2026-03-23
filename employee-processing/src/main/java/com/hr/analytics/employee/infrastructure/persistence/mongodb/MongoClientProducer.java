package com.hr.analytics.employee.infrastructure.persistence.mongodb;

import com.hr.analytics.employee.infrastructure.config.InfrastructureProperties;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.MongoClientSettings;
import com.mongodb.ConnectionString;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Singleton;

@ApplicationScoped
public class MongoClientProducer {

    private final InfrastructureProperties properties;

    public MongoClientProducer(InfrastructureProperties properties) {
        this.properties = properties;
    }

    @Produces
    @Singleton
    public MongoClient createMongoClient() {
        ConnectionString connectionString = new ConnectionString(properties.getMongoUri());
        MongoClientSettings settings = MongoClientSettings.builder()
            .applyConnectionString(connectionString)
            .build();
        return MongoClients.create(settings);
    }
}
