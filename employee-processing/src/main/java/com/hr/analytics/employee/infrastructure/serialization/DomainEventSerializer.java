package com.hr.analytics.employee.infrastructure.serialization;

import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.annotation.JsonTypeName;
import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.jsr310.JavaTimeModule;
import com.hr.analytics.employee.domain.event.DomainEvent;
import com.hr.analytics.employee.domain.event.EmployeeCreated;
import com.hr.analytics.employee.domain.event.EmployeePromoted;
import com.hr.analytics.employee.domain.event.EmployeeTerminated;
import com.hr.analytics.employee.domain.event.PositionChanged;
import com.hr.analytics.employee.domain.event.SalaryChanged;

import java.io.IOException;
import java.io.StringWriter;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * JSON serializer for domain events using Jackson.
 * 
 * <p>This serializer handles polymorphic serialization of the sealed {@link DomainEvent} interface
 * and its implementations. It uses Jackson's {@link JsonTypeInfo} annotation to preserve
 * event type information during serialization, allowing for proper deserialization back to the correct
 * event type.</p>
 * 
 * <p>Thread-safe and handles concurrent access safely.</p>
 */
public class DomainEventSerializer {

    private static final Logger LOGGER = Logger.getLogger(DomainEventSerializer.class.getName());
    private final ObjectMapper objectMapper;
    private final Map<String, Class<? extends DomainEvent>> eventTypeRegistry = new ConcurrentHashMap<>();

    /**
     * Creates a new DomainEventSerializer.
     * 
     * @param objectMapper the Jackson ObjectMapper
     */
    @Inject
    public DomainEventSerializer(ObjectMapper objectMapper) {
        this.objectMapper = Objects.requireNonNull(objectMapper, "ObjectMapper cannot be null");
        
        // Register all known domain event types
        registerEventType(EmployeeCreated.class);
        registerEventType(EmployeePromoted.class);
        registerEventType(EmployeeTerminated.class);
        registerEventType(PositionChanged.class);
        registerEventType(SalaryChanged.class);
        
        LOGGER.info("DomainEventSerializer initialized with {} event types", eventTypeRegistry.size());
    }

    /**
     * Registers a domain event type.
     * 
     * @param eventTypeClass the event type class
     */
    private void registerEventType(Class<? extends DomainEvent> eventTypeClass) {
        String typeName = eventTypeClass.getSimpleName();
        eventTypeRegistry.put(typeName, eventTypeClass);
        LOGGER.fine("Registered event type: {}", typeName);
    }

    /**
     * Serializes a domain event to JSON.
     * 
     * @param event the domain event to serialize
     * @return the JSON string representation
     * @throws EventSerializationException if serialization fails
     */
    public String serialize(DomainEvent event) {
        Objects.requireNonNull(event, "Event cannot be null");
        
        try {
            // Create a type info map
            Map<String, Object> typeInfo = new HashMap<>();
            typeInfo.put("@type", event.eventType());
            
            // Create the event data map
            Map<String, Object> eventData = event.eventData();
            
            // Convert to JSON
            return objectMapper.writeValueAsString(objectMapper.writeValueAsBytes(eventData));
        } catch (Exception e) {
            throw new EventSerializationException("Failed to serialize event: " + event.eventType(), e);
        }
    }

    /**
     * Deserializes JSON to a domain event.
     * 
     * @param json the JSON string to deserialize
     * @return the deserialized domain event
     * @throws EventSerializationException if deserialization fails or unknown event type
     */
    public DomainEvent deserialize(String json) {
        Objects.requireNonNull(json, "JSON cannot be null");
        
        try {
            JsonNode rootNode = objectMapper.readTree(json);
            String typeName = rootNode.get("@type").asText();
            
            if (typeName == null) {
                throw new EventSerializationException("Missing @type field in JSON: " + json);
            }
            
            Class<? extends DomainEvent> eventType = eventTypeRegistry.get(typeName);
            if (eventType == null) {
                throw new EventSerializationException("Unknown event type: " + typeName);
            }
            
            // Deserialize to the event type
            return objectMapper.treeToValue(json, eventType);
        } catch (Exception e) {
            throw new EventSerializationException("Failed to deserialize event: " + typeName, e);
        }
    }

    /**
     * Serializes a list of domain events to JSON.
     * 
     * @param events the list of domain events to serialize
     * @return the JSON string representation
     * @throws EventSerializationException if serialization fails
     */
    public String serializeEvents(java.util.List<DomainEvent> events) {
        Objects.requireNonNull(events, "Events list cannot be null");
        
        try {
            StringBuilder sb = new StringBuilder("[");
            for (DomainEvent event : events) {
                sb.append(serialize(event));
                if (sb.length() > 1) {
                    sb.append(",");
                }
            }
            sb.append("]");
            return sb.toString();
        } catch (Exception e) {
            throw new EventSerializationException("Failed to serialize events list", e);
        }
    }

    /**
     * Deserializes a JSON array to a list of domain events.
     * 
     * @param json the JSON string array to deserialize
     * @return the list of domain events
     * @throws EventSerializationException if deserialization fails
     */
    public java.util.List<DomainEvent> deserializeEvents(String json) {
        Objects.requireNonNull(json, "JSON cannot be null");
        
        try {
            JsonNode arrayNode = objectMapper.readTree(json);
            List<DomainEvent> events = new ArrayList<>();
            
            for (JsonNode eventNode : arrayNode) {
                DomainEvent event = deserialize(eventNode.toString());
                events.add(event);
            }
            
            return events;
        } catch (Exception e) {
            throw new EventSerializationException("Failed to deserialize events array", e);
        }
    }

    /**
     * Gets all registered event type names.
     * 
     * @return a set of registered event type names
     */
    public java.util.Set<String> getRegisteredEventTypes() {
        return Collections.unmodifiableSet(eventTypeRegistry.keySet());
    }

    /**
     * Gets the object mapper.
     * 
     * @return the object mapper
     */
    public ObjectMapper getObjectMapper() {
        return objectMapper;
    }
}
