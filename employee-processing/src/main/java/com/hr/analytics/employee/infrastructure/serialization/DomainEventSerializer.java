package com.hr.analytics.employee.infrastructure.serialization;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.hr.analytics.employee.domain.event.DomainEvent;
import com.hr.analytics.employee.domain.event.EmployeeCreated;
import com.hr.analytics.employee.domain.event.EmployeePromoted;
import com.hr.analytics.employee.domain.event.EmployeeTerminated;
import com.hr.analytics.employee.domain.event.PositionChanged;
import com.hr.analytics.employee.domain.event.SalaryChanged;
import com.hr.analytics.employee.infrastructure.exception.EventSerializationException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;

@ApplicationScoped
public class DomainEventSerializer {

    private static final Logger LOGGER = Logger.getLogger(DomainEventSerializer.class.getName());
    
    private final ObjectMapper objectMapper;
    private final Map<String, Class<? extends DomainEvent>> eventTypeRegistry = new ConcurrentHashMap<>();

    public DomainEventSerializer() {
        this.objectMapper = createObjectMapper();
        
        registerEventType(EmployeeCreated.class);
        registerEventType(EmployeePromoted.class);
        registerEventType(EmployeeTerminated.class);
        registerEventType(PositionChanged.class);
        registerEventType(SalaryChanged.class);
        
        LOGGER.info("DomainEventSerializer initialized with " + eventTypeRegistry.size() + " event types");
    }

    @Produces
    public ObjectMapper createObjectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        return mapper;
    }

    private void registerEventType(Class<? extends DomainEvent> eventTypeClass) {
        String typeName = eventTypeClass.getSimpleName();
        eventTypeRegistry.put(typeName, eventTypeClass);
        LOGGER.fine("Registered event type: " + typeName);
    }

    public String serialize(DomainEvent event) {
        Objects.requireNonNull(event, "Event cannot be null");
        
        try {
            Map<String, Object> eventData = new HashMap<>(event.eventData());
            eventData.put("@type", event.eventType());
            
            return objectMapper.writeValueAsString(eventData);
        } catch (Exception e) {
            throw new EventSerializationException("Failed to serialize event: " + event.eventType(), e);
        }
    }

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
            
            return objectMapper.treeToValue(rootNode, eventType);
        } catch (Exception e) {
            throw new EventSerializationException("Failed to deserialize event", e);
        }
    }

    public String serializeEvents(List<DomainEvent> events) {
        Objects.requireNonNull(events, "Events list cannot be null");
        
        try {
            return objectMapper.writeValueAsString(events);
        } catch (Exception e) {
            throw new EventSerializationException("Failed to serialize events list", e);
        }
    }

    public List<DomainEvent> deserializeEvents(String json) {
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

    public Set<String> getRegisteredEventTypes() {
        return Collections.unmodifiableSet(new HashSet<>(eventTypeRegistry.keySet()));
    }

    public ObjectMapper getObjectMapper() {
        return objectMapper;
    }
}
