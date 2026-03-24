# Event Sourcing: Implementation Guide

> **A comprehensive guide to implementing Event Sourcing in enterprise applications**

---

## 1. What is Event Sourcing?

Event Sourcing is a powerful architectural pattern that fundamentally changes how we persist and retrieve application state. Instead of storing just the current state of an entity, we store the **sequence of events** that led to that state.

### Core Principle

```
┌─────────────────────────────────────────────────────────────────┐
│                    TRADITIONAL APPROACH                          │
│                                                                  │
│   ┌─────────┐        ┌─────────────┐        ┌─────────────┐     │
│   │ Command │  ───>  │   Handler   │  ───>  │   Database  │     │
│   └─────────┘        └─────────────┘        │  (Overwrite)│     │
│                                              └─────────────┘     │
│                                                     │            │
│                                                     ▼            │
│                                              ┌─────────────┐     │
│                                              │   Current   │     │
│                                              │    State    │     │
│                                              └─────────────┘     │
└─────────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────────┐
│                    EVENT SOURCING APPROACH                       │
│                                                                  │
│   ┌─────────┐        ┌─────────────┐        ┌─────────────┐     │
│   │ Command │  ───>  │   Handler   │  ───>  │ Event Store │     │
│   └─────────┘        └─────────────┘        │   (Append)  │     │
│                                              └─────────────┘     │
│                                                     │            │
│                                                     ▼            │
│                                              ┌─────────────┐     │
│                                              │   Event 1   │     │
│                                              │   Event 2   │     │
│                                              │   Event 3   │     │
│                                              │    ...      │     │
│                                              └─────────────┘     │
│                                                     │            │
│                                                     ▼            │
│                                              ┌─────────────┐     │
│                                              │   Replay    │     │
│                                              │    ────>    │     │
│                                              │ Final State │     │
│                                              └─────────────┘     │
└─────────────────────────────────────────────────────────────────┘
```

### Traditional vs Event Sourcing

| Aspect | Traditional (CRUD) | Event Sourcing |
|--------|-------------------|----------------|
| **Storage** | Current state only | All events (immutable) |
| **History** | Lost after updates | Complete audit trail |
| **Temporal Queries** | Not possible | State at any point in time |
| **Debugging** | Limited visibility | Full replay capability |
| **Audit** | Separate audit tables | Built-in audit trail |
| **Undo/Rollback** | Complex to implement | Replay events to any point |

### Key Concept

> **"The current state of an entity is the result of applying all events that occurred to it, in chronological order."**

---

## 2. Event Store Design

The Event Store is the heart of Event Sourcing. It's an append-only log that stores all domain events.

### 2.1 MongoDB Implementation

MongoDB is an excellent choice for Event Store due to its document model and flexible schema.

#### Collection: `events`

```javascript
// MongoDB Collection: events
// Each document represents a single domain event
```

#### Document Structure

```json
{
  "_id": "evt-550e8400-e29b-41d4-a716-446655440001",
  "aggregateType": "Employee",
  "aggregateId": "EMP-001",
  "version": 5,
  "eventType": "SalaryChanged",
  "occurredAt": "2024-03-24T10:00:00.000Z",
  "correlationId": "corr-550e8400-e29b-41d4-a716-446655440000",
  "causationId": "cmd-550e8400-e29b-41d4-a716-446655440002",
  "metadata": {
    "userId": "user-123",
    "source": "HRPortal",
    "ipAddress": "192.168.1.100"
  },
  "eventData": {
    "employeeId": "EMP-001",
    "oldSalary": {
      "amount": 75000,
      "currency": "USD"
    },
    "newSalary": {
      "amount": 80000,
      "currency": "USD"
    },
    "reason": "Annual performance review",
    "effectiveDate": "2024-04-01"
  }
}
```

#### Field Descriptions

| Field | Type | Description |
|-------|------|-------------|
| `_id` | String (UUID) | Unique event identifier |
| `aggregateType` | String | Type of aggregate (e.g., "Employee", "Order") |
| `aggregateId` | String | Unique identifier of the aggregate instance |
| `version` | Long | Version number for optimistic concurrency |
| `eventType` | String | Type of event (e.g., "SalaryChanged") |
| `occurredAt` | DateTime | When the event occurred |
| `correlationId` | String | Links related events across aggregates |
| `causationId` | String | What caused this event (command or event) |
| `metadata` | Object | Additional contextual information |
| `eventData` | Object | The actual event payload |

### 2.2 Indexing Strategy

Proper indexing is critical for Event Store performance.

#### Primary Index (Optimistic Concurrency)

```javascript
// Ensures unique version per aggregate
db.events.createIndex(
  { aggregateType: 1, aggregateId: 1, version: 1 },
  { 
    unique: true,
    name: "idx_aggregate_version"
  }
)
```

#### Query Indexes

```javascript
// For event type queries and time-based filtering
db.events.createIndex(
  { eventType: 1, occurredAt: -1 },
  { name: "idx_event_type_time" }
)

// For timeline queries by aggregate type
db.events.createIndex(
  { aggregateType: 1, occurredAt: -1 },
  { name: "idx_aggregate_type_time" }
)

// For correlation tracking (distributed tracing)
db.events.createIndex(
  { correlationId: 1 },
  { name: "idx_correlation" }
)

// For loading events by aggregate (most common query)
db.events.createIndex(
  { aggregateType: 1, aggregateId: 1, occurredAt: 1 },
  { name: "idx_aggregate_timeline" }
)
```

#### Index Usage Examples

```javascript
// Load all events for an aggregate (uses primary index)
db.events.find({ 
  aggregateType: "Employee", 
  aggregateId: "EMP-001" 
}).sort({ version: 1 })

// Load events after a specific version (incremental load)
db.events.find({ 
  aggregateType: "Employee", 
  aggregateId: "EMP-001",
  version: { $gt: 50 }
}).sort({ version: 1 })

// Load events by type in date range
db.events.find({ 
  eventType: "SalaryChanged",
  occurredAt: { 
    $gte: ISODate("2024-01-01"),
    $lt: ISODate("2024-04-01")
  }
}).sort({ occurredAt: -1 })
```

### 2.3 Code Example: MongoEventStore

