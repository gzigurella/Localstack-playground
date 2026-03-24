# Domain-Driven Design: HR Analytics Implementation

## Overview

This document describes how Domain-Driven Design (DDD) principles are applied in the HR Analytics project. The system manages employee lifecycle events and provides real-time analytics on salary data and career progression through a distributed, event-driven architecture.

The project demonstrates several key DDD patterns:
- **Bounded Contexts** with clear module boundaries
- **Aggregate Roots** with invariant enforcement
- **Domain Events** for inter-context communication
- **Value Objects** for type safety and domain modeling
- **Repository Pattern** as Ports in Hexagonal Architecture
- **Event Sourcing** for timeline reconstruction

---

## 1. Bounded Contexts

The system is divided into three distinct bounded contexts, each with its own responsibility and data model.

### 1.1 Employee Processing Context

**Module:** `employee-processing`

**Responsibility:** Manage the complete employee lifecycle from hiring to termination. This is the source of truth for employee data and the origin of all domain events.

**Core Concepts:**
- **Employee Aggregate Root** - Central entity enforcing business rules
- **Domain Events:** `EmployeeCreated`, `SalaryChanged`, `EmployeePromoted`, `PositionChanged`, `EmployeeTerminated`
- **Invariants:** Salary rules (no decreases), promotion rules (sequential levels), termination rules

**Key Invariants:**
| Invariant | Rule | Exception |
|-----------|------|-----------|
| Salary Increase | New salary must be >= old salary | `InvalidSalaryException` |
| Minimum Period | 6 months between salary changes | `InvalidSalaryException` |
| Promotion Order | Sequential levels (JUNIOR→MID→SENIOR) | `PromotionNotAllowedException` |
| Termination | Cannot modify terminated employees | `IllegalStateException` |

---

### 1.2 Salary Analytics Context

**Module:** `salary-analytics`

**Responsibility:** Calculate and serve real-time salary statistics. This context consumes events from the Employee Processing context and maintains projections for analytical queries.

**Core Concepts:**
- **Event-driven projections** - Real-time read models updated by domain events
- **Statistics Calculator** - Pure domain service for statistical calculations
- **Redis caching** - Performance optimization for frequently accessed statistics
- **Event Handlers** - React to `EmployeeCreated`, `SalaryChanged`, `EmployeePromoted`

**Supported Statistics:**
- Average, minimum, maximum salary
- Median, 25th, 75th, 90th percentiles
- Grouped by department, location, or industry

---

### 1.3 Career Replay Context

**Module:** `career-replay`

**Responsibility:** Reconstruct employee state at any point in time through event replay. Implements event sourcing patterns for audit trails and historical analysis.

**Core Concepts:**
- **Event replay** - Reconstruct state by applying historical events
- **Snapshots** - Performance optimization for long event streams
- **Point-in-time queries** - Query state as it existed at a specific timestamp
- **CareerTimeline Aggregate** - Manages event stream and replay logic

---

### Context Map

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                           HR Analytics System                                │
├─────────────────────────────────────────────────────────────────────────────┤
│                                                                              │
│  ┌──────────────────────┐         ┌──────────────────────┐                  │
│  │   Employee           │         │   Salary             │                  │
│  │   Processing         │────────▶│   Analytics          │                  │
│  │                      │  Events │                      │                  │
│  │   [Write Model]      │         │   [Read Model]       │                  │
│  └──────────────────────┘         └──────────────────────┘                  │
│           │                                 ▲                                │
│           │                                 │                                │
│           │ Events (SQS)                    │ Events                         │
│           ▼                                 │                                │
│  ┌──────────────────────┐                   │                                │
│  │   Career             │                   │                                │
│  │   Replay             │───────────────────┘                                │
│  │                      │                                                    │
│  │   [Event Sourcing]   │                                                    │
│  └──────────────────────┘                                                    │
│                                                                              │
│  Legend:                                                                     │
│  ──────────▶  Domain Events (Async via SQS)                                 │
│  ─ ─ ─ ─ ▶  Shared Event Store (MongoDB)                                    │
│                                                                              │
└─────────────────────────────────────────────────────────────────────────────┘
```

---

## 2. Aggregates Design

### 2.1 Employee Aggregate

The Employee aggregate is the core of the employee-processing context. It encapsulates all employee-related state and enforces business rules.

**Structure:**

```
Employee (Aggregate Root)
├── EmployeeId (Value Object)
├── Position (Value Object)
│   ├── title: String
│   ├── level: Level (Enum)
│   └── departmentId: DepartmentId
├── Salary: Money (Value Object)
├── Domain Events (List)
│   ├── EmployeeCreated
│   ├── SalaryChanged
│   ├── EmployeePromoted
│   ├── PositionChanged
│   └── EmployeeTerminated
└── Metadata
    ├── version: long (optimistic locking)
    ├── hireDate: Instant
    └── lastSalaryChangeDate: Instant
