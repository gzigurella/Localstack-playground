package com.hr.analytics.career.infrastructure.persistence.mongodb;

import com.hr.analytics.career.domain.model.CareerTimeline;
import com.hr.analytics.career.domain.model.TimelineRepository;
import com.hr.analytics.career.infrastructure.config.ReplayProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.Sorts;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.bson.Document;
import org.bson.conversions.Bson;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Logger;

/**
 * MongoDB implementation of the TimelineRepository.
 * 
 * <p>This repository reads events from the same MongoDB collection used by
 * the employee-processing module, allowing the career-replay module to
 * access the event store for replay operations.</p>
 */
@ApplicationScoped
public class MongoTimelineRepository implements TimelineRepository {

    private static final Logger LOGGER = Logger.getLogger(MongoTimelineRepository.class.getName());
    private static final String AGGREGATE_TYPE = "Employee";

    private final MongoCollection<Document> eventCollection;
    private final ObjectMapper objectMapper;

    @Inject
    public MongoTimelineRepository(MongoClient mongoClient, ReplayProperties properties) {
        MongoDatabase database = mongoClient.getDatabase(properties.getMongoDatabase());
        this.eventCollection = database.getCollection(properties.getEventsCollection());
        this.objectMapper = createObjectMapper();
        
        initializeIndexes();
        LOGGER.info("MongoTimelineRepository initialized");
    }