```java
package com.example.eventsourcing.store;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.result.InsertManyResult;
import com.example.eventsourcing.event.DomainEvent;
import com.example.eventsourcing.exception.OptimisticConcurrencyException;
import com.example.eventsourcing.exception.EventStoreException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.bson.Document;
import org.bson.conversions.Bson;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * MongoDB-based Event Store implementation.
 * 
 * Provides append-only storage for domain events with support for:
 * - Optimistic concurrency control
 * - Event versioning
 * - Efficient event loading
 */
public class MongoEventStore implements EventStore {

    private static final Logger logger = LoggerFactory.getLogger(MongoEventStore.class);
    private static final String EVENTS_COLLECTION = "events";
    private static final String SNAPSHOTS_COLLECTION = "snapshots";

    private final MongoCollection<Document> eventsCollection;
    private final MongoCollection<Document> snapshotsCollection;
    private final ObjectMapper objectMapper;
    private final EventSerializer eventSerializer;

    public MongoEventStore(MongoClient mongoClient, String databaseName) {
        MongoDatabase database = mongoClient.getDatabase(databaseName);
        this.eventsCollection = database.getCollection(EVENTS_COLLECTION);
        this.snapshotsCollection = database.getCollection(SNAPSHOTS_COLLECTION);
        this.objectMapper = createObjectMapper();
        this.eventSerializer = new JsonEventSerializer(objectMapper);
        
        initializeIndexes();
    }

    private ObjectMapper createObjectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        return mapper;
    }

    private void initializeIndexes() {
        // Primary index for optimistic concurrency
        IndexOptions uniqueOptions = new IndexOptions().unique(true);
        eventsCollection.createIndex(
            Indexes.ascending("aggregateType", "aggregateId", "version"),
            uniqueOptions
        );

        // Query indexes
        eventsCollection.createIndex(
            Indexes.ascending("eventType", "occurredAt")
        );
        eventsCollection.createIndex(
            Indexes.ascending("aggregateType", "occurredAt")
        );
        eventsCollection.createIndex(
            Indexes.ascending("correlationId")
        );

        logger.info("Event Store indexes initialized");
    }

    /**
     * Saves events to the event store with optimistic concurrency check.
     * 
     * @param aggregateType The type of aggregate
     * @param aggregateId The aggregate identifier
     * @param events The events to save
     * @param expectedVersion The expected current version (for optimistic locking)
     * @throws OptimisticConcurrencyException if version mismatch
     */
    @Override
    public void saveEvents(
            String aggregateType,
            String aggregateId,
            List<DomainEvent> events,
            long expectedVersion) {
        
        if (events == null || events.isEmpty()) {
            logger.debug("No events to save for aggregate {}", aggregateId);
            return;
        }

        // Verify expected version (optimistic concurrency)
        long currentVersion = getCurrentVersion(aggregateType, aggregateId);
        if (currentVersion != expectedVersion) {
            logger.warn("Concurrency conflict for {}: expected {}, found {}", 
                aggregateId, expectedVersion, currentVersion);
            throw new OptimisticConcurrencyException(
                aggregateType, 
                aggregateId, 
                expectedVersion, 
                currentVersion
            );
        }

        // Convert events to documents
        List<Document> documents = new ArrayList<>();
        long nextVersion = expectedVersion + 1;

        for (DomainEvent event : events) {
            Document doc = new Document()
                .append("_id", event.eventId())
                .append("aggregateType", aggregateType)
                .append("aggregateId", aggregateId)
                .append("version", nextVersion)
                .append("eventType", event.eventType())
                .append("occurredAt", event.occurredAt().toString())
                .append("eventData", eventSerializer.serializeEventData(event));
            
            documents.add(doc);
            nextVersion++;
        }

        try {
            // Bulk insert all events
            InsertManyResult result = eventsCollection.insertMany(documents);
            logger.info("Saved {} events for aggregate {} (versions {}-{})", 
                events.size(), aggregateId, expectedVersion + 1, nextVersion - 1);
            
        } catch (Exception e) {
            if (e.getMessage() != null && e.getMessage().contains("duplicate key")) {
                throw new OptimisticConcurrencyException(
                    aggregateType, aggregateId, expectedVersion, -1
                );
            }
            throw new EventStoreException("Failed to save events", e);
        }
    }

    /**
     * Loads all events for an aggregate from the beginning.
     */
    @Override
    public List<DomainEvent> loadEvents(String aggregateType, String aggregateId) {
        return loadEvents(aggregateType, aggregateId, 0);
    }

    /**
     * Loads events for an aggregate starting from a specific version.
     * 
     * @param aggregateType The type of aggregate
     * @param aggregateId The aggregate identifier
     * @param fromVersion The version to start from (exclusive)
     * @return List of events ordered by version
     */
    @Override
    public List<DomainEvent> loadEvents(
            String aggregateType, 
            String aggregateId, 
            long fromVersion) {
        
        Bson filter = Filters.and(
            Filters.eq("aggregateType", aggregateType),
            Filters.eq("aggregateId", aggregateId),
            Filters.gt("version", fromVersion)
        );

        List<DomainEvent> events = new ArrayList<>();
        
        eventsCollection.find(filter)
            .sort(Indexes.ascending("version"))
            .forEach(doc -> {
                try {
                    DomainEvent event = eventSerializer.deserialize(doc);
                    events.add(event);
                } catch (Exception e) {
                    logger.error("Failed to deserialize event: {}", doc.get("_id"), e);
                    throw new EventStoreException("Event deserialization failed", e);
                }
            });

        logger.debug("Loaded {} events for aggregate {} (from version {})", 
            events.size(), aggregateId, fromVersion);
        
        return events;
    }

    /**
     * Gets the current version of an aggregate.
     * Returns 0 if the aggregate has no events.
     */
    @Override
    public long getCurrentVersion(String aggregateType, String aggregateId) {
        Bson filter = Filters.and(
            Filters.eq("aggregateType", aggregateType),
            Filters.eq("aggregateId", aggregateId)
        );

        Document lastEvent = eventsCollection.find(filter)
            .sort(Indexes.descending("version"))
            .first();

        return lastEvent != null ? lastEvent.getLong("version") : 0L;
    }

    /**
     * Loads events for an aggregate up to a specific timestamp.
     * Used for temporal queries.
     */
    public List<DomainEvent> loadEventsUntil(
            String aggregateType,
            String aggregateId,
            Instant until) {
        
        Bson filter = Filters.and(
            Filters.eq("aggregateType", aggregateType),
            Filters.eq("aggregateId", aggregateId),
            Filters.lte("occurredAt", until.toString())
        );

        List<DomainEvent> events = new ArrayList<>();
        
        eventsCollection.find(filter)
            .sort(Indexes.ascending("version"))
            .forEach(doc -> {
                DomainEvent event = eventSerializer.deserialize(doc);
                events.add(event);
            });

        return events;
    }

    /**
     * Loads all events of a specific type within a date range.
     * Useful for projections and event processing.
     */
    public List<DomainEvent> loadEventsByType(
            String eventType,
            Instant from,
            Instant to) {
        
        Bson filter = Filters.and(
            Filters.eq("eventType", eventType),
            Filters.gte("occurredAt", from.toString()),
            Filters.lt("occurredAt", to.toString())
        );

        List<DomainEvent> events = new ArrayList<>();
        
        eventsCollection.find(filter)
            .sort(Indexes.ascending("occurredAt"))
            .forEach(doc -> {
                DomainEvent event = eventSerializer.deserialize(doc);
                events.add(event);
            });

        logger.debug("Loaded {} events of type {} between {} and {}", 
            events.size(), eventType, from, to);
        
        return events;
    }

    /**
     * Checks if an aggregate exists.
     */
    public boolean exists(String aggregateType, String aggregateId) {
        Bson filter = Filters.and(
            Filters.eq("aggregateType", aggregateType),
            Filters.eq("aggregateId", aggregateId)
        );

        return eventsCollection.countDocuments(filter) > 0;
    }
}
```

---

## 3. Domain Events

Domain Events are the building blocks of Event Sourcing. They represent **facts that have occurred** in the domain.

### 3.1 Event Structure

#### Base Interface

```java
package com.example.eventsourcing.event;

import java.time.Instant;

/**
 * Base interface for all domain events.
 * Every domain event must implement this interface.
 */
public interface DomainEvent {

    /**
     * Unique identifier for this event instance.
     */
    String eventId();

    /**
     * The type of event (e.g., "EmployeeCreated", "SalaryChanged").
     * Used for event routing and deserialization.
     */
    String eventType();

    /**
     * When this event occurred in the domain.
     */
    Instant occurredAt();

    /**
     * The type of aggregate this event belongs to.
     */
    String aggregateType();

    /**
     * The unique identifier of the aggregate instance.
     */
    String aggregateId();

    /**
     * The version of the aggregate after this event is applied.
     */
    long version();
}
```

#### Abstract Base Event

```java
package com.example.eventsourcing.event;

import java.time.Instant;
import java.util.UUID;

/**
 * Abstract base class providing common event functionality.
 */
public abstract class AbstractDomainEvent implements DomainEvent {

    private final String eventId;
    private final Instant occurredAt;
    private final String aggregateType;
    private final String aggregateId;
    private final long version;

    protected AbstractDomainEvent(String aggregateType, String aggregateId, long version) {
        this.eventId = UUID.randomUUID().toString();
        this.occurredAt = Instant.now();
        this.aggregateType = aggregateType;
        this.aggregateId = aggregateId;
        this.version = version;
    }

    @Override
    public String eventId() {
        return eventId;
    }

    @Override
    public Instant occurredAt() {
        return occurredAt;
    }

    @Override
    public String aggregateType() {
        return aggregateType;
    }

    @Override
    public String aggregateId() {
        return aggregateId;
    }

    @Override
    public long version() {
        return version;
    }

    @Override
    public String toString() {
        return String.format("%s{eventId='%s', aggregateId='%s', version=%d, occurredAt=%s}",
            eventType(), eventId, aggregateId, version, occurredAt);
    }
}
```

### 3.2 Event Catalog

| Event | When Triggered | Key Data | Side Effects |
|-------|---------------|----------|--------------|
| `EmployeeCreated` | New employee joins | name, email, position, salary, departmentId | Initialize employee record |
| `SalaryChanged` | Salary modification | oldSalary, newSalary, reason, effectiveDate | Update payroll, notify finance |
| `EmployeePromoted` | Career advancement | oldLevel, newLevel, newTitle, salaryAdjustment | Update org chart, notify HR |
| `PositionChanged` | Role/department change | oldPosition, newPosition, oldDepartment, newDepartment | Update team assignments |
| `EmployeeTerminated` | Employee leaves | reason, terminationDate, finalPayPeriod | Archive records, revoke access |

#### Event Implementations

```java
package com.example.eventsourcing.event.employee;

import com.example.eventsourcing.event.AbstractDomainEvent;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Event: An employee was created in the system.
 */
public class EmployeeCreated extends AbstractDomainEvent {

    public static final String TYPE = "EmployeeCreated";

    private final String name;
    private final String email;
    private final String position;
    private final BigDecimal salary;
    private final String currency;
    private final String departmentId;

    public EmployeeCreated(
            String employeeId,
            long version,
            String name,
            String email,
            String position,
            BigDecimal salary,
            String currency,
            String departmentId) {
        super("Employee", employeeId, version);
        this.name = name;
        this.email = email;
        this.position = position;
        this.salary = salary;
        this.currency = currency;
        this.departmentId = departmentId;
    }

    @Override
    public String eventType() {
        return TYPE;
    }

    // Getters
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPosition() { return position; }
    public BigDecimal getSalary() { return salary; }
    public String getCurrency() { return currency; }
    public String getDepartmentId() { return departmentId; }
}

/**
 * Event: An employee's salary was changed.
 */
public class SalaryChanged extends AbstractDomainEvent {

    public static final String TYPE = "SalaryChanged";

    private final BigDecimal oldSalary;
    private final BigDecimal newSalary;
    private final String currency;
    private final String reason;
    private final LocalDate effectiveDate;
    private final String approvedBy;

    public SalaryChanged(
            String employeeId,
            long version,
            BigDecimal oldSalary,
            BigDecimal newSalary,
            String currency,
            String reason,
            LocalDate effectiveDate,
            String approvedBy) {
        super("Employee", employeeId, version);
        this.oldSalary = oldSalary;
        this.newSalary = newSalary;
        this.currency = currency;
        this.reason = reason;
        this.effectiveDate = effectiveDate;
        this.approvedBy = approvedBy;
    }

    @Override
    public String eventType() {
        return TYPE;
    }

    // Getters
    public BigDecimal getOldSalary() { return oldSalary; }
    public BigDecimal getNewSalary() { return newSalary; }
    public String getCurrency() { return currency; }
    public String getReason() { return reason; }
    public LocalDate getEffectiveDate() { return effectiveDate; }
    public String getApprovedBy() { return approvedBy; }
}

/**
 * Event: An employee was promoted.
 */
public class EmployeePromoted extends AbstractDomainEvent {

    public static final String TYPE = "EmployeePromoted";

    private final String oldLevel;
    private final String newLevel;
    private final String oldTitle;
    private final String newTitle;
    private final BigDecimal salaryAdjustment;

    public EmployeePromoted(
            String employeeId,
            long version,
            String oldLevel,
            String newLevel,
            String oldTitle,
            String newTitle,
            BigDecimal salaryAdjustment) {
        super("Employee", employeeId, version);
        this.oldLevel = oldLevel;
        this.newLevel = newLevel;
        this.oldTitle = oldTitle;
        this.newTitle = newTitle;
        this.salaryAdjustment = salaryAdjustment;
    }

    @Override
    public String eventType() {
        return TYPE;
    }

    // Getters
    public String getOldLevel() { return oldLevel; }
    public String getNewLevel() { return newLevel; }
    public String getOldTitle() { return oldTitle; }
    public String getNewTitle() { return newTitle; }
    public BigDecimal getSalaryAdjustment() { return salaryAdjustment; }
}

/**
 * Event: An employee's position was changed.
 */
public class PositionChanged extends AbstractDomainEvent {

    public static final String TYPE = "PositionChanged";

    private final String oldPosition;
    private final String newPosition;
    private final String oldDepartmentId;
    private final String newDepartmentId;
    private final String changeReason;

    public PositionChanged(
            String employeeId,
            long version,
            String oldPosition,
            String newPosition,
            String oldDepartmentId,
            String newDepartmentId,
            String changeReason) {
        super("Employee", employeeId, version);
        this.oldPosition = oldPosition;
        this.newPosition = newPosition;
        this.oldDepartmentId = oldDepartmentId;
        this.newDepartmentId = newDepartmentId;
        this.changeReason = changeReason;
    }

    @Override
    public String eventType() {
        return TYPE;
    }

    // Getters
    public String getOldPosition() { return oldPosition; }
    public String getNewPosition() { return newPosition; }
    public String getOldDepartmentId() { return oldDepartmentId; }
    public String getNewDepartmentId() { return newDepartmentId; }
    public String getChangeReason() { return changeReason; }
}

/**
 * Event: An employee was terminated.
 */
public class EmployeeTerminated extends AbstractDomainEvent {

    public static final String TYPE = "EmployeeTerminated";

    private final String reason;
    private final LocalDate terminationDate;
    private final LocalDate lastWorkingDay;
    private final boolean isVoluntary;

    public EmployeeTerminated(
            String employeeId,
            long version,
            String reason,
            LocalDate terminationDate,
            LocalDate lastWorkingDay,
            boolean isVoluntary) {
        super("Employee", employeeId, version);
        this.reason = reason;
        this.terminationDate = terminationDate;
        this.lastWorkingDay = lastWorkingDay;
        this.isVoluntary = isVoluntary;
    }

    @Override
    public String eventType() {
        return TYPE;
    }

    // Getters
    public String getReason() { return reason; }
    public LocalDate getTerminationDate() { return terminationDate; }
    public LocalDate getLastWorkingDay() { return lastWorkingDay; }
    public boolean isVoluntary() { return isVoluntary; }
}
```