```

**Invariants Table:**

| Invariant | Rule | Exception | Implementation |
|-----------|------|-----------|----------------|
| Salary Increase | New salary > old salary | `InvalidSalaryException` | `newSalary.isLessThan(this.salary)` |
| Minimum Period | 6 months between changes | `InvalidSalaryException` | `ChronoUnit.MONTHS.between(...)` |
| Promotion Order | Sequential levels | `PromotionNotAllowedException` | `currentLevel.canPromoteTo(newLevel)` |
| Terminated State | No modifications after termination | `InvalidSalaryException` / `PromotionNotAllowedException` | `if (terminated) throw ...` |

**Code Example - Invariant Enforcement:**

```java
public void changeSalary(Money newSalary) {
    Objects.requireNonNull(newSalary, "New salary cannot be null");
    
    // Invariant 1: Check if terminated
    if (terminated) {
        throw InvalidSalaryException.forTerminatedEmployee(this.id);
    }
    
    // Invariant 2: Check for salary decrease
    if (newSalary.isLessThan(this.salary)) {
        throw new InvalidSalaryException(this.id, this.salary, newSalary);
    }
    
    // Invariant 3: Check minimum period between changes
    long monthsSinceLastChange = ChronoUnit.MONTHS.between(
        this.lastSalaryChangeDate.atZone(java.time.ZoneOffset.UTC),
        Instant.now().atZone(java.time.ZoneOffset.UTC)
    );
    
    if (monthsSinceLastChange < MINIMUM_MONTHS_BETWEEN_SALARY_CHANGES) {
        throw new InvalidSalaryException(this.id, monthsSinceLastChange, 
            MINIMUM_MONTHS_BETWEEN_SALARY_CHANGES);
    }
    
    // Apply change and emit event
    Money previousSalary = this.salary;
    this.salary = newSalary;
    this.lastSalaryChangeDate = Instant.now();
    this.version++;
    
    registerEvent(SalaryChanged.of(
        this.id.asString(),
        this.version,
        previousSalary.getAmount().toString(),
        newSalary.getAmount().toString(),
        newSalary.getCurrencyCode(),
        previousSalary.getLastSalaryChangeDate()
    ));
}
```

**Factory Methods:**

```java
// Creation (emits event)
Employee employee = Employee.create(
    "John", 
    "Doe", 
    "john.doe@company.com",
    Position.of("Software Engineer", Level.JUNIOR, departmentId),
    Money.ofUSD(new BigDecimal("75000"))
);

// Reconstitution (no event - for repository loading)
Employee employee = Employee.reconstitute(
    id, firstName, lastName, email, position, salary,
    hireDate, lastSalaryChangeDate, terminated, terminationDate, version
);
```

---

### 2.2 CareerTimeline Aggregate

The CareerTimeline aggregate manages event streams for replay functionality.

**Structure:**

```
CareerTimeline (Aggregate Root)
├── employeeId: String
├── events: List<TimelineEvent>
├── latestSnapshot: TimelineSnapshot (optional)
├── currentVersion: long
└── Methods
    ├── replayAll() / replayTo() / replayToTimestamp()
    ├── addEvent()
    ├── shouldCreateSnapshot()
    └── createSnapshot()