    private ObjectMapper createObjectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        return mapper;
    }

    private void initializeIndexes() {
        // Ensure indexes exist for efficient queries
        IndexOptions uniqueOptions = new IndexOptions().unique(true);
        
        eventCollection.createIndex(
            Indexes.compoundIndex(
                Indexes.ascending("aggregateId"),
                Indexes.ascending("aggregateType"),
                Indexes.ascending("version")
            ),
            uniqueOptions
        );
        
        eventCollection.createIndex(
            Indexes.compoundIndex(
                Indexes.ascending("aggregateId"),
                Indexes.ascending("aggregateType"),
                Indexes.descending("occurredAt")
            )
        );
        
        LOGGER.info("MongoDB indexes verified");
    }

    @Override
    public CareerTimeline findByEmployeeId(String employeeId) {
        LOGGER.fine("Loading timeline for employee: " + employeeId);

        Bson filter = Filters.and(
            Filters.eq("aggregateId", employeeId),
            Filters.eq("aggregateType", AGGREGATE_TYPE)
        );

        List<CareerTimeline.TimelineEvent> events = new ArrayList<>();
        
        eventCollection.find(filter)
            .sort(Sorts.ascending("version"))
            .forEach(doc -> {
                CareerTimeline.TimelineEvent event = documentToEvent(doc);
                events.add(event);
            });

        if (events.isEmpty()) {
            return null;
        }

        return CareerTimeline.reconstitute(employeeId, events, null);
    }

    @Override
    public void save(CareerTimeline timeline) {
        // This repository is primarily read-only from the event store perspective
        // Events are written by the employee-processing module
        LOGGER.warning("Save called on read-only timeline repository - events are managed by employee-processing module");
    }

    @Override
    public boolean exists(String employeeId) {
        Bson filter = Filters.and(
            Filters.eq("aggregateId", employeeId),
            Filters.eq("aggregateType", AGGREGATE_TYPE)
        );

        return eventCollection.countDocuments(filter) > 0;
    }

    @Override
    public void delete(String employeeId) {
        // This repository is read-only from the event store perspective
        LOGGER.warning("Delete called on read-only timeline repository - events are managed by employee-processing module");
    }

    /**
     * Loads events after a specific version.
     * 
     * @param employeeId the employee ID
     * @param afterVersion the version to start after
     * @return list of events after the version
     */
    public List<CareerTimeline.TimelineEvent> loadEventsAfterVersion(String employeeId, long afterVersion) {
        Bson filter = Filters.and(
            Filters.eq("aggregateId", employeeId),
            Filters.eq("aggregateType", AGGREGATE_TYPE),
            Filters.gt("version", afterVersion)
        );

        List<CareerTimeline.TimelineEvent> events = new ArrayList<>();
        
        eventCollection.find(filter)
            .sort(Sorts.ascending("version"))
            .forEach(doc -> {
                CareerTimeline.TimelineEvent event = documentToEvent(doc);
                events.add(event);
            });

        return events;
    }

    /**
     * Loads events within a time range.
     * 
     * @param employeeId the employee ID
     * @param start the start timestamp (inclusive)
     * @param end the end timestamp (exclusive)
     * @return list of events in the range
     */
    public List<CareerTimeline.TimelineEvent> loadEventsInRange(
            String employeeId, 
            Instant start, 
            Instant end) {
        
        Bson filter = Filters.and(
            Filters.eq("aggregateId", employeeId),
            Filters.eq("aggregateType", AGGREGATE_TYPE),
            Filters.gte("occurredAt", start.toString()),
            Filters.lt("occurredAt", end.toString())
        );

        List<CareerTimeline.TimelineEvent> events = new ArrayList<>();
        
        eventCollection.find(filter)
            .sort(Sorts.ascending("version"))
            .forEach(doc -> {
                CareerTimeline.TimelineEvent event = documentToEvent(doc);
                events.add(event);
            });

        return events;
    }

    /**
     * Gets the current version for an employee.
     * 
     * @param employeeId the employee ID
     * @return the current version, or 0 if no events exist
     */
    public long getCurrentVersion(String employeeId) {
        Bson filter = Filters.and(
            Filters.eq("aggregateId", employeeId),
            Filters.eq("aggregateType", AGGREGATE_TYPE)
        );

        Document lastEvent = eventCollection.find(filter)
            .sort(Sorts.descending("version"))
            .limit(1)
            .first();

        if (lastEvent == null) {
            return 0L;
        }

        return lastEvent.getLong("version");
    }

    /**
     * Gets statistics for an employee's timeline.
     * 
     * @param employeeId the employee ID
     * @return statistics map
     */
    public Map<String, Object> getStats(String employeeId) {
        Bson filter = Filters.and(
            Filters.eq("aggregateId", employeeId),
            Filters.eq("aggregateType", AGGREGATE_TYPE)
        );

        long count = eventCollection.countDocuments(filter);
        long currentVersion = getCurrentVersion(employeeId);

        // Get first and last event timestamps
        Document firstEvent = eventCollection.find(filter)
            .sort(Sorts.ascending("version"))
            .limit(1)
            .first();
        
        Document lastEvent = eventCollection.find(filter)
            .sort(Sorts.descending("version"))
            .limit(1)
            .first();

        Map<String, Object> stats = new HashMap<>();
        stats.put("employeeId", employeeId);
        stats.put("eventCount", count);
        stats.put("currentVersion", currentVersion);
        stats.put("firstEventAt", firstEvent != null ? firstEvent.getString("occurredAt") : null);
        stats.put("lastEventAt", lastEvent != null ? lastEvent.getString("occurredAt") : null);

        return stats;
    }

    @SuppressWarnings("unchecked")
    private CareerTimeline.TimelineEvent documentToEvent(Document doc) {
        String eventDataStr = doc.getString("eventData");
        Map<String, Object> eventData;
        
        try {
            eventData = objectMapper.readValue(eventDataStr, Map.class);
        } catch (Exception e) {
            LOGGER.warning("Failed to parse event data: " + e.getMessage());
            eventData = new HashMap<>();
        }

        return new CareerTimeline.TimelineEvent(
            doc.getString("eventId"),
            doc.getString("aggregateId"),
            doc.getString("aggregateType"),
            doc.getLong("version"),
            doc.getString("eventType"),
            Instant.parse(doc.getString("occurredAt")),
            eventData
        );
    }
}