### 3.3 Event Naming Convention

#### Rules

| Rule | Example | Reason |
|------|---------|--------|
| **Use Past Tense** | `EmployeeCreated` ✅ | Events are facts that have happened |
| **Be Specific** | `SalaryIncreased` ✅ vs `SalaryChanged` ⚠️ | More semantic meaning |
| **Include Aggregate Name** | `OrderSubmitted` ✅ | Clear ownership |
| **Avoid Generic Names** | `Created` ❌ | Ambiguous without context |

#### Naming Patterns

```
┌────────────────────────────────────────────────────────────────┐
│                    EVENT NAMING PATTERNS                        │
├────────────────────────────────────────────────────────────────┤
│                                                                 │
│  Pattern: [Aggregate][Action]PastTense                          │
│                                                                 │
│  ✅ Correct:                                                    │
│     • EmployeeCreated                                           │
│     • SalaryChanged                                             │
│     • OrderSubmitted                                            │
│     • PaymentProcessed                                          │
│     • EmailSent                                                 │
│                                                                 │
│  ❌ Incorrect (Commands, not Events):                           │
│     • CreateEmployee                                            │
│     • ChangeSalary                                              │
│     • SubmitOrder                                               │
│     • ProcessPayment                                            │
│     • SendEmail                                                 │
│                                                                 │
│  ❓ Be Careful:                                                  │
│     • EmployeeAdded → Could be "Created" or "AssignedToTeam"    │
│     • OrderUpdated → Too vague, use specific like               │
│                      "OrderAddressChanged" or "OrderItemsAdded" │
│                                                                 │
└────────────────────────────────────────────────────────────────┘
```

#### Command vs Event Distinction

```java
// COMMAND (Imperative) - Intent to do something
public class ChangeSalaryCommand {
    private final String employeeId;
    private final BigDecimal newSalary;
    private final String reason;
    // This is a request, may be rejected
}

// EVENT (Past Tense) - Something that happened
public class SalaryChanged {
    private final String employeeId;
    private final BigDecimal oldSalary;
    private final BigDecimal newSalary;
    private final String reason;
    // This is a fact, cannot be rejected
}
```

---

## 4. Versioning Events

Event schemas will evolve over time. Event Sourcing requires a robust versioning strategy since events are **immutable** and stored forever.

### 4.1 Schema Evolution

#### Scenario: Adding `departmentId` to `SalaryChanged`

```
┌─────────────────────────────────────────────────────────────────┐
│                    SCHEMA EVOLUTION                              │
├─────────────────────────────────────────────────────────────────┤
│                                                                  │
│  Version 1 (2024-01)          Version 2 (2024-06)               │
│  ┌─────────────────┐          ┌─────────────────┐               │
│  │ SalaryChanged   │    →     │ SalaryChanged   │               │
│  │ ─────────────── │          │ ─────────────── │               │
│  │ employeeId      │          │ employeeId      │               │
│  │ oldSalary       │          │ oldSalary       │               │
│  │ newSalary       │          │ newSalary       │               │
│  │ reason          │          │ reason          │               │
│  │                 │          │ departmentId ⬅️ │  NEW!         │
│  └─────────────────┘          └─────────────────┘               │
│                                                                  │
│  Events stored with V1 schema must still be readable!           │
│                                                                  │
└─────────────────────────────────────────────────────────────────┘
```

#### Version 1 Event (Legacy)

```json
{
  "_id": "evt-001",
  "aggregateType": "Employee",
  "aggregateId": "EMP-001",
  "version": 5,
  "eventType": "SalaryChanged",
  "eventSchemaVersion": 1,
  "occurredAt": "2024-01-15T10:00:00Z",
  "eventData": {
    "employeeId": "EMP-001",
    "oldSalary": 75000,
    "newSalary": 80000,
    "reason": "Annual review"
  }
}
```

#### Version 2 Event (Current)

```json
{
  "_id": "evt-002",
  "aggregateType": "Employee",
  "aggregateId": "EMP-001",
  "version": 8,
  "eventType": "SalaryChanged",
  "eventSchemaVersion": 2,
  "occurredAt": "2024-06-15T10:00:00Z",
  "eventData": {
    "employeeId": "EMP-001",
    "oldSalary": 80000,
    "newSalary": 85000,
    "reason": "Promotion",
    "departmentId": "DEPT-ENG-001",
    "approvedBy": "user-mgr-123"
  }
}
```

### 4.2 Upcaster Pattern

Upcasters transform old event versions to new versions at read time. This keeps the original event data unchanged while allowing the application to work with the latest schema.

```
┌─────────────────────────────────────────────────────────────────┐
│                    UPCASTER FLOW                                 │
├─────────────────────────────────────────────────────────────────┤
│                                                                  │
│   Event Store           Upcaster Chain           Application     │
│   ┌─────────┐          ┌─────────────┐          ┌─────────┐     │
│   │ V1 Event│  ─────>  │ Upcaster V2 │  ─────>  │ V2 Event│     │
│   │ (raw)   │          │ (transforms)│          │ (code)  │     │
│   └─────────┘          └─────────────┘          └─────────┘     │
│        │                     │                                    │
│        │               ┌─────┴─────┐                              │
│        │               │           │                              │
│        ▼               ▼           ▼                              │
│   ┌─────────────────────────────────────────────┐                │
│   │ Original event unchanged in database        │                │
│   │ Application always sees latest schema       │                │
│   └─────────────────────────────────────────────┘                │
│                                                                  │
└─────────────────────────────────────────────────────────────────┘
```

#### Upcaster Interface

```java
package com.example.eventsourcing.versioning;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * Transforms an event from one schema version to the next.
 */
public interface EventUpcaster {

    /**
     * The event type this upcaster handles.
     */
    String eventType();

    /**
     * Source version this upcaster transforms from.
     */
    int fromVersion();

    /**
     * Target version this upcaster transforms to.
     */
    int toVersion();

    /**
     * Transform the event data.
     * 
     * @param eventData The event data in source version format
     * @return The event data in target version format
     */
    JsonNode upcast(JsonNode eventData);
}
```

#### SalaryChanged Upcaster Implementation

```java
package com.example.eventsourcing.versioning.upcasters;

import com.example.eventsourcing.versioning.EventUpcaster;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

/**
 * Upcasts SalaryChanged from V1 to V2.
 * 
 * V1 → V2 Changes:
 * - Added departmentId field
 * - Added approvedBy field
 */
public class SalaryChangedV1ToV2Upcaster implements EventUpcaster {

    private final DepartmentLookupService departmentLookup;

    public SalaryChangedV1ToV2Upcaster(DepartmentLookupService departmentLookup) {
        this.departmentLookup = departmentLookup;
    }

    @Override
    public String eventType() {
        return "SalaryChanged";
    }

    @Override
    public int fromVersion() {
        return 1;
    }

    @Override
    public int toVersion() {
        return 2;
    }

    @Override
    public JsonNode upcast(JsonNode eventData) {
        ObjectNode v2Event = eventData.deepCopy();

        // Set new schema version
        v2Event.put("eventSchemaVersion", 2);

        // Add departmentId by looking it up from employee's current department
        String employeeId = eventData.get("employeeId").asText();
        String departmentId = departmentLookup.getDepartmentAtTime(
            employeeId, 
            eventData.get("occurredAt").asText()
        );
        v2Event.put("departmentId", departmentId);

        // Add approvedBy - for V1 events, we don't have this info
        // Use a default value indicating it was from legacy system
        v2Event.put("approvedBy", "SYSTEM_MIGRATION");

        return v2Event;
    }
}
```

#### Upcaster Chain