```

**Key Code - Event Replay:**

```java
public EmployeeState replayTo(long targetVersion, Instant asOf) {
    // Start from snapshot if available and beneficial
    EmployeeState state;
    int startEventIndex;
    
    if (latestSnapshot != null && latestSnapshot.isUsableFor(targetVersion)) {
        state = latestSnapshot.getState();
        startEventIndex = findEventIndexAfterVersion(latestSnapshot.getVersion());
    } else {
        state = EmployeeState.empty(employeeId, asOf);
        startEventIndex = 0;
    }
    
    // Replay events up to target version
    for (int i = startEventIndex; i < events.size(); i++) {
        TimelineEvent event = events.get(i);
        if (event.version() > targetVersion) {
            break;
        }
        state = applyEvent(state, event);
    }
    
    return state;
}
```

---

## 3. Ubiquitous Language

The codebase uses consistent terminology that bridges technical and business domains.

**Glossary Table:**

| Technical Term | Business Term (IT) | Business Term (HR) | Example |
|----------------|-------------------|-------------------|---------|
| `EmployeeCreated` | "Creazione dipendente" | "Assunzione" | "Nuovo dipendente assunto nel sistema" |
| `SalaryChanged` | "Variazione stipendio" | "Aumento / Variazione Retribuzione" | "Aumento stipendio annuale" |
| `EmployeePromoted` | "Promozione" | "Promozione" | "Cambio livello carriera" |
| `PositionChanged` | "Cambio posizione" | "Trasferimento / Ruolo" | "Cambio ruolo o dipartimento" |
| `EmployeeTerminated` | "Terminazione" | "Dimissioni / Licenziamento" | "Fine rapporto lavorativo" |
| `Level.JUNIOR` | "Livello Junior" | "Livello Entry" | "Neo-laureato, 0-2 anni esperienza" |
| `Level.SENIOR` | "Livello Senior" | "Livello Senior" | "5+ anni esperienza" |
| `Money` | "Valore monetario" | "Stipendio / Retribuzione" | "€ 50.000 annui" |

**Code Reflecting Ubiquitous Language:**

```java
// Method names reflect business operations
employee.promote(Level.MID, "Software Engineer II");
employee.changeSalary(Money.ofUSD(new BigDecimal("85000")));
employee.terminateNow("Resignation", true);

// Level enum with business-meaningful values
public enum Level {
    JUNIOR(1, "Junior"),
    MID(2, "Mid-Level"),
    SENIOR(3, "Senior"),
    PRINCIPAL(4, "Principal"),
    STAFF(5, "Staff"),
    MANAGER(6, "Manager"),
    DIRECTOR(7, "Director");
}
```

---

## 4. Value Objects

Value Objects are immutable objects defined by their attributes, not identity. They encapsulate domain concepts and provide type safety.

### 4.1 Money

**Why:** Financial precision, currency support, and preventing primitive obsession.

**Implementation:** `BigDecimal` with `Currency` for precise calculations.

```java
public final class Money {
    
    private final BigDecimal amount;
    private final Currency currency;
    
    // Factory methods
    public static Money of(BigDecimal amount, String currencyCode) { ... }
    public static Money ofUSD(BigDecimal amount) { ... }
    public static Money ofEUR(BigDecimal amount) { ... }
    public static Money zero(Currency currency) { ... }
    
    // Operations
    public boolean isGreaterThan(Money other) { ... }
    public boolean isLessThan(Money other) { ... }
    public Money add(Money other) { ... }
    public Money subtract(Money other) { ... }
    public Money multiply(BigDecimal factor) { ... }
    public BigDecimal percentageIncreaseFrom(Money previous) { ... }
    
    // Invariants enforced
    // - Amount must be non-negative
    // - Currency must be specified
    // - Operations require same currency
}
```

**Usage Example:**

```java
Money currentSalary = Money.ofUSD(new BigDecimal("75000.00"));
Money newSalary = Money.ofUSD(new BigDecimal("82500.00"));

if (newSalary.isGreaterThan(currentSalary)) {
    BigDecimal increasePercent = newSalary.percentageIncreaseFrom(currentSalary);
    // increasePercent = 0.1000 (10%)
}

Money annualBonus = currentSalary.multiply(new BigDecimal("0.15"));
// annualBonus = USD 11250.00
```

---

### 4.2 Position

**Why:** Encapsulates job title, seniority level, and department association as a cohesive unit.

**Implementation:** Composite value object with `with*` methods for immutable updates.

```java
public final class Position {
    
    private final String title;
    private final Level level;
    private final DepartmentId departmentId;
    
