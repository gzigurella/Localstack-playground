package com.hr.analytics.employee.infrastructure.persistence.mongodb;

import com.hr.analytics.employee.domain.event.DomainEvent;
import com.hr.analytics.employee.infrastructure.config.InfrastructureProperties;
import com.hr.analytics.employee.infrastructure.exception.OptimisticConcurrencyException;
import com.hr.analytics.employee.infrastructure.exception.PersistenceException;
import com.hr.analytics.employee.infrastructure.persistence.EventStore;
import com.hr.analytics.employee.infrastructure.serialization.DomainEventSerializer;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.result.InsertOneResult;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.bson.Document;
import org.bson.conversions.Bson;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

@ApplicationScoped
public class MongoEventStore implements EventStore {

    private static final Logger LOGGER = Logger.getLogger(MongoEventStore.class.getName());

    private final MongoCollection<Document> eventCollection;
    private final DomainEventSerializer eventSerializer;

    @Inject
    public MongoEventStore(MongoClient mongoClient, InfrastructureProperties properties, DomainEventSerializer eventSerializer) {
        MongoDatabase database = mongoClient.getDatabase(properties.getMongoDatabase());
        this.eventCollection = database.getCollection(properties.getEventStoreCollection());
        this.eventSerializer = eventSerializer;
        initializeIndexes();
        LOGGER.info("MongoEventStore initialized");
    }

    private void initializeIndexes() {
        IndexOptions options = new IndexOptions().unique(true);
        eventCollection.createIndex(Indexes.compoundIndex(
            Indexes.ascending("aggregateId"),
            Indexes.ascending("aggregateType"),
            Indexes.ascending("version")
        ), options);
        LOGGER.info("Created unique index on (aggregateId, aggregateType, version)");
    }

    @Override
    public void saveEvents(String aggregateId, String aggregateType, List<DomainEvent> events, long expectedVersion) {
        if (events == null || events.isEmpty()) {
            return;
        }

        long currentVersion = getCurrentVersion(aggregateId, aggregateType);
        if (currentVersion != expectedVersion) {
            throw new OptimisticConcurrencyException(aggregateId, expectedVersion, currentVersion);
        }

        try {
            long newVersion = currentVersion;
            for (DomainEvent event : events) {
                newVersion++;
                Document eventDoc = new Document()
                    .append("_id", event.eventId())
                    .append("eventId", event.eventId())
                    .append("aggregateId", aggregateId)
                    .append("aggregateType", aggregateType)
                    .append("version", newVersion)
                    .append("eventType", event.eventType())
                    .append("occurredAt", event.occurredAt().toString())
                    .append("eventData", eventSerializer.serialize(event));

                InsertOneResult result = eventCollection.insertOne(eventDoc);
                LOGGER.fine("Saved event " + event.eventType() + " for aggregate " + aggregateId + " version " + newVersion);
            }
        } catch (Exception e) {
            throw new PersistenceException("Failed to save events for aggregate: " + aggregateId, e);
        }
    }

    @Override
    public List<DomainEvent> loadEvents(String aggregateId, String aggregateType) {
        try {
            Bson filter = Filters.and(
                Filters.eq("aggregateId", aggregateId),
                Filters.eq("aggregateType", aggregateType)
            );

            List<DomainEvent> events = new ArrayList<>();
            eventCollection.find(filter)
                .sort(new Document("version", 1))
                .forEach(doc -> {
                    String eventData = doc.getString("eventData");
                    DomainEvent event = eventSerializer.deserialize(eventData);
                    events.add(event);
                });

            LOGGER.fine("Loaded " + events.size() + " events for aggregate " + aggregateId);
            return events;
        } catch (Exception e) {
            throw new PersistenceException("Failed to load events for aggregate: " + aggregateId, e);
        }
    }

    @Override
    public long getCurrentVersion(String aggregateId, String aggregateType) {
        try {
            Bson filter = Filters.and(
                Filters.eq("aggregateId", aggregateId),
                Filters.eq("aggregateType", aggregateType)
            );

            Document lastEvent = eventCollection.find(filter)
                .sort(new Document("version", -1))
                .first();

            if (lastEvent == null) {
                return 0L;
            }

            return lastEvent.getLong("version");
        } catch (Exception e) {
            throw new PersistenceException("Failed to get current version for aggregate: " + aggregateId, e);
        }
    }
}