```java
package com.example.eventsourcing.versioning;

import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages a chain of upcasters for transforming events through multiple versions.
 */
@Component
public class UpcasterChain {

    private static final Logger logger = LoggerFactory.getLogger(UpcasterChain.class);

    // Map: eventType -> (fromVersion -> upcaster)
    private final Map<String, Map<Integer, EventUpcaster>> upcasters = new ConcurrentHashMap<>();

    /**
     * Register an upcaster.
     */
    public void register(EventUpcaster upcaster) {
        upcasters
            .computeIfAbsent(upcaster.eventType(), k -> new ConcurrentHashMap<>())
            .put(upcaster.fromVersion(), upcaster);
        
        logger.info("Registered upcaster: {} V{} -> V{}", 
            upcaster.eventType(), upcaster.fromVersion(), upcaster.toVersion());
    }

    /**
     * Upcast an event to the latest version.
     * 
     * @param eventType The type of event
     * @param eventData The event data
     * @param currentVersion The current schema version of the event
     * @param targetVersion The target schema version (usually latest)
     * @return The upcasted event data
     */
    public JsonNode upcast(
            String eventType, 
            JsonNode eventData, 
            int currentVersion, 
            int targetVersion) {
        
        if (currentVersion >= targetVersion) {
            return eventData; // No upcasting needed
        }

        JsonNode currentData = eventData;
        int version = currentVersion;

        // Chain upcasters: V1 -> V2 -> V3 -> ... -> Vn
        while (version < targetVersion) {
            EventUpcaster upcaster = getUpcaster(eventType, version);
            if (upcaster == null) {
                logger.warn("No upcaster found for {} V{}", eventType, version);
                break;
            }

            currentData = upcaster.upcast(currentData);
            version = upcaster.toVersion();
            
            logger.debug("Upcasted {} from V{} to V{}", eventType, 
                upcaster.fromVersion(), upcaster.toVersion());
        }

        return currentData;
    }

    private EventUpcaster getUpcaster(String eventType, int fromVersion) {
        Map<Integer, EventUpcaster> typeUpcasters = upcasters.get(eventType);
        return typeUpcasters != null ? typeUpcasters.get(fromVersion) : null;
    }

    /**
     * Get the latest schema version for an event type.
     */
    public int getLatestVersion(String eventType) {
        Map<Integer, EventUpcaster> typeUpcasters = upcasters.get(eventType);
        if (typeUpcasters == null || typeUpcasters.isEmpty()) {
            return 1; // Default version
        }
        
        return typeUpcasters.values().stream()
            .mapToInt(EventUpcaster::toVersion)
            .max()
            .orElse(1);
    }
}
```

### 4.3 Versioning Best Practices

| Practice | Description | Example |
|----------|-------------|---------|
| **Always include version** | Add `eventSchemaVersion` field | `"eventSchemaVersion": 2` |
| **Make additions optional** | New fields should have defaults | `"departmentId": null` allowed |
| **Never remove fields** | Mark as deprecated, don't delete | Keep `legacyField` for old events |
| **Never change types** | Don't change `int` to `String` | Create new field instead |
| **Document changes** | Maintain changelog per event type | `CHANGELOG.md` per event |

---

## 5. Snapshots

Snapshots are **point-in-time captures** of aggregate state, used to optimize replay performance.

### 5.1 Why Snapshots?

```
┌─────────────────────────────────────────────────────────────────┐
│                    THE SNAPSHOT PROBLEM                          │
├─────────────────────────────────────────────────────────────────┤
│                                                                  │
│  Without Snapshots:                                              │
│  ┌───────────────────────────────────────────────────────┐      │
│  │ Replay 1000 events to get current state               │      │
│  │                                                        │      │
│  │ [E1][E2][E3]...[E998][E999][E1000] ──> Current State  │      │
│  │                                                      │      │
│  │ Time: ~500ms (depends on event complexity)           │      │
│  └───────────────────────────────────────────────────────┘      │
│                                                                  │
│  With Snapshots:                                                 │
│  ┌───────────────────────────────────────────────────────┐      │
│  │ Load snapshot at event 950, replay only 50 events     │      │
│  │                                                        │      │
│  │ [Snapshot@950] + [E951]...[E1000] ──> Current State   │      │
│  │                                                        │      │
│  │ Time: ~25ms (10x faster!)                             │      │
│  └───────────────────────────────────────────────────────┘      │
│                                                                  │
└─────────────────────────────────────────────────────────────────┘
```

### 5.2 Snapshot Strategy

#### Triggering Criteria

| Criterion | Recommended Value | Rationale |
|-----------|------------------|-----------|
| **Event Count** | Every 50-100 events | Balance storage vs. performance |
| **Aggregate Type** | Long-lived aggregates | Employees, Accounts |
| **Replay Cost** | Complex event handlers | Heavy calculations |
| **Access Frequency** | Frequently accessed | Hot data optimization |

#### Snapshot Configuration

```java
package com.example.eventsourcing.snapshot;

/**
 * Configuration for snapshot behavior.
 */
public class SnapshotConfiguration {
    
    // Number of events between snapshots
    private int snapshotThreshold = 50;
    
    // Maximum number of snapshots to keep per aggregate
    private int maxSnapshotsPerAggregate = 3;
    
    // Whether to create snapshots asynchronously
    private boolean asyncSnapshotCreation = true;
    
    // Snapshot compression enabled
    private boolean compressionEnabled = true;
    
    // Getters and setters...
}
```

### 5.3 Snapshot Storage

#### PostgreSQL Schema (Recommended for Performance)

```sql
-- Snapshots table for fast point-in-time state retrieval
CREATE TABLE snapshots (
    aggregate_type VARCHAR(100) NOT NULL,
    aggregate_id VARCHAR(100) NOT NULL,
    version BIGINT NOT NULL,
    snapshot_data JSONB NOT NULL,
    captured_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    checksum VARCHAR(64),  -- For integrity verification
    PRIMARY KEY (aggregate_type, aggregate_id, version)
);

-- Index for finding latest snapshot
CREATE INDEX idx_snapshots_latest ON snapshots (aggregate_type, aggregate_id, version DESC);

-- Index for cleanup queries
CREATE INDEX idx_snapshots_captured ON snapshots (captured_at);
```

#### Snapshot Document Structure

```json
{
  "aggregateType": "Employee",
  "aggregateId": "EMP-001",
  "version": 950,
  "capturedAt": "2024-03-24T10:00:00Z",
  "checksum": "a1b2c3d4e5f6...",
  "snapshotData": {
    "employeeId": "EMP-001",
    "name": "John Doe",
    "email": "john.doe@company.com",
    "position": "Senior Engineer",
    "level": "L5",
    "departmentId": "DEPT-ENG-001",
    "salary": {
      "amount": 95000,
      "currency": "USD"
    },
    "status": "ACTIVE",
    "hireDate": "2020-01-15",
    "version": 950,
    "lastModified": "2024-03-24T10:00:00Z"
  }
}
```

### 5.4 Snapshot Implementation

```java
package com.example.eventsourcing.snapshot;

import com.example.eventsourcing.event.DomainEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * PostgreSQL-based snapshot repository.
 */
@Repository
public class PostgresSnapshotRepository implements SnapshotRepository {

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;
    private final SnapshotConfiguration config;

    private static final String INSERT_SNAPSHOT = """
        INSERT INTO snapshots (aggregate_type, aggregate_id, version, snapshot_data, captured_at, checksum)
        VALUES (?, ?, ?, ?::jsonb, ?, ?)
        ON CONFLICT (aggregate_type, aggregate_id, version) 
        DO UPDATE SET snapshot_data = EXCLUDED.snapshot_data, captured_at = EXCLUDED.captured_at
        """;

    private static final String FIND_LATEST = """
        SELECT aggregate_type, aggregate_id, version, snapshot_data, captured_at
        FROM snapshots
        WHERE aggregate_type = ? AND aggregate_id = ?
        ORDER BY version DESC
        LIMIT 1
        """;

    private static final String DELETE_OLD_SNAPSHOTS = """
        DELETE FROM snapshots
        WHERE aggregate_type = ? AND aggregate_id = ?
        AND version NOT IN (
            SELECT version FROM snapshots
            WHERE aggregate_type = ? AND aggregate_id = ?
            ORDER BY version DESC
            LIMIT ?
        )
        """;

    public PostgresSnapshotRepository(
            JdbcTemplate jdbcTemplate, 
            ObjectMapper objectMapper,
            SnapshotConfiguration config) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
        this.config = config;
    }

    @Override
    public void saveSnapshot(Snapshot snapshot) {
        try {
            String jsonData = objectMapper.writeValueAsString(snapshot.getSnapshotData());
            String checksum = calculateChecksum(jsonData);

            jdbcTemplate.update(
                INSERT_SNAPSHOT,
                snapshot.getAggregateType(),
                snapshot.getAggregateId(),
                snapshot.getVersion(),
                jsonData,
                snapshot.getCapturedAt(),
                checksum
            );

            // Cleanup old snapshots
            cleanupOldSnapshots(snapshot.getAggregateType(), snapshot.getAggregateId());

        } catch (Exception e) {
            throw new SnapshotException("Failed to save snapshot", e);
        }
    }

    @Override
    public Optional<Snapshot> findLatest(String aggregateType, String aggregateId) {
        List<Snapshot> snapshots = jdbcTemplate.query(
            FIND_LATEST,
            (rs, rowNum) -> Snapshot.builder()
                .aggregateType(rs.getString("aggregate_type"))
                .aggregateId(rs.getString("aggregate_id"))
                .version(rs.getLong("version"))
                .snapshotData(objectMapper.readTree(rs.getString("snapshot_data")))
                .capturedAt(rs.getTimestamp("captured_at").toInstant())
                .build(),
            aggregateType,
            aggregateId
        );

        return snapshots.isEmpty() ? Optional.empty() : Optional.of(snapshots.get(0));
    }

    private void cleanupOldSnapshots(String aggregateType, String aggregateId) {
        jdbcTemplate.update(
            DELETE_OLD_SNAPSHOTS,
            aggregateType,
            aggregateId,
            aggregateType,
            aggregateId,
            config.getMaxSnapshotsPerAggregate()
        );
    }

    private String calculateChecksum(String data) {
        // Simple checksum for integrity verification
        return Integer.toHexString(data.hashCode());
    }
}
```

### 5.5 Replay with Snapshot