    public static Position of(String title, Level level, DepartmentId departmentId) { ... }
    
    // Immutable update methods
    public Position withTitle(String newTitle) { 
        return new Position(newTitle, this.level, this.departmentId); 
    }
    
    public Position withLevel(Level newLevel) { 
        return new Position(this.title, newLevel, this.departmentId); 
    }
    
    public Position withDepartment(DepartmentId newDepartmentId) { 
        return new Position(this.title, this.level, newDepartmentId); 
    }
    
    // Query methods
    public boolean isInDepartment(DepartmentId departmentId) { ... }
    public boolean isTechnicalTrack() { ... }
    public boolean isManagementTrack() { ... }
}
```

---

### 4.3 EmployeeId

**Why:** Type-safe identifier preventing mixing with other UUIDs.

```java
public final class EmployeeId {
    
    private final UUID value;
    
    public static EmployeeId generate() { 
        return new EmployeeId(UUID.randomUUID()); 
    }
    
    public static EmployeeId of(String value) { 
        return new EmployeeId(UUID.fromString(value)); 
    }
    
    public String asString() { 
        return value.toString(); 
    }
}
```

---

## 5. Domain Events

Domain events represent significant occurrences in the domain that other parts of the system need to react to.

### Event Catalog

| Event | When Emitted | Contains |
|-------|--------------|----------|
| `EmployeeCreated` | New employee hired | Full employee data at creation |
| `SalaryChanged` | Salary modified | Previous/new amounts, currency |
| `EmployeePromoted` | Level increased | Previous/new level, title change |
| `PositionChanged` | Role/department change | Previous/new position details |
| `EmployeeTerminated` | Employment ended | Reason, rehire eligibility |

### Base Interface (Sealed)

```java
public sealed interface DomainEvent 
    permits EmployeeCreated, 
            SalaryChanged, 
            EmployeePromoted, 
            PositionChanged, 
            EmployeeTerminated {
    
    String eventId();
    Instant occurredAt();
    String aggregateType();
    String aggregateId();
    long version();
    Map<String, Object> eventData();
    default String eventType() { return this.getClass().getSimpleName(); }
}
```

### Event Implementation (Record)

```java
public record EmployeeCreated(
    String eventId,
    Instant occurredAt,
    String aggregateId,
    long version,
    String firstName,
    String lastName,
    String email,
    String positionTitle,
    String level,
    String departmentId,
    String salaryAmount,
    String salaryCurrency
) implements DomainEvent {
    
    public static EmployeeCreated of(
            String aggregateId,
            String firstName,
            String lastName,
            String email,
            String positionTitle,
            String level,
            String departmentId,
            String salaryAmount,
            String salaryCurrency) {
        return new EmployeeCreated(
            UUID.randomUUID().toString(),
            Instant.now(),
            aggregateId,
            1L,
            firstName, lastName, email,
            positionTitle, level, departmentId,
            salaryAmount, salaryCurrency
        );
    }
    
    @Override
    public String aggregateType() { return "Employee"; }
    
    @Override
    public Map<String, Object> eventData() {
        return Map.of(
            "firstName", firstName,
            "lastName", lastName,
            "email", email,
            "positionTitle", positionTitle,
            "level", level,
            "departmentId", departmentId,
            "salaryAmount", salaryAmount,
            "salaryCurrency", salaryCurrency
        );
    }
}
```

### Event Flow Diagram

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                          Domain Event Flow                                   │
├─────────────────────────────────────────────────────────────────────────────┤
│                                                                              │
│  ┌─────────────┐                                                            │
│  │  Command    │   Employee.create()                                        │
│  │  Handler    │   employee.changeSalary()                                  │
│  │             │   employee.promote()                                       │
│  └──────┬──────┘   employee.terminate()                                     │
│         │                                                                    │
│         ▼                                                                    │
│  ┌─────────────┐                                                            │
│  │  Employee   │   ┌──────────────────────────────────────┐                 │
│  │  Aggregate  │──▶│ pendingEvents: List<DomainEvent>     │                 │
│  │             │   │ - EmployeeCreated                    │                 │
│  └──────┬──────┘   │ - SalaryChanged                      │                 │
│         │          │ - EmployeePromoted                   │                 │
│         │          │ - EmployeeTerminated                 │                 │
│         │          └──────────────────────────────────────┘                 │
│         │                         │                                           │
│         │ pullPendingEvents()     │                                           │
│         ▼                         ▼                                           │
│  ┌─────────────┐          ┌─────────────┐                                    │
│  │ Repository  │          │  Event      │                                    │
│  │ save()      │          │  Publisher  │                                    │
│  └──────┬──────┘          └──────┬──────┘                                    │
│         │                        │                                            │
│         ▼                        ▼                                            │
│  ┌─────────────┐          ┌─────────────┐          ┌─────────────┐          │
│  │  MongoDB    │          │    SQS      │─────────▶│   Salary    │          │
│  │  EventStore │          │   Queue     │          │   Analytics │          │
│  └─────────────┘          └─────────────┘          └─────────────┘          │
│                                   │                                          │
│                                   │                                          │
│                                   ▼                                          │
│                           ┌─────────────┐                                    │
│                           │   Career    │                                    │
│                           │   Replay    │                                    │
│                           └─────────────┘                                    │
│                                                                              │
└─────────────────────────────────────────────────────────────────────────────┘
```