```java
package com.example.eventsourcing.replay;

import com.example.eventsourcing.event.DomainEvent;
import com.example.eventsourcing.snapshot.Snapshot;
import com.example.eventsourcing.snapshot.SnapshotRepository;
import com.example.eventsourcing.store.EventStore;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Service for rebuilding aggregate state using snapshots and event replay.
 */
@Service
public class AggregateReplayService {

    private final EventStore eventStore;
    private final SnapshotRepository snapshotRepository;
    private final SnapshotConfiguration config;

    public AggregateReplayService(
            EventStore eventStore,
            SnapshotRepository snapshotRepository,
            SnapshotConfiguration config) {
        this.eventStore = eventStore;
        this.snapshotRepository = snapshotRepository;
        this.config = config;
    }

    /**
     * Rebuilds aggregate state by combining snapshot + event replay.
     * 
     * Flow:
     * 1. Load latest snapshot (if exists)
     * 2. Load events after snapshot version
     * 3. Apply events to snapshot state
     * 4. Return final state
     */
    public <T> T rebuildState(
            String aggregateType,
            String aggregateId,
            Class<T> stateType,
            StateApplier<T> applier) {

        // Step 1: Try to load latest snapshot
        Snapshot snapshot = snapshotRepository
            .findLatest(aggregateType, aggregateId)
            .orElse(null);

        T state;
        long fromVersion;

        if (snapshot != null) {
            // Start from snapshot
            state = applier.initializeFromSnapshot(snapshot.getSnapshotData());
            fromVersion = snapshot.getVersion();
            logger.debug("Loaded snapshot at version {} for {}", fromVersion, aggregateId);
        } else {
            // No snapshot, start from beginning
            state = applier.initialState();
            fromVersion = 0;
            logger.debug("No snapshot found for {}, starting from beginning", aggregateId);
        }

        // Step 2: Load events after snapshot
        List<DomainEvent> events = eventStore.loadEvents(
            aggregateType, 
            aggregateId, 
            fromVersion
        );

        if (events.isEmpty()) {
            return state;
        }

        // Step 3: Apply events to state
        for (DomainEvent event : events) {
            state = applier.apply(state, event);
        }

        // Step 4: Consider creating a new snapshot
        considerSnapshot(aggregateType, aggregateId, state, events.size(), fromVersion);

        return state;
    }

    private <T> void considerSnapshot(
            String aggregateType,
            String aggregateId,
            T state,
            int eventsReplayed,
            long snapshotVersion) {
        
        // Create snapshot if we've replayed enough events
        if (eventsReplayed >= config.getSnapshotThreshold()) {
            long newVersion = snapshotVersion + eventsReplayed;
            
            Snapshot newSnapshot = Snapshot.builder()
                .aggregateType(aggregateType)
                .aggregateId(aggregateId)
                .version(newVersion)
                .snapshotData(serializeState(state))
                .capturedAt(Instant.now())
                .build();

            if (config.isAsyncSnapshotCreation()) {
                // Create snapshot asynchronously
                CompletableFuture.runAsync(() -> {
                    snapshotRepository.saveSnapshot(newSnapshot);
                    logger.info("Created async snapshot at version {} for {}", 
                        newVersion, aggregateId);
                });
            } else {
                snapshotRepository.saveSnapshot(newSnapshot);
                logger.info("Created snapshot at version {} for {}", newVersion, aggregateId);
            }
        }
    }
}

/**
 * Interface for applying events to state.
 */
public interface StateApplier<T> {
    
    T initialState();
    
    T initializeFromSnapshot(JsonNode snapshotData);
    
    T apply(T state, DomainEvent event);
}
```

---

## 6. Event Replay

Event replay is the process of **reconstructing state** by re-applying historical events.

### 6.1 Rebuilding State

#### Use Cases

| Use Case | Description | Example |
|----------|-------------|---------|
| **Debugging** | Understand what happened to an entity | "Why is salary $85K?" |
| **Temporal Queries** | Get state at a specific point in time | "What was the org structure on Jan 1?" |
| **Bug Fixes** | Fix logic errors and recalculate | "Fix bonus calculation, replay all" |
| **New Projections** | Build new read models from history | "Add new analytics dashboard" |
| **Data Migration** | Transform events to new schema | "Migrate to new event format" |

#### Timeline Replay Service

```java
package com.example.eventsourcing.replay;

import com.example.eventsourcing.event.DomainEvent;
import com.example.eventsourcing.event.employee.*;
import com.example.eventsourcing.store.EventStore;
import com.example.eventsourcing.versioning.UpcasterChain;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

/**
 * Service for replaying events to build temporal state.
 */
@Service
public class TimelineReplayService {

    private final EventStore eventStore;
    private final UpcasterChain upcasterChain;

    public TimelineReplayService(EventStore eventStore, UpcasterChain upcasterChain) {
        this.eventStore = eventStore;
        this.upcasterChain = upcasterChain;
    }

    /**
     * Get employee state at a specific point in time.
     */
    public EmployeeState getStateAt(String employeeId, LocalDate date) {
        Instant until = date.atStartOfDay(ZoneId.systemDefault()).toInstant();
        
        List<DomainEvent> events = eventStore.loadEventsUntil(
            "Employee", 
            employeeId, 
            until
        );

        if (events.isEmpty()) {
            return null; // Employee didn't exist at that time
        }

        return replayEvents(events);
    }

    /**
     * Get full timeline of employee state changes.
     */
    public EmployeeTimeline getTimeline(String employeeId) {
        List<DomainEvent> events = eventStore.loadEvents("Employee", employeeId);
        
        EmployeeTimeline timeline = new EmployeeTimeline(employeeId);
        EmployeeState currentState = EmployeeState.empty(employeeId);

        for (DomainEvent event : events) {
            currentState = applyEvent(currentState, event);
            timeline.addSnapshot(event.occurredAt(), event.eventType(), currentState);
        }

        return timeline;
    }

    /**
     * Replay events to build current state.
     */
    public EmployeeState replayEvents(List<DomainEvent> events) {
        if (events.isEmpty()) {
            throw new IllegalArgumentException("No events to replay");
        }

        EmployeeState state = EmployeeState.empty(events.get(0).aggregateId());

        for (DomainEvent event : events) {
            state = applyEvent(state, event);
        }

        return state;
    }

    private EmployeeState applyEvent(EmployeeState state, DomainEvent event) {
        if (event instanceof EmployeeCreated e) {
            return EmployeeState.builder()
                .employeeId(e.aggregateId())
                .name(e.getName())
                .email(e.getEmail())
                .position(e.getPosition())
                .salary(e.getSalary())
                .currency(e.getCurrency())
                .departmentId(e.getDepartmentId())
                .status(EmployeeStatus.ACTIVE)
                .version(e.version())
                .build();

        } else if (event instanceof SalaryChanged e) {
            return state.toBuilder()
                .salary(e.getNewSalary())
                .version(e.version())
                .lastModified(e.occurredAt())
                .build();

        } else if (event instanceof EmployeePromoted e) {
            return state.toBuilder()
                .level(e.getNewLevel())
                .position(e.getNewTitle())
                .salary(state.getSalary().add(e.getSalaryAdjustment()))
                .version(e.version())
                .lastModified(e.occurredAt())
                .build();

        } else if (event instanceof PositionChanged e) {
            return state.toBuilder()
                .position(e.getNewPosition())
                .departmentId(e.getNewDepartmentId())
                .version(e.version())
                .lastModified(e.occurredAt())
                .build();

        } else if (event instanceof EmployeeTerminated e) {
            return state.toBuilder()
                .status(EmployeeStatus.TERMINATED)
                .terminationDate(e.getTerminationDate())
                .version(e.version())
                .lastModified(e.occurredAt())
                .build();
        }

        return state;
    }
}

/**
 * Employee state representation.
 */
@Builder(toBuilder = true)
@Data
public class EmployeeState {
    private String employeeId;
    private String name;
    private String email;
    private String position;
    private String level;
    private BigDecimal salary;
    private String currency;
    private String departmentId;
    private EmployeeStatus status;
    private LocalDate hireDate;
    private LocalDate terminationDate;
    private long version;
    private Instant lastModified;

    public static EmployeeState empty(String employeeId) {
        return EmployeeState.builder()
            .employeeId(employeeId)
            .status(EmployeeStatus.UNKNOWN)
            .version(0)
            .build();
    }
}

/**
 * Timeline of state changes.
 */
public class EmployeeTimeline {
    private final String employeeId;
    private final List<TimelineEntry> entries = new ArrayList<>();

    public EmployeeTimeline(String employeeId) {
        this.employeeId = employeeId;
    }

    public void addSnapshot(Instant timestamp, String eventType, EmployeeState state) {
        entries.add(new TimelineEntry(timestamp, eventType, state));
    }

    public List<TimelineEntry> getEntries() {
        return Collections.unmodifiableList(entries);
    }

    public EmployeeState getStateAt(Instant timestamp) {
        return entries.stream()
            .filter(e -> !e.timestamp().isAfter(timestamp))
            .reduce((first, second) -> second)  // Get last entry before timestamp
            .map(TimelineEntry::state)
            .orElse(null);
    }

    public record TimelineEntry(Instant timestamp, String eventType, EmployeeState state) {}
}
```

### 6.2 Temporal Queries

```java
package com.example.eventsourcing.query;

import com.example.eventsourcing.replay.TimelineReplayService;
import com.example.eventsourcing.replay.EmployeeState;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * REST API for temporal queries.
 */
@RestController
@RequestMapping("/api/employees/{employeeId}/history")
public class TemporalQueryController {

    private final TimelineReplayService replayService;

    @GetMapping("/state-at/{date}")
    public EmployeeState getStateAtDate(
            @PathVariable String employeeId,
            @PathVariable String date) {
        
        LocalDate queryDate = LocalDate.parse(date, DateTimeFormatter.ISO_LOCAL_DATE);
        
        return replayService.getStateAt(employeeId, queryDate);
    }

    @GetMapping("/timeline")
    public EmployeeTimeline getTimeline(@PathVariable String employeeId) {
        return replayService.getTimeline(employeeId);
    }

    @GetMapping("/changes")
    public List<SalaryChangeRecord> getSalaryHistory(@PathVariable String employeeId) {
        EmployeeTimeline timeline = replayService.getTimeline(employeeId);
        
        return timeline.getEntries().stream()
            .filter(e -> e.eventType().equals("SalaryChanged"))
            .map(e -> new SalaryChangeRecord(
                e.timestamp(),
                e.state().getSalary(),
                e.state().getCurrency()
            ))
            .collect(Collectors.toList());
    }
}

record SalaryChangeRecord(Instant changedAt, BigDecimal salary, String currency) {}
```

---

## 7. Optimistic Concurrency

Optimistic concurrency control prevents lost updates when multiple threads modify the same aggregate.

### 7.1 Version-Based Locking

```
┌─────────────────────────────────────────────────────────────────┐
│              OPTIMISTIC CONCURRENCY CONTROL                      │
├─────────────────────────────────────────────────────────────────┤
│                                                                  │
│  Thread A                          Thread B                      │
│     │                                 │                          │
│     │ Load (v=5)                      │                          │
│     │───────┐                         │                          │
│     │       │                         │ Load (v=5)               │
│     │       │                         │───────┐                  │
│     │       │                         │       │                  │
│     │ Modify                           │       │                  │
│     │       │                         │ Modify │                  │
│     │       │                         │       │                  │
│     │ Save(v=5) ✅                    │       │                  │
│     │───────│─────────────────────────│───────│                  │
│     │       │                         │       │                  │
│     │       │ Saved as v=6            │       │                  │
│     │       │                         │ Save(v=5) ❌             │
│     │       │                         │───────│                  │
│     │       │                         │       │                  │
│     │       │                         │ CONFLICT!               │
│     │       │                         │ Expected v=5,           │
│     │       │                         │ Current is v=6          │
│     │       │                         │       │                  │
│     │       │                         │ Retry with v=6          │
│     │       │                         │───────│                  │
│     │       │                         │ Save(v=6) ✅            │
│     │       │                         │───────│                  │
│                                                                  │
└─────────────────────────────────────────────────────────────────┘
```

### 7.2 Implementation

#### Optimistic Concurrency Exception

```java
package com.example.eventsourcing.exception;

/**
 * Thrown when optimistic concurrency check fails.
 */
public class OptimisticConcurrencyException extends RuntimeException {

    private final String aggregateType;
    private final String aggregateId;
    private final long expectedVersion;
    private final long actualVersion;

    public OptimisticConcurrencyException(
            String aggregateType,
            String aggregateId,
            long expectedVersion,
            long actualVersion) {
        super(String.format(
            "Concurrency conflict for %s '%s': expected version %d but found %d",
            aggregateType, aggregateId, expectedVersion, actualVersion
        ));
        this.aggregateType = aggregateType;
        this.aggregateId = aggregateId;
        this.expectedVersion = expectedVersion;
        this.actualVersion = actualVersion;
    }

    // Getters...
}
```

#### Save with Version Check

```java
package com.example.eventsourcing.aggregate;

import com.example.eventsourcing.event.DomainEvent;
import com.example.eventsourcing.exception.OptimisticConcurrencyException;
import com.example.eventsourcing.store.EventStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

/**
 * Base class for event-sourced aggregates.
 */
public abstract class EventSourcedAggregate {

    private static final Logger logger = LoggerFactory.getLogger(EventSourcedAggregate.class);

    protected final String aggregateId;
    protected long version = 0;
    protected final List<DomainEvent> pendingEvents = new ArrayList<>();

    protected EventSourcedAggregate(String aggregateId) {
        this.aggregateId = aggregateId;
    }

    /**
     * Apply an event and add it to pending events list.
     */
    protected void applyChange(DomainEvent event) {
        apply(event);
        pendingEvents.add(event);
        version = event.version();
    }

    /**
     * Apply event without adding to pending (used during replay).
     */
    protected void applyChange(DomainEvent event, boolean isNew) {
        if (isNew) {
            applyChange(event);
        } else {
            apply(event);
            version = event.version();
        }
    }

    /**
     * Subclasses implement this to handle events.
     */
    protected abstract void apply(DomainEvent event);

    /**
     * Save pending events to event store.
     */
    public void save(EventStore eventStore, long expectedVersion) {
        if (pendingEvents.isEmpty()) {
            logger.debug("No pending events to save for {}", aggregateId);
            return;
        }

        eventStore.saveEvents(
            getAggregateType(),
            aggregateId,
            new ArrayList<>(pendingEvents),
            expectedVersion
        );

        pendingEvents.clear();
        logger.info("Saved events for {} version {}", aggregateId, version);
    }

    /**
     * Get pending events (for testing/inspection).
     */
    public List<DomainEvent> getPendingEvents() {
        return Collections.unmodifiableList(pendingEvents);
    }

    /**
     * Clear pending events without saving.
     */
    public void clearPendingEvents() {
        pendingEvents.clear();
    }

    public abstract String getAggregateType();

    public String getAggregateId() {
        return aggregateId;
    }

    public long getVersion() {
        return version;
    }
}
```

#### Retry Handler

```java
package com.example.eventsourcing.concurrency;

import com.example.eventsourcing.exception.OptimisticConcurrencyException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.Supplier;

/**
 * Handles retry logic for optimistic concurrency conflicts.
 */
public class ConcurrencyRetryHandler {

    private static final Logger logger = LoggerFactory.getLogger(ConcurrencyRetryHandler.class);

    private final int maxRetries;
    private final long retryDelayMs;

    public ConcurrencyRetryHandler(int maxRetries, long retryDelayMs) {
        this.maxRetries = maxRetries;
        this.retryDelayMs = retryDelayMs;
    }

    /**
     * Execute operation with automatic retry on concurrency conflicts.
     */
    public <T> T executeWithRetry(Supplier<T> operation) {
        int attempts = 0;
        
        while (true) {
            try {
                return operation.get();
                
            } catch (OptimisticConcurrencyException e) {
                attempts++;
                
                if (attempts > maxRetries) {
                    logger.error("Max retries ({}) exceeded for aggregate {}", 
                        maxRetries, e.getAggregateId());
                    throw e;
                }

                logger.warn("Concurrency conflict on attempt {}/{} for {}, retrying...",
                    attempts, maxRetries, e.getAggregateId());

                try {
                    Thread.sleep(retryDelayMs * attempts); // Exponential backoff
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException("Interrupted during retry", ie);
                }
            }
        }
    }

    /**
     * Execute operation that doesn't return a value.
     */
    public void executeWithRetry(Runnable operation) {
        executeWithRetry(() -> {
            operation.run();
            return null;
        });
    }
}
```

### 7.3 Handling Conflicts

#### Conflict Resolution Strategies

| Strategy | When to Use | Implementation |
|----------|-------------|----------------|
| **Retry** | Most cases | Reload, reapply changes, save again |
| **Merge** | Non-conflicting fields | Combine changes from both versions |
| **Fail Fast** | User-initiated actions | Return error, let user decide |
| **Last Write Wins** | Low-value data | Accept later version (risky) |

#### Strategy Implementation

```java
package com.example.eventsourcing.concurrency;

import com.example.eventsourcing.exception.OptimisticConcurrencyException;
import org.springframework.stereotype.Component;

/**
 * Different conflict resolution strategies.
 */
@Component
public class ConflictResolutionStrategies {

    /**
     * Strategy 1: Retry with fresh data.
     */
    public <T> T retryWithFreshData(
            String aggregateId,
            EventStore eventStore,
            Function<T, List<DomainEvent>> commandHandler,
            Supplier<T> stateLoader) {

        ConcurrencyRetryHandler retryHandler = new ConcurrencyRetryHandler(3, 100);

        return retryHandler.executeWithRetry(() -> {
            // Always load fresh state
            T currentState = stateLoader.get();
            long currentVersion = eventStore.getCurrentVersion("Employee", aggregateId);

            // Apply command to fresh state
            List<DomainEvent> newEvents = commandHandler.apply(currentState);

            // Try to save
            eventStore.saveEvents("Employee", aggregateId, newEvents, currentVersion);

            return currentState;
        });
    }

    /**
     * Strategy 2: Merge non-conflicting changes.
     */
    public void mergeChanges(
            String aggregateId,
            List<DomainEvent> myEvents,
            List<DomainEvent> theirEvents) {

        // Detect if events affect same fields
        boolean hasConflict = detectConflict(myEvents, theirEvents);

        if (hasConflict) {
            // Cannot auto-merge, need user intervention
            throw new MergeConflictException(
                aggregateId, 
                "Conflicting changes detected, manual merge required"
            );
        }

        // Apply both sets of events in chronological order
        // (This is simplified - real implementation would be more complex)
    }

    private boolean detectConflict(
            List<DomainEvent> events1, 
            List<DomainEvent> events2) {
        // Check if events modify same fields
        // For example, two SalaryChanged events would conflict
        // But SalaryChanged + PositionChanged might not
        
        Set<String> affectedFields1 = extractAffectedFields(events1);
        Set<String> affectedFields2 = extractAffectedFields(events2);
        
        return !Collections.disjoint(affectedFields1, affectedFields2);
    }

    private Set<String> extractAffectedFields(List<DomainEvent> events) {
        return events.stream()
            .map(this::getAffectedField)
            .filter(Objects::nonNull)
            .collect(Collectors.toSet());
    }

    private String getAffectedField(DomainEvent event) {
        if (event instanceof SalaryChanged) return "salary";
        if (event instanceof PositionChanged) return "position";
        if (event instanceof EmployeePromoted) return "level";
        return null;
    }

    /**
     * Strategy 3: Fail with detailed error for user to decide.
     */
    public ConcurrencyConflictDetails getConflictDetails(
            OptimisticConcurrencyException e,
            EventStore eventStore) {

        // Load events that caused the conflict
        List<DomainEvent> conflictingEvents = eventStore.loadEvents(
            e.getAggregateType(),
            e.getAggregateId(),
            e.getExpectedVersion()
        );

        return new ConcurrencyConflictDetails(
            e.getAggregateId(),
            e.getExpectedVersion(),
            e.getActualVersion(),
            conflictingEvents
        );
    }
}

record ConcurrencyConflictDetails(
    String aggregateId,
    long expectedVersion,
    long actualVersion,
    List<DomainEvent> conflictingEvents
) {}
```