---

## 6. Repositories

Repositories abstract persistence and return fully reconstituted domain objects.

### EmployeeRepository Interface (Port)

```java
/**
 * Repository interface for Employee aggregate persistence.
 * 
 * <p>This is a Port in the hexagonal architecture pattern. It defines the
 * contract for employee persistence without depending on any specific
 * persistence technology.</p>
 */
public interface EmployeeRepository {
    
    Optional<Employee> findById(EmployeeId employeeId);
    
    List<Employee> findByDepartment(DepartmentId departmentId);
    
    void save(Employee employee);
    
    void delete(EmployeeId employeeId);
    
    default boolean existsById(EmployeeId employeeId) {
        return findById(employeeId).isPresent();
    }
    
    List<Employee> findAll();
    
    long count();
    
    long countByDepartment(DepartmentId departmentId);
}
```

### MongoEmployeeRepository (Adapter)

The MongoDB implementation stores events and uses event sourcing:

```java
@ApplicationScoped
public class MongoEmployeeRepository implements EmployeeRepository {
    
    private final MongoEventStore eventStore;
    
    @Override
    public Optional<Employee> findById(EmployeeId employeeId) {
        List<DomainEvent> events = eventStore.loadEvents(employeeId.asString());
        if (events.isEmpty()) {
            return Optional.empty();
        }
        // Reconstruct aggregate from events
        return Optional.of(replayEvents(events));
    }
    
    @Override
    public void save(Employee employee) {
        List<DomainEvent> events = employee.pullPendingEvents();
        if (!events.isEmpty()) {
            eventStore.appendEvents(
                employee.getId().asString(), 
                employee.getVersion(), 
                events
            );
        }
    }
}
```

---

## 7. Domain Services

Domain services encapsulate domain logic that doesn't naturally fit within an aggregate.

### When to Use Domain Services

- **Cross-aggregate operations** (though we prefer events)
- **Stateless calculations** on domain data
- **Complex business rules** involving multiple entities

### Example: StatisticsCalculator

A pure domain service with no side effects:

```java
/**
 * Domain service for calculating salary statistics.
 * Pure functions with no side effects - stateless.
 */
public class StatisticsCalculator {

    public SalaryStatistics calculate(List<BigDecimal> salaries) {
        return SalaryStatistics.from(salaries, null);
    }
    
    public SalaryStatistics calculate(List<BigDecimal> salaries, String groupKey) {
        return SalaryStatistics.from(salaries, groupKey);
    }
    
    public Map<String, SalaryStatistics> calculateByDepartment(
            Map<String, List<BigDecimal>> departmentSalaries) {
        return departmentSalaries.entrySet().stream()
            .collect(Collectors.toMap(
                Map.Entry::getKey,
                entry -> SalaryStatistics.from(entry.getValue(), entry.getKey())
            ));
    }
    
    public BigDecimal calculateMedian(List<BigDecimal> salaries) {
        return calculatePercentile(salaries, 50);
    }
    
    public BigDecimal calculateStandardDeviation(List<BigDecimal> salaries) {
        // Statistical calculation implementation
    }
    
    public SalaryStatistics merge(SalaryStatistics stats1, SalaryStatistics stats2) {
        // Weighted average merge for distributed calculations
    }
}
```