---

## 8. Benefits

### Summary Table

| Benefit | Description | Business Value |
|---------|-------------|----------------|
| **Complete Audit Trail** | Every change is recorded as an event | Compliance, security audits |
| **Temporal Queries** | Reconstruct state at any point in time | Historical analysis, debugging |
| **Debugging Capability** | Replay events to understand issues | Faster bug resolution |
| **Event Replay** | Rebuild state/projections from events | Data recovery, new features |
| **Integration Ready** | Events as natural integration points | Microservices communication |
| **Scalability** | Append-only writes are fast | High-throughput systems |
| **Flexibility** | Build new projections without changing core | Analytics, reporting |

### Detailed Benefits

```
┌─────────────────────────────────────────────────────────────────┐
│                    EVENT SOURCING BENEFITS                       │
├─────────────────────────────────────────────────────────────────┤
│                                                                  │
│  1. AUDIT TRAIL                                                  │
│     ┌───────────────────────────────────────────────────────┐   │
│     │ Traditional:  UPDATE employees SET salary=90000       │   │
│     │               WHERE id='EMP-001'                      │   │
│     │               → History lost!                         │   │
│     │                                                        │   │
│     │ Event Sourcing:                                        │   │
│     │   [SalaryChanged: 75K→80K]                            │   │
│     │   [SalaryChanged: 80K→85K]                            │   │
│     │   [SalaryChanged: 85K→90K]                            │   │
│     │               → Complete history preserved!           │   │
│     └───────────────────────────────────────────────────────┘   │
│                                                                  │
│  2. TEMPORAL QUERIES                                             │
│     ┌───────────────────────────────────────────────────────┐   │
│     │ "What was John's salary on June 1st?"                 │   │
│     │                                                        │   │
│     │ Replay events until June 1st → $80,000                │   │
│     │ Current salary (after June 1st) → $90,000             │   │
│     └───────────────────────────────────────────────────────┘   │
│                                                                  │
│  3. DEBUGGING                                                    │
│     ┌───────────────────────────────────────────────────────┐   │
│     │ "Why is this employee's bonus wrong?"                 │   │
│     │                                                        │   │
│     │ Step through events:                                   │   │
│     │   1. EmployeeCreated (base salary: 75K)               │   │
│     │   2. SalaryChanged (75K→80K) ✓                        │   │
│     │   3. BonusCalculated (based on 75K) ← BUG!            │   │
│     │   4. SalaryChanged (80K→90K)                          │   │
│     └───────────────────────────────────────────────────────┘   │
│                                                                  │
│  4. NEW PROJECTIONS                                              │
│     ┌───────────────────────────────────────────────────────┐   │
│     │ Business needs new report: "Salary by Department"     │   │
│     │                                                        │   │
│     │ Traditional: Schema change, migration, downtime       │   │
│     │ Event Sourcing: Replay all SalaryChanged events       │   │
│     │                  → Build new projection → Done!       │   │
│     └───────────────────────────────────────────────────────┘   │
│                                                                  │
└─────────────────────────────────────────────────────────────────┘
```

---

## 9. Trade-offs

### Summary Table

| Trade-off | Impact | Mitigation |
|-----------|--------|------------|
| **Complexity** | More code, steeper learning curve | Start simple, evolve gradually |
| **Storage Growth** | Events never deleted | Event archiving, compression |
| **Eventual Consistency** | Read models may lag | Accept latency, or use synchronous |
| **Event Versioning** | Must handle schema evolution | Upcasters, careful design |
| **Debugging Events** | Can't modify past events | Compensating events |

### Detailed Trade-offs

```
┌─────────────────────────────────────────────────────────────────┐
│                   EVENT SOURCING TRADE-OFFS                      │
├─────────────────────────────────────────────────────────────────┤
│                                                                  │
│  1. COMPLEXITY                                                   │
│     ┌───────────────────────────────────────────────────────┐   │
│     │ Traditional CRUD:                                      │   │
│     │   - One table per entity                               │   │
│     │   - Direct read/write                                  │   │
│     │                                                        │   │
│     │ Event Sourcing:                                        │   │
│     │   - Event store + projections + replay logic          │   │
│     │   - Commands, events, handlers, upcasters             │   │
│     │   - More concepts to understand                       │   │
│     └───────────────────────────────────────────────────────┘   │
│                                                                  │
│  2. STORAGE GROWTH                                               │
│     ┌───────────────────────────────────────────────────────┐   │
│     │ Events are NEVER deleted (immutability principle)     │   │
│     │                                                        │   │
│     │ Example: 10,000 employees × 50 events each            │   │
│     │         = 500,000 event documents                      │   │
│     │                                                        │   │
│     │ Solutions:                                             │   │
│     │   - Archive old events to cold storage                 │   │
│     │   - Compress event data                                │   │
│     │   - Use tiered storage                                 │   │
│     └───────────────────────────────────────────────────────┘   │
│                                                                  │
│  3. EVENTUAL CONSISTENCY                                         │
│     ┌───────────────────────────────────────────────────────┐   │
│     │ Event → Save → (async) → Update Read Model            │   │
│     │                         ↑                             │   │
│     │                    Small delay                         │   │
│     │                                                        │   │
│     │ User saves salary change                               │   │
│     │ Immediately queries list → May not see change yet!    │   │
│     │                                                        │   │
│     │ Solutions:                                             │   │
│     │   - Accept the delay (usually < 100ms)                │   │
│     │   - Use synchronous projections when needed           │   │
│     │   - Show "saving..." indicator                        │   │
│     └───────────────────────────────────────────────────────┘   │
│                                                                  │
│  4. EVENT VERSIONING                                             │
│     ┌───────────────────────────────────────────────────────┐   │
│     │ Events stored in 2022 must be readable in 2025        │   │
│     │                                                        │   │
│     │ Challenge:                                             │   │
│     │   - SalaryChanged V1 has 3 fields                      │   │
│     │   - SalaryChanged V5 has 8 fields                      │   │
│     │   - Must handle ALL versions                          │   │
│     │                                                        │   │
│     │ Solutions:                                             │   │
│     │   - Upcasters (see Section 4)                          │   │
│     │   - Weak schema (JSON is flexible)                     │   │
│     │   - Careful event design                               │   │
│     └───────────────────────────────────────────────────────┘   │
│                                                                  │
└─────────────────────────────────────────────────────────────────┘
```

### When NOT to Use Event Sourcing

| Scenario | Why Not | Alternative |
|----------|---------|-------------|
| Simple CRUD | Overkill | Traditional ORM |
| Real-time requirements | Eventual consistency | Direct database |
| Small team, tight deadline | Learning curve | Start simple |
| Regulatory deletion | Events are immutable | Soft deletes + audit |

---

## 10. Testing Event Sourcing

Testing Event Sourcing requires verifying event emission, replay, versioning, and concurrency.

### Test Categories

```
┌─────────────────────────────────────────────────────────────────┐
│                 EVENT SOURCING TEST PYRAMID                      │
├─────────────────────────────────────────────────────────────────┤
│                                                                  │
│                        ┌─────────┐                               │
│                        │   E2E   │  Full system integration      │
│                        └─────────┘                               │
│                      ┌─────────────┐                             │
│                      │ Integration │  Event store + projections  │
│                      └─────────────┘                             │
│                    ┌─────────────────┐                           │
│                    │     Unit        │  Event handlers, replay   │
│                    └─────────────────┘                           │
│                                                                  │
├─────────────────────────────────────────────────────────────────┤
│  TEST TYPES:                                                     │
│  1. Event Emission - Verify correct events created              │
│  2. Event Replay - Verify state reconstruction                  │
│  3. Versioning - Test upcasters                                 │
│  4. Concurrency - Test optimistic locking                       │
└─────────────────────────────────────────────────────────────────┘
```

### Test Implementation

```java
package com.example.eventsourcing;

import com.example.eventsourcing.event.DomainEvent;
import com.example.eventsourcing.event.employee.*;
import com.example.eventsourcing.exception.OptimisticConcurrencyException;
import com.example.eventsourcing.replay.TimelineReplayService;
import com.example.eventsourcing.replay.EmployeeState;
import com.example.eventsourcing.store.EventStore;
import com.example.eventsourcing.versioning.UpcasterChain;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.*;

/**
 * Comprehensive tests for Event Sourcing implementation.
 */
@SpringBootTest
@Testcontainers
class EventSourcingTests {

    @Container
    static MongoDBContainer mongoDBContainer = new MongoDBContainer("mongo:7.0");

    @Autowired
    private EventStore eventStore;

    @Autowired
    private TimelineReplayService replayService;

    @Autowired
    private UpcasterChain upcasterChain;

    // ============================================
    // 1. EVENT EMISSION TESTS
    // ============================================

    @Nested
    @DisplayName("Event Emission Tests")
    class EventEmissionTests {

        @Test
        @DisplayName("Should emit EmployeeCreated event when creating employee")
        void shouldEmitEmployeeCreatedEvent() {
            // Given
            String employeeId = "EMP-TEST-001";

            EmployeeCreated event = new EmployeeCreated(
                employeeId,
                1,
                "John Doe",
                "john@example.com",
                "Engineer",
                new BigDecimal("75000"),
                "USD",
                "DEPT-001"
            );

            // When
            eventStore.saveEvents("Employee", employeeId, List.of(event), 0);

            // Then
            List<DomainEvent> loaded = eventStore.loadEvents("Employee", employeeId);
            assertThat(loaded).hasSize(1);
            assertThat(loaded.get(0)).isInstanceOf(EmployeeCreated.class);

            EmployeeCreated loadedEvent = (EmployeeCreated) loaded.get(0);
            assertThat(loadedEvent.getName()).isEqualTo("John Doe");
            assertThat(loadedEvent.getSalary()).isEqualByComparingTo("75000");
        }

        @Test
        @DisplayName("Should emit multiple events in correct order")
        void shouldEmitMultipleEventsInOrder() {
            // Given
            String employeeId = "EMP-TEST-002";
            List<DomainEvent> events = List.of(
                new EmployeeCreated(employeeId, 1, "Jane Doe", "jane@example.com", 
                    "Engineer", new BigDecimal("70000"), "USD", "DEPT-001"),
                new SalaryChanged(employeeId, 2, new BigDecimal("70000"), 
                    new BigDecimal("80000"), "USD", "Promotion", 
                    LocalDate.now(), "manager-001"),
                new EmployeePromoted(employeeId, 3, "L3", "L4", "Engineer", 
                    "Senior Engineer", new BigDecimal("10000"))
            );

            // When
            eventStore.saveEvents("Employee", employeeId, events, 0);

            // Then
            List<DomainEvent> loaded = eventStore.loadEvents("Employee", employeeId);
            assertThat(loaded).hasSize(3);
            assertThat(loaded.get(0)).isInstanceOf(EmployeeCreated.class);
            assertThat(loaded.get(1)).isInstanceOf(SalaryChanged.class);
            assertThat(loaded.get(2)).isInstanceOf(EmployeePromoted.class);
        }
    }

    // ============================================
    // 2. EVENT REPLAY TESTS
    // ============================================

    @Nested
    @DisplayName("Event Replay Tests")
    class EventReplayTests {

        @Test
        @DisplayName("Should rebuild state from events")
        void shouldRebuildStateFromEvents() {
            // Given
            String employeeId = "EMP-TEST-003";
            List<DomainEvent> events = List.of(
                new EmployeeCreated(employeeId, 1, "Bob Smith", "bob@example.com", 
                    "Engineer", new BigDecimal("75000"), "USD", "DEPT-001"),
                new SalaryChanged(employeeId, 2, new BigDecimal("75000"), 
                    new BigDecimal("85000"), "USD", "Annual Review", 
                    LocalDate.now(), "manager-001"),
                new PositionChanged(employeeId, 3, "Engineer", "Senior Engineer", 
                    "DEPT-001", "DEPT-002", "Team transfer")
            );
            eventStore.saveEvents("Employee", employeeId, events, 0);

            // When
            EmployeeState state = replayService.replayEvents(
                eventStore.loadEvents("Employee", employeeId)
            );

            // Then
            assertThat(state.getName()).isEqualTo("Bob Smith");
            assertThat(state.getSalary()).isEqualByComparingTo("85000");
            assertThat(state.getPosition()).isEqualTo("Senior Engineer");
            assertThat(state.getVersion()).isEqualTo(3);
        }

        @Test
        @DisplayName("Should get state at specific point in time")
        void shouldGetStateAtSpecificTime() {
            // Given
            String employeeId = "EMP-TEST-004";
            LocalDate pastDate = LocalDate.now().minusDays(10);

            // Create events with different timestamps
            List<DomainEvent> events = List.of(
                createEventAt(employeeId, 1, pastDate.minusDays(5)),
                createEventAt(employeeId, 2, pastDate.plusDays(2)),
                createEventAt(employeeId, 3, pastDate.plusDays(5))
            );
            eventStore.saveEvents("Employee", employeeId, events, 0);

            // When
            EmployeeState stateAtPast = replayService.getStateAt(employeeId, pastDate);

            // Then
            assertThat(stateAtPast).isNotNull();
            assertThat(stateAtPast.getVersion()).isEqualTo(1);
        }
    }

    // ============================================
    // 3. VERSIONING TESTS
    // ============================================

    @Nested
    @DisplayName("Event Versioning Tests")
    class EventVersioningTests {

        @Test
        @DisplayName("Should upcast V1 event to V2")
        void shouldUpcastV1ToV2() {
            // Given - A V1 SalaryChanged event (simulated)
            JsonNode v1EventData = objectMapper.valueToTree(Map.of(
                "eventSchemaVersion", 1,
                "employeeId", "EMP-001",
                "oldSalary", 75000,
                "newSalary", 80000,
                "reason", "Promotion"
            ));

            // When
            JsonNode v2EventData = upcasterChain.upcast(
                "SalaryChanged", 
                v1EventData, 
                1, 
                2
            );

            // Then
            assertThat(v2EventData.get("eventSchemaVersion").asInt()).isEqualTo(2);
            assertThat(v2EventData.has("departmentId")).isTrue();
            assertThat(v2EventData.has("approvedBy")).isTrue();
        }

        @Test
        @DisplayName("Should handle event with no upcaster needed")
        void shouldHandleNoUpcasterNeeded() {
            // Given
            JsonNode v2EventData = objectMapper.valueToTree(Map.of(
                "eventSchemaVersion", 2,
                "employeeId", "EMP-001",
                "departmentId", "DEPT-001"
            ));

            // When
            JsonNode result = upcasterChain.upcast(
                "SalaryChanged", 
                v2EventData, 
                2, 
                2
            );

            // Then
            assertThat(result).isEqualTo(v2EventData);
        }
    }

    // ============================================
    // 4. CONCURRENCY TESTS
    // ============================================

    @Nested
    @DisplayName("Optimistic Concurrency Tests")
    class OptimisticConcurrencyTests {

        @Test
        @DisplayName("Should throw exception on version mismatch")
        void shouldThrowOnVersionMismatch() {
            // Given
            String employeeId = "EMP-TEST-005";
            eventStore.saveEvents("Employee", employeeId, List.of(
                new EmployeeCreated(employeeId, 1, "Test", "test@example.com", 
                    "Pos", BigDecimal.ONE, "USD", "DEPT-001")
            ), 0);

            // When/Then
            assertThatThrownBy(() -> 
                eventStore.saveEvents("Employee", employeeId, List.of(
                    new SalaryChanged(employeeId, 2, BigDecimal.ONE, 
                        BigDecimal.TEN, "USD", "Test", LocalDate.now(), "mgr")
                ), 0)  // Wrong expected version
            ).isInstanceOf(OptimisticConcurrencyException.class);
        }

        @Test
        @DisplayName("Should handle concurrent updates correctly")
        void shouldHandleConcurrentUpdates() throws InterruptedException {
            // Given
            String employeeId = "EMP-TEST-006";
            eventStore.saveEvents("Employee", employeeId, List.of(
                new EmployeeCreated(employeeId, 1, "Concurrent Test", 
                    "concurrent@example.com", "Pos", BigDecimal.ONE, "USD", "DEPT-001")
            ), 0);

            int numThreads = 10;
            ExecutorService executor = Executors.newFixedThreadPool(numThreads);
            CountDownLatch latch = new CountDownLatch(numThreads);
            AtomicInteger successCount = new AtomicInteger(0);
            AtomicInteger conflictCount = new AtomicInteger(0);

            // When - Multiple threads try to save events
            for (int i = 0; i < numThreads; i++) {
                executor.submit(() -> {
                    try {
                        long currentVersion = eventStore.getCurrentVersion("Employee", employeeId);
                        eventStore.saveEvents("Employee", employeeId, List.of(
                            new SalaryChanged(employeeId, currentVersion + 1, 
                                BigDecimal.ONE, BigDecimal.TEN, "USD", 
                                "Concurrent test", LocalDate.now(), "mgr")
                        ), currentVersion);
                        successCount.incrementAndGet();
                    } catch (OptimisticConcurrencyException e) {
                        conflictCount.incrementAndGet();
                    } finally {
                        latch.countDown();
                    }
                });
            }

            latch.await();
            executor.shutdown();

            // Then - Only one should succeed, others should conflict
            assertThat(successCount.get()).isEqualTo(1);
            assertThat(conflictCount.get()).isEqualTo(numThreads - 1);
            
            // Verify final version
            long finalVersion = eventStore.getCurrentVersion("Employee", employeeId);
            assertThat(finalVersion).isEqualTo(2);
        }
    }

    // ============================================
    // 5. INTEGRATION TESTS
    // ============================================

    @Nested
    @DisplayName("Integration Tests")
    class IntegrationTests {

        @Test
        @DisplayName("Should persist and retrieve events end-to-end")
        void shouldPersistAndRetrieveEndToEnd() {
            // Given
            String employeeId = "EMP-INTEGRATION-001";

            // Create employee
            EmployeeCreated created = new EmployeeCreated(
                employeeId, 1, "Integration Test", "integration@example.com",
                "Developer", new BigDecimal("80000"), "USD", "DEPT-001"
            );
            eventStore.saveEvents("Employee", employeeId, List.of(created), 0);

            // Change salary
            SalaryChanged salaryChanged = new SalaryChanged(
                employeeId, 2, new BigDecimal("80000"), new BigDecimal("90000"),
                "USD", "Raise", LocalDate.now(), "manager"
            );
            eventStore.saveEvents("Employee", employeeId, List.of(salaryChanged), 1);

            // When - Rebuild state
            EmployeeState state = replayService.replayEvents(
                eventStore.loadEvents("Employee", employeeId)
            );

            // Then
            assertThat(state.getName()).isEqualTo("Integration Test");
            assertThat(state.getSalary()).isEqualByComparingTo("90000");
            assertThat(state.getVersion()).isEqualTo(2);
        }
    }
}
```

---

## Summary

Event Sourcing is a powerful pattern that provides:

- **Complete audit trail** - Every change is preserved
- **Temporal queries** - State at any point in time
- **Event replay** - Rebuild state from events
- **Debugging capability** - Step through history
- **Integration ready** - Events as natural integration points

### Quick Reference

| Component | Responsibility |
|-----------|---------------|
| **Event Store** | Append-only storage of events |
| **Domain Events** | Immutable facts about state changes |
| **Aggregates** | Consistency boundaries, apply events |
| **Projections** | Read models built from events |
| **Upcasters** | Transform old event versions |
| **Snapshots** | Optimize replay performance |

### Getting Started Checklist

- [ ] Design event schema carefully
- [ ] Implement Event Store with proper indexing
- [ ] Create base event classes
- [ ] Implement aggregate base class
- [ ] Add optimistic concurrency handling
- [ ] Plan for event versioning
- [ ] Consider snapshot strategy
- [ ] Write comprehensive tests

---

*Document Version: 1.0 | Last Updated: March 2024*