### Example: TimelineReplayService

A domain service interface for event replay:

```java
public interface TimelineReplayService {
    
    CareerTimeline loadTimeline(String employeeId);
    
    EmployeeState replayCurrentState(String employeeId);
    
    EmployeeState replayStateAt(String employeeId, Instant asOf);
    
    EmployeeState replayStateAtVersion(String employeeId, long version);
    
    List<CareerTimeline.TimelineEvent> getEventHistory(String employeeId);
    
    Optional<TimelineSnapshot> getLatestSnapshot(String employeeId);
}
```

---

## 8. Module Structure

The project follows Hexagonal Architecture (Ports and Adapters) within each bounded context.

```
employee-processing/
├── src/main/java/com/hr/analytics/employee/
│   │
│   ├── domain/                    # Pure domain logic (no dependencies)
│   │   ├── model/                 # Aggregates, Value Objects
│   │   │   ├── Employee.java      # Aggregate Root
│   │   │   ├── EmployeeId.java    # Value Object
│   │   │   ├── Money.java         # Value Object
│   │   │   ├── Position.java      # Value Object
│   │   │   ├── Level.java         # Enum
│   │   │   └── DepartmentId.java  # Value Object
│   │   │
│   │   ├── event/                 # Domain Events
│   │   │   ├── DomainEvent.java   # Sealed interface
│   │   │   ├── EmployeeCreated.java
│   │   │   ├── SalaryChanged.java
│   │   │   ├── EmployeePromoted.java
│   │   │   ├── PositionChanged.java
│   │   │   └── EmployeeTerminated.java
│   │   │
│   │   ├── command/               # Command DTOs
│   │   │   ├── Command.java
│   │   │   ├── CreateEmployee.java
│   │   │   ├── ChangeSalary.java
│   │   │   ├── PromoteEmployee.java
│   │   │   └── TerminateEmployee.java
│   │   │
│   │   ├── exception/             # Domain Exceptions
│   │   │   ├── DomainException.java
│   │   │   ├── InvalidSalaryException.java
│   │   │   ├── PromotionNotAllowedException.java
│   │   │   └── EmployeeNotFoundException.java
│   │   │
│   │   └── service/               # Repository Interfaces (Ports)
│   │       ├── EmployeeRepository.java
│   │       └── EventPublisher.java
│   │
│   ├── application/               # Use Cases / Application Services
│   │   ├── command/
│   │   │   ├── CommandBus.java
│   │   │   ├── CommandHandler.java
│   │   │   └── handler/
│   │   │       ├── CreateEmployeeHandler.java
│   │   │       ├── ChangeSalaryHandler.java
│   │   │       ├── PromoteEmployeeHandler.java
│   │   │       └── TerminateEmployeeHandler.java
│   │   │
│   │   ├── query/
│   │   │   ├── QueryBus.java
│   │   │   ├── QueryHandler.java
│   │   │   └── handler/
│   │   │       ├── GetEmployeeHandler.java
│   │   │       └── ListEmployeesHandler.java
│   │   │
│   │   ├── event/
│   │   │   ├── EventHandler.java
│   │   │   └── handler/
│   │   │       └── EmployeeEventPublisher.java
│   │   │
│   │   └── service/
│   │       └── EmployeeApplicationService.java
│   │
│   └── infrastructure/            # Adapters (frameworks, DB, messaging)
│       ├── persistence/
│       │   ├── mongodb/
│       │   │   ├── MongoEmployeeRepository.java
│       │   │   ├── MongoEventStore.java
│       │   │   └── MongoClientProducer.java
│       │   │
│       │   ├── postgresql/
│       │   │   ├── PostgreSQLEmployeeReadRepository.java
│       │   │   └── PostgreSQLClientProducer.java
│       │   │
│       │   ├── EventStore.java    # Interface
│       │   └── EventDocument.java # MongoDB Document
│       │
│       ├── messaging/
│       │   └── sqs/
│       │       ├── SqsEventPublisher.java
│       │       └── SqsClientProducer.java
│       │
│       ├── rest/
│       │   ├── EmployeeResource.java
│       │   └── dto/
│       │       ├── CreateEmployeeRequest.java
│       │       ├── ChangeSalaryRequest.java
│       │       ├── PromoteEmployeeRequest.java
│       │       ├── TerminateEmployeeRequest.java
│       │       ├── EmployeeResponse.java
│       │       └── ErrorResponse.java
│       │
│       ├── config/
│       │   └── InfrastructureProperties.java
│       │
│       ├── serialization/
│       │   └── DomainEventSerializer.java
│       │
│       └── exception/
│           ├── InfrastructureException.java
│           ├── PersistenceException.java
│           ├── EventSerializationException.java
│           ├── OptimisticConcurrencyException.java
│           └── ConnectionException.java
│
└── src/test/java/
    └── com/hr/analytics/employee/
        └── domain/model/
            ├── EmployeeTest.java
            └── MoneyTest.java
```

### Architecture Guidelines

1. **No framework dependencies in `domain/`** - Pure Java only
2. **All dependencies point inward** - Infrastructure depends on Application, Application depends on Domain
3. **Domain events as integration mechanism** - Bounded contexts communicate via events
4. **Repository interfaces in domain** - Implementations in infrastructure

```
                    ┌─────────────────────┐
                    │   Infrastructure    │
                    │  (REST, DB, MQ)     │
                    └──────────┬──────────┘
                               │
                               ▼
                    ┌─────────────────────┐
                    │    Application      │
                    │ (Use Cases, CQRS)   │
                    └──────────┬──────────┘
                               │
                               ▼
                    ┌─────────────────────┐
                    │      Domain         │
                    │ (Aggregates, VOs)   │
                    └─────────────────────┘
```

---

## 9. Testing Strategy

The project follows the test pyramid with emphasis on fast unit tests for domain logic.

### Test Pyramid for DDD

```
                    ┌─────────────────────┐
                    │       E2E Tests     │  ← Few, Slow
                    │   (Full Contexts)   │
                    └──────────┬──────────┘
                               │
                    ┌─────────────────────┐
                    │  Integration Tests  │  ← Some, Medium
                    │ (Repositories, DB)  │
                    └──────────┬──────────┘
                               │
          ┌────────────────────────────────────────────┐
          │              Unit Tests                    │  ← Many, Fast
          │    (Aggregates, Value Objects, Services)   │
          └────────────────────────────────────────────┘
```

### Unit Tests: Aggregate Invariants

```java
@DisplayName("Employee Aggregate Tests")
class EmployeeTest {

    @Nested
    @DisplayName("Salary Change")
    class SalaryChange {

        @Test
        @DisplayName("Should throw InvalidSalaryException when new salary is lower")
        void shouldThrowWhenNewSalaryIsLower() {
            Employee employee = createEmployeeWithOldSalaryDate();
            Money lowerSalary = Money.ofUSD(new BigDecimal("50000"));

            InvalidSalaryException exception = assertThrows(
                InvalidSalaryException.class,
                () -> employee.changeSalary(lowerSalary)
            );

            assertTrue(exception.getMessage().contains("Cannot decrease salary"));
            assertEquals("SALARY_DECREASE", exception.getViolationType());
        }

        @Test
        @DisplayName("Should throw InvalidSalaryException when less than 6 months")
        void shouldThrowWhenLessThan6MonthsSinceLastChange() {
            Employee employee = EmployeeBuilder.anEmployee().build();
            Money newSalary = Money.ofUSD(new BigDecimal("80000"));

            InvalidSalaryException exception = assertThrows(
                InvalidSalaryException.class,
                () -> employee.changeSalary(newSalary)
            );

            assertEquals("MINIMUM_PERIOD_NOT_MET", exception.getViolationType());
        }

        @Test
        @DisplayName("Should emit SalaryChanged event when salary is changed")
        void shouldEmitSalaryChangedEvent() {
            Employee employee = createEmployeeWithOldSalaryDate();
            Money newSalary = Money.ofUSD(new BigDecimal("85000"));

            employee.changeSalary(newSalary);

            List<DomainEvent> events = employee.pullPendingEvents();
            SalaryChanged lastEvent = (SalaryChanged) events.get(events.size() - 1);
            
            assertEquals(newSalary.getAmount().toString(), lastEvent.newAmount());
        }
    }

    @Nested
    @DisplayName("Promotion")
    class Promotion {

        @Test
        @DisplayName("Should throw PromotionNotAllowedException when skipping levels")
        void shouldThrowWhenSkippingLevels() {
            Employee employee = EmployeeBuilder.anEmployee()
                .withLevel(Level.JUNIOR)
                .build();

            PromotionNotAllowedException exception = assertThrows(
                PromotionNotAllowedException.class,
                () -> employee.promote(Level.SENIOR, "Senior Engineer")
            );

            assertTrue(exception.getMessage().contains("Level skipping is not allowed"));
            assertEquals("LEVEL_SKIP_NOT_ALLOWED", exception.getReason());
        }
    }
}
```

### Integration Tests: Repository Implementations

```java
@Testcontainers
class MongoEventStoreTest extends AbstractMongoTest {

    @Container
    static MongoDBContainer mongoDBContainer = new MongoDBContainer("mongo:7.0");

    @Inject
    MongoEventStore eventStore;

    @Test
    @DisplayName("Should append and load events correctly")
    void shouldAppendAndLoadEvents() {
        String employeeId = UUID.randomUUID().toString();
        List<DomainEvent> events = List.of(
            createEmployeeCreatedEvent(employeeId),
            createSalaryChangedEvent(employeeId)
        );

        eventStore.appendEvents(employeeId, 1, events);
        List<DomainEvent> loaded = eventStore.loadEvents(employeeId);

        assertEquals(2, loaded.size());
        assertInstanceOf(EmployeeCreated.class, loaded.get(0));
        assertInstanceOf(SalaryChanged.class, loaded.get(1));
    }
}
```

---

## 10. Lessons Learned

### What Works Well

| Practice | Benefit |
|----------|---------|
| **Clear Bounded Contexts** | Team autonomy, independent deployment, reduced cognitive load |
| **Event-Driven Communication** | Loose coupling between contexts, audit trail, replay capability |
| **Ubiquitous Language in Code** | Reduced translation errors, better communication with stakeholders |
| **Value Objects** | Type safety, immutability, self-documenting code |
| **Sealed Event Interface** | Compile-time safety, exhaustive pattern matching |
| **Aggregate Root Pattern** | Consistency boundaries, controlled access to entities |
| **Factory Methods** | Encapsulated creation logic, event emission on creation |
| **Test Builders** | Readable test data construction, fluent API |

### What to Improve

| Area | Current State | Improvement |
|------|---------------|-------------|
| **Snapshot Strategy** | Manual threshold | Auto-tuning based on replay performance |
| **Event Versioning** | Implicit via new event types | Explicit schema registry |
| **Read Models** | Single PostgreSQL projection | Multiple optimized projections |
| **Saga/Process Manager** | Simple event handlers | Formal saga pattern for complex workflows |
| **Domain Events Documentation** | Code-only | Event catalog with schema documentation |

### Best Practices Adopted

1. **Always emit events from aggregates** - Never from application services
2. **Pull events after save** - Application layer calls `pullPendingEvents()` after repository `save()`
3. **Immutable value objects** - All VOs are final classes with final fields
4. **Sealed interfaces** - Use Java sealed interfaces for event hierarchies
5. **Meaningful exceptions** - Domain exceptions carry business context
6. **Builder pattern** - Complex value objects use builders
7. **Test data builders** - `EmployeeBuilder` for readable test setup

### Anti-Patterns Avoided

| Anti-Pattern | How Avoided |
|--------------|-------------|
| **Anemic Domain Model** | Business logic in aggregates, not services |
| **Primitive Obsession** | Value objects for IDs, Money, Position |
| **Leaky Abstractions** | Repository interface in domain, implementation in infrastructure |
| **God Objects** | Single responsibility per aggregate |
| **Hidden Dependencies** | Explicit dependencies via constructor injection |

---

## References

- **Domain-Driven Design** by Eric Evans
- **Implementing Domain-Driven Design** by Vaughn Vernon
- **Hexagonal Architecture** by Alistair Cockburn
- **Event Sourcing Pattern** - Martin Fowler
- [Project Source Code](../..)
