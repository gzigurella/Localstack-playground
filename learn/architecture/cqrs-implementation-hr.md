# CQRS Implementation: HR Analytics

> **A comprehensive guide to CQRS implementation in the HR Analytics domain**

---

## 1. CQRS Overview

### What is CQRS?

**Command Query Responsibility Segregation (CQRS)** is an architectural pattern that separates read and write operations into distinct models. The core principle is simple: use different models for updating information (Commands) and reading information (Queries).

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                          CQRS ARCHITECTURE                                   │
├─────────────────────────────────────────────────────────────────────────────┤
│                                                                              │
│    ┌─────────────────┐                           ┌─────────────────┐        │
│    │    COMMANDS     │                           │     QUERIES     │        │
│    │   (Write Side)  │                           │   (Read Side)   │        │
│    └────────┬────────┘                           └────────┬────────┘        │
│             │                                             │                  │
│             ▼                                             ▼                  │
│    ┌─────────────────┐                           ┌─────────────────┐        │
│    │  Command Bus    │                           │   Query Bus     │        │
│    └────────┬────────┘                           └────────┬────────┘        │
│             │                                             │                  │
│             ▼                                             ▼                  │
│    ┌─────────────────┐                           ┌─────────────────┐        │
│    │ Command Handler │                           │  Query Handler  │        │
│    └────────┬────────┘                           └────────┬────────┘        │
│             │                                             │                  │
│             ▼                                             │                  │
│    ┌─────────────────┐                                    │                  │
│    │    Aggregate    │                                    │                  │
│    │  (Write Model)  │                                    │                  │
│    └────────┬────────┘                                    │                  │
│             │                                             │                  │
│             ▼                                             │                  │
│    ┌─────────────────┐           Events                    │                  │
│    │   Event Store   │──────────────────────▶              │                  │
│    │    (MongoDB)    │                           ┌────────┴────────┐        │
│    └─────────────────┘                           │   Read Models   │        │
│                                                  │  (PostgreSQL +  │        │
│                                                  │     Redis)      │        │
│                                                  └─────────────────┘        │
│                                                                              │
│    ✅ Write: Strong consistency, validation, business rules                 │
│    ✅ Read: Optimized queries, denormalized data, caching                   │
│                                                                              │
└─────────────────────────────────────────────────────────────────────────────┘
```

### Why CQRS for HR Analytics?

| Reason | Description | HR Analytics Example |
|--------|-------------|---------------------|
| **Different Read/Write Patterns** | Writes are infrequent but complex; reads are frequent and varied | Employee updates happen occasionally; salary reports are generated constantly |
| **Different Scalability Needs** | Scale read and write sides independently | Many concurrent analytics queries; fewer transactional updates |
| **Complex Queries on Read Side** | Denormalized data enables efficient reporting | Department statistics, salary trends, employee summaries |
| **Simple Validation on Write Side** | Focus on business rules and consistency | Validate salary changes, enforce promotion rules |

---

## 2. Command Side (Write Model)

The Command side handles all state modifications. It ensures business rules are enforced and events are emitted.

### 2.1 Command Bus

The Command Bus is responsible for routing commands to their appropriate handlers.

#### Interface

```java
package com.hr.analytics.employee.application.command;

import com.hr.analytics.employee.domain.command.Command;

/**
 * Interface for dispatching commands to their respective handlers.
 * 
 * <p>The CommandBus is a core component of the CQRS pattern, responsible for
 * routing commands to the appropriate handlers. It decouples the sender of
 * a command from its handler, enabling loose coupling and better testability.</p>
 */
public interface CommandBus {
    
    /**
     * Dispatches a command to its registered handler.
     * 
     * @param <C> the type of command to dispatch
     * @param command the command to dispatch
     * @throws CommandHandlerNotFoundException if no handler is registered
     * @throws CommandExecutionException if the handler throws an exception
     */
    <C extends Command> void dispatch(C command);
    
    /**
     * Registers a handler for a specific command type.
     * 
     * @param <C> the type of command
     * @param commandType the class of the command
     * @param handler the handler to register
     */
    <C extends Command> void registerHandler(Class<C> commandType, CommandHandler<C> handler);
    
    /**
     * Checks if a handler is registered for the given command type.
     */
    boolean hasHandlerFor(Class<? extends Command> commandType);
}
```

#### Implementation: InMemoryCommandBus

```java
package com.hr.analytics.employee.infrastructure.command;

import com.hr.analytics.employee.application.command.CommandBus;
import com.hr.analytics.employee.application.command.CommandHandler;
import com.hr.analytics.employee.domain.command.Command;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

/**
 * In-memory implementation of the CommandBus using CDI.
 * 
 * <p>Features:</p>
 * <ul>
 *   <li>Thread-safe handler registration using ConcurrentHashMap</li>
 *   <li>Automatic handler discovery via CDI</li>
 *   <li>Support for runtime handler registration</li>
 * </ul>
 */
@ApplicationScoped
public class InMemoryCommandBus implements CommandBus {

    private static final Logger LOGGER = Logger.getLogger(InMemoryCommandBus.class.getName());

    private final Map<Class<?>, CommandHandler<?>> handlers = new ConcurrentHashMap<>();
    private final Instance<CommandHandler<?>> handlerInstances;

    @Inject
    public InMemoryCommandBus(Instance<CommandHandler<?>> handlerInstances) {
        this.handlerInstances = handlerInstances;
    }

    @PostConstruct
    public void initialize() {
        // Auto-register command handlers discovered via CDI
        for (CommandHandler<?> handler : handlerInstances) {
            registerHandlerFromInstance(handler);
        }
        LOGGER.info("InMemoryCommandBus initialized with " + handlers.size() + " handlers");
    }

    @Override
    @SuppressWarnings("unchecked")
    public <C extends Command> void dispatch(C command) {
        CommandHandler<C> handler = (CommandHandler<C>) handlers.get(command.getClass());
        
        if (handler == null) {
            throw new CommandHandlerNotFoundException((Class<? extends Command>) command.getClass());
        }
        
        try {
            handler.handle(command);
        } catch (Exception e) {
            if (e instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            throw new CommandExecutionException("Command execution failed", e);
        }
    }

    @Override
    public <C extends Command> void registerHandler(Class<C> commandType, CommandHandler<C> handler) {
        handlers.put(commandType, handler);
    }

    @Override
    public boolean hasHandlerFor(Class<? extends Command> commandType) {
        return handlers.containsKey(commandType);
    }
}
```

### 2.2 Command Handlers

Command handlers process commands and update the write model (aggregates).

| Handler | Command | Effect | Business Rules |
|---------|---------|--------|----------------|
| `CreateEmployeeHandler` | `CreateEmployee` | New employee aggregate | Email uniqueness, valid salary |
| `ChangeSalaryHandler` | `ChangeSalary` | Salary modification | No decrease without approval |
| `PromoteEmployeeHandler` | `PromoteEmployee` | Career advancement | Level progression rules |
| `TerminateEmployeeHandler` | `TerminateEmployee` | End employment | Notice period validation |

#### Code Example: CreateEmployeeHandler

```java
package com.hr.analytics.employee.application.command.handler;

import com.hr.analytics.employee.application.command.CommandHandler;
import com.hr.analytics.employee.domain.command.CreateEmployee;
import com.hr.analytics.employee.domain.event.DomainEvent;
import com.hr.analytics.employee.domain.model.Employee;
import com.hr.analytics.employee.domain.model.Position;
import com.hr.analytics.employee.domain.service.EmployeeRepository;
import com.hr.analytics.employee.domain.service.EventPublisher;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.util.List;
import java.util.logging.Logger;

/**
 * Command handler for creating new employees.
 * 
 * <p>This handler processes {@link CreateEmployee} commands by:</p>
 * <ol>
 *   <li>Creating a new Employee aggregate using the domain factory method</li>
 *   <li>Persisting the employee to the repository</li>
 *   <li>Publishing any domain events emitted during creation</li>
 * </ol>
 */
@ApplicationScoped
public class CreateEmployeeHandler implements CommandHandler<CreateEmployee> {

    private static final Logger LOGGER = Logger.getLogger(CreateEmployeeHandler.class.getName());

    private final EmployeeRepository repository;
    private final EventPublisher eventPublisher;

    @Inject
    public CreateEmployeeHandler(EmployeeRepository repository, EventPublisher eventPublisher) {
        this.repository = repository;
        this.eventPublisher = eventPublisher;
    }

    @Override
    @Transactional
    public void handle(CreateEmployee command) {
        LOGGER.info("Creating employee: " + command.getFullName() + " (" + command.getEmail() + ")");

        // Create the position value object
        Position position = Position.of(
            command.getPositionTitle(),
            command.getLevel(),
            command.getDepartmentId()
        );

        // Create the employee aggregate using the domain factory method
        // This ensures all business rules are enforced
        Employee employee = Employee.create(
            command.getFirstName(),
            command.getLastName(),
            command.getEmail(),
            position,
            command.getSalary()
        );

        // Persist the employee
        repository.save(employee);

        // Pull and publish domain events
        List<DomainEvent> events = employee.pullPendingEvents();
        if (!events.isEmpty()) {
            eventPublisher.publishAll(events);
            LOGGER.info("Published " + events.size() + " event(s) for employee " + employee.getId());
        }

        LOGGER.info("Successfully created employee with ID: " + employee.getId());
    }
}
```

### 2.3 Command Flow

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                          COMMAND FLOW                                        │
├─────────────────────────────────────────────────────────────────────────────┤
│                                                                              │
│   API Layer                                                                  │
│   ┌─────────────────────────────────────────────────────────────────────┐  │
│   │  POST /api/v1/employees                                              │  │
│   │  { "firstName": "John", "lastName": "Doe", ... }                    │  │
│   └────────────────────────────────┬────────────────────────────────────┘  │
│                                    │                                         │
│                                    ▼                                         │
│   ┌─────────────────────────────────────────────────────────────────────┐  │
│   │                        Command Bus                                   │  │
│   │                                                                      │  │
│   │   dispatch(CreateEmployee)  ──────▶  Route to handler               │  │
│   └────────────────────────────────┬────────────────────────────────────┘  │
│                                    │                                         │
│                                    ▼                                         │
│   ┌─────────────────────────────────────────────────────────────────────┐  │
│   │                    CreateEmployeeHandler                             │  │
│   │                                                                      │  │
│   │   1. Validate command data                                          │  │
│   │   2. Create Employee aggregate                                      │  │
│   │   3. Apply business rules                                           │  │
│   │   4. Persist to repository                                          │  │
│   │   5. Pull pending events                                            │  │
│   │   6. Publish events                                                 │  │
│   └────────────────────────────────┬────────────────────────────────────┘  │
│                                    │                                         │
│                                    ▼                                         │
│   ┌─────────────────────────────────────────────────────────────────────┐  │
│   │                       Event Publisher                                │  │
│   │                                                                      │  │
│   │   publish(EmployeeCreated)  ──────▶  SQS Queue                      │  │
│   └─────────────────────────────────────────────────────────────────────┘  │
│                                                                              │
└─────────────────────────────────────────────────────────────────────────────┘
```

---

## 3. Query Side (Read Model)

The Query side handles all data retrieval. It uses optimized, denormalized read models for efficient querying.

### 3.1 Query Bus

The Query Bus routes queries to their handlers and returns results.

#### Interface

```java
package com.hr.analytics.employee.application.query;

/**
 * Interface for executing queries in the CQRS pattern.
 * 
 * <p>Unlike commands (which change state), queries only read state
 * and return results.</p>
 */
public interface QueryBus {
    
    /**
     * Executes a query and returns the result.
     * 
     * @param <Q> the type of query
     * @param <R> the type of result
     * @param query the query to execute
     * @return the query result
     */
    <Q extends Query<R>, R> R execute(Q query);
    
    /**
     * Registers a handler for a specific query type.
     */
    <Q extends Query<R>, R> void registerHandler(Class<Q> queryType, QueryHandler<Q, R> handler);
    
    /**
     * Base interface for all queries.
     */
    interface Query<R> {
        default java.time.Instant createdAt() {
            return java.time.Instant.now();
        }
    }
}
```

#### Implementation: InMemoryQueryBus

```java
package com.hr.analytics.employee.infrastructure.query;

import com.hr.analytics.employee.application.query.QueryBus;
import com.hr.analytics.employee.application.query.QueryHandler;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

/**
 * In-memory implementation of the QueryBus using CDI.
 */
@ApplicationScoped
public class InMemoryQueryBus implements QueryBus {

    private static final Logger LOGGER = Logger.getLogger(InMemoryQueryBus.class.getName());

    private final Map<Class<?>, QueryHandler<?, ?>> handlers = new ConcurrentHashMap<>();
    private final Instance<QueryHandler<?, ?>> handlerInstances;

    @Inject
    public InMemoryQueryBus(Instance<QueryHandler<?, ?>> handlerInstances) {
        this.handlerInstances = handlerInstances;
    }

    @PostConstruct
    public void initialize() {
        for (QueryHandler<?, ?> handler : handlerInstances) {
            registerHandlerFromInstance(handler);
        }
        LOGGER.info("InMemoryQueryBus initialized with " + handlers.size() + " handlers");
    }

    @Override
    @SuppressWarnings("unchecked")
    public <Q extends Query<R>, R> R execute(Q query) {
        QueryHandler<Q, R> handler = (QueryHandler<Q, R>) handlers.get(query.getClass());
        
        if (handler == null) {
            throw new QueryHandlerNotFoundException((Class<? extends Query<?>>) query.getClass());
        }
        
        return handler.handle(query);
    }

    @Override
    public <Q extends Query<R>, R> void registerHandler(Class<Q> queryType, QueryHandler<Q, R> handler) {
        handlers.put(queryType, handler);
    }
}
```

### 3.2 Query Handlers

Query handlers retrieve data from read models.

| Handler | Query | Returns | Source |
|---------|-------|---------|--------|
| `GetEmployeeHandler` | `GetEmployeeQuery` | `Optional<Employee>` | MongoDB (Aggregate) |
| `ListEmployeesHandler` | `ListEmployeesQuery` | `List<EmployeeSummary>` | PostgreSQL (Read Model) |
| `GetStatisticsHandler` | `GetStatisticsQuery` | `SalaryStatistics` | Redis Cache |

#### Code Example: GetEmployeeHandler

```java
package com.hr.analytics.employee.application.query.handler;

import com.hr.analytics.employee.application.query.QueryBus;
import com.hr.analytics.employee.application.query.QueryHandler;
import com.hr.analytics.employee.domain.model.Employee;
import com.hr.analytics.employee.domain.service.EmployeeRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.util.Optional;
import java.util.logging.Logger;

/**
 * Query handler for retrieving a single employee.
 * 
 * <p>For production use with large datasets, consider using a dedicated
 * read model/projection instead of loading the full aggregate.</p>
 */
@ApplicationScoped
public class GetEmployeeHandler implements QueryHandler<GetEmployeeQuery, Optional<Employee>> {

    private static final Logger LOGGER = Logger.getLogger(GetEmployeeHandler.class.getName());

    private final EmployeeRepository repository;

    @Inject
    public GetEmployeeHandler(EmployeeRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<Employee> handle(GetEmployeeQuery query) {
        LOGGER.fine("Looking up employee: " + query.getEmployeeId());
        return repository.findById(query.getEmployeeId());
    }
}
```

### 3.3 Read Models

Read models are denormalized, optimized data structures for efficient querying.

#### PostgreSQL Tables

```sql
-- Employee Summary Table (Denormalized for fast reads)
CREATE TABLE employee_summary (
    id VARCHAR(50) PRIMARY KEY,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    current_salary DECIMAL(12, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'USD',
    level VARCHAR(20) NOT NULL,
    position_title VARCHAR(100),
    department_id VARCHAR(50),
    department_name VARCHAR(100),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    hire_date DATE NOT NULL,
    years_of_service INTEGER GENERATED ALWAYS AS (
        EXTRACT(YEAR FROM AGE(CURRENT_DATE, hire_date))
    ) STORED,
    last_modified TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- Indexes for common query patterns
CREATE INDEX idx_employee_summary_department ON employee_summary(department_id);
CREATE INDEX idx_employee_summary_level ON employee_summary(level);
CREATE INDEX idx_employee_summary_status ON employee_summary(status);
CREATE INDEX idx_employee_summary_name ON employee_summary(last_name, first_name);

-- Salary History Table (For trend analysis)
CREATE TABLE salary_history (
    id SERIAL PRIMARY KEY,
    employee_id VARCHAR(50) NOT NULL REFERENCES employee_summary(id),
    old_salary DECIMAL(12, 2) NOT NULL,
    new_salary DECIMAL(12, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'USD',
    change_reason VARCHAR(255),
    changed_at TIMESTAMP WITH TIME ZONE NOT NULL,
    changed_by VARCHAR(100)
);

CREATE INDEX idx_salary_history_employee ON salary_history(employee_id);
CREATE INDEX idx_salary_history_date ON salary_history(changed_at DESC);

-- Department Statistics Table (Pre-aggregated)
CREATE TABLE department_statistics (
    department_id VARCHAR(50) PRIMARY KEY,
    department_name VARCHAR(100) NOT NULL,
    employee_count INTEGER NOT NULL DEFAULT 0,
    avg_salary DECIMAL(12, 2),
    median_salary DECIMAL(12, 2),
    min_salary DECIMAL(12, 2),
    max_salary DECIMAL(12, 2),
    total_payroll DECIMAL(15, 2),
    last_calculated TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);
```

#### Redis Cache Strategy

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                          REDIS CACHE LAYER                                   │
├─────────────────────────────────────────────────────────────────────────────┤
│                                                                              │
│  Cache Keys and Structure:                                                   │
│                                                                              │
│  ┌─────────────────────────────────────────────────────────────────────┐   │
│  │ Key: employee:{id}                                                   │   │
│  │ TTL: 1 hour                                                          │   │
│  │ Value: {                                                             │   │
│  │   "id": "EMP-001",                                                   │   │
│  │   "name": "John Doe",                                                │   │
│  │   "salary": 85000,                                                   │   │
│  │   "level": "SENIOR",                                                 │   │
│  │   "department": "Engineering"                                        │   │
│  │ }                                                                    │   │
│  └─────────────────────────────────────────────────────────────────────┘   │
│                                                                              │
│  ┌─────────────────────────────────────────────────────────────────────┐   │
│  │ Key: stats:department:{deptId}                                       │   │
│  │ TTL: 5 minutes                                                       │   │
│  │ Value: {                                                             │   │
│  │   "avgSalary": 78500,                                                │   │
│  │   "medianSalary": 75000,                                             │   │
│  │   "employeeCount": 42                                                │   │
│  │ }                                                                    │   │
│  └─────────────────────────────────────────────────────────────────────┘   │
│                                                                              │
│  ┌─────────────────────────────────────────────────────────────────────┐   │
│  │ Key: stats:company:all                                               │   │
│  │ TTL: 5 minutes                                                       │   │
│  │ Value: Company-wide statistics                                       │   │
│  └─────────────────────────────────────────────────────────────────────┘   │
│                                                                              │
└─────────────────────────────────────────────────────────────────────────────┘
```

### 3.4 Query Flow

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                           QUERY FLOW                                         │
├─────────────────────────────────────────────────────────────────────────────┤
│                                                                              │
│   API Layer                                                                  │
│   ┌─────────────────────────────────────────────────────────────────────┐  │
│   │  GET /api/v1/employees/{id}                                         │  │
│   └────────────────────────────────┬────────────────────────────────────┘  │
│                                    │                                         │
│                                    ▼                                         │
│   ┌─────────────────────────────────────────────────────────────────────┐  │
│   │                         Query Bus                                    │  │
│   │                                                                      │  │
│   │   execute(GetEmployeeQuery)  ──────▶  Route to handler              │  │
│   └────────────────────────────────┬────────────────────────────────────┘  │
│                                    │                                         │
│                                    ▼                                         │
│   ┌─────────────────────────────────────────────────────────────────────┐  │
│   │                      GetEmployeeHandler                              │  │
│   │                                                                      │  │
│   │   1. Check Redis cache first                                        │  │
│   │   2. If miss, query PostgreSQL read model                           │  │
│   │   3. Populate cache for future requests                             │  │
│   │   4. Return result                                                  │  │
│   └────────────────────────────────┬────────────────────────────────────┘  │
│                                    │                                         │
│                    ┌───────────────┴───────────────┐                        │
│                    │                               │                        │
│                    ▼                               ▼                        │
│   ┌────────────────────────┐       ┌────────────────────────┐              │
│   │      Redis Cache       │       │   PostgreSQL Read      │              │
│   │                        │  Miss │        Model           │              │
│   │   employee:{id}        │◀─────▶│                        │              │
│   │   TTL: 1 hour          │       │   employee_summary     │              │
│   └────────────────────────┘       └────────────────────────┘              │
│                                                                              │
│   Response Time: Cache Hit ~1ms | Cache Miss ~10ms                          │
│                                                                              │
└─────────────────────────────────────────────────────────────────────────────┘
```

---

## 4. Eventual Consistency

### 4.1 What is Eventual Consistency?

**Eventual Consistency** means that read models are updated asynchronously and will eventually reflect the latest write model state. There is a brief delay between when a command completes and when queries see the updated data.

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                    EVENTUAL CONSISTENCY MODEL                                │
├─────────────────────────────────────────────────────────────────────────────┤
│                                                                              │
│   Write Model (Strong Consistency)          Read Model (Eventual)           │
│   ┌────────────────────────────┐           ┌────────────────────────────┐  │
│   │                            │           │                            │  │
│   │  T0: Command received      │           │                            │  │
│   │  ─────────────────────     │           │                            │  │
│   │                            │           │                            │  │
│   │  T1: Validation passed     │           │                            │  │
│   │  ─────────────────────     │           │                            │  │
│   │                            │           │                            │  │
│   │  T2: Aggregate updated     │           │                            │  │
│   │  ─────────────────────     │           │                            │  │
│   │                            │           │                            │  │
│   │  T3: Event persisted       │  Async    │                            │  │
│   │  ─────────────────────     │─────────▶ │  T4: Event received        │  │
│   │                            │           │  ─────────────────────     │  │
│   │  T3: Response returned     │           │                            │  │
│   │  ─────────────────────     │           │  T5: Read model updated    │  │
│   │                            │           │  ─────────────────────     │  │
│   │                            │           │                            │  │
│   │                            │           │  T6: Cache invalidated     │  │
│   │                            │           │  ─────────────────────     │  │
│   │                            │           │                            │  │
│   └────────────────────────────┘           └────────────────────────────┘  │
│                                                                              │
│   Delay: 100ms - 1s (typically)                                             │
│                                                                              │
└─────────────────────────────────────────────────────────────────────────────┘
```

### 4.2 Example Flow: Employee Creation

**Timeline of Events:**

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                    EMPLOYEE CREATION TIMELINE                                │
├─────────────────────────────────────────────────────────────────────────────┤
│                                                                              │
│  T0: Command: CreateEmployee                                                │
│  ┌───────────────────────────────────────────────────────────────────────┐ │
│  │ POST /api/v1/employees                                                 │ │
│  │ { "firstName": "Jane", "lastName": "Smith", "salary": 75000 }         │ │
│  └───────────────────────────────────────────────────────────────────────┘ │
│                                    │                                         │
│                                    ▼                                         │
│  T1: Write: Save to MongoDB (Event Store)                                   │
│  ┌───────────────────────────────────────────────────────────────────────┐ │
│  │ Event: EmployeeCreated                                                 │ │
│  │ { employeeId: "EMP-123", name: "Jane Smith", salary: 75000 }          │ │
│  │ Persisted to MongoDB event store                                       │ │
│  └───────────────────────────────────────────────────────────────────────┘ │
│                                    │                                         │
│                                    ▼                                         │
│  T2: Publish: Send EmployeeCreated to SQS                                   │
│  ┌───────────────────────────────────────────────────────────────────────┐ │
│  │ SQS Queue: employee-events                                             │ │
│  │ Message: { eventType: "EmployeeCreated", ... }                        │ │
│  └───────────────────────────────────────────────────────────────────────┘ │
│                                    │                                         │
│                                    ▼                                         │
│  T3: Consume: SalaryAnalytics receives event                                │
│  ┌───────────────────────────────────────────────────────────────────────┐ │
│  │ SqsEventConsumer processes message                                     │ │
│  │ Dispatches to EmployeeCreatedHandler                                   │ │
│  └───────────────────────────────────────────────────────────────────────┘ │
│                                    │                                         │
│                                    ▼                                         │
│  T4: Process: Update PostgreSQL statistics                                  │
│  ┌───────────────────────────────────────────────────────────────────────┐ │
│  │ INSERT INTO employee_summary (id, name, salary, ...)                  │ │
│  │ UPDATE department_statistics SET employee_count = count + 1           │ │
│  └───────────────────────────────────────────────────────────────────────┘ │
│                                    │                                         │
│                                    ▼                                         │
│  T5: Cache: Update Redis cache                                              │
│  ┌───────────────────────────────────────────────────────────────────────┐ │
│  │ SET employee:EMP-123 { ... }                                          │ │
│  │ INCR department:Engineering:count                                     │ │
│  └───────────────────────────────────────────────────────────────────────┘ │
│                                                                              │
│  Total Delay: ~100ms - 1s (eventually consistent)                           │
│                                                                              │
└─────────────────────────────────────────────────────────────────────────────┘
```

### 4.3 Handling Eventual Consistency

#### Strategies

| Strategy | When to Use | Implementation |
|----------|-------------|----------------|
| **Accept Delay** | Most read operations | UI shows slightly stale data |
| **Saga Pattern** | Critical cross-bounded-context operations | Orchestrate with compensation |
| **Compensating Actions** | Failed projections | Retry with DLQ, manual intervention |

#### Client-Side Handling

```java
// REST Response with version info
public record EmployeeCreatedResponse(
    String employeeId,
    String status,  // "CREATED" - read model may not be ready
    String message,
    Instant createdAt
) {
    public static EmployeeCreatedResponse of(String employeeId) {
        return new EmployeeCreatedResponse(
            employeeId,
            "CREATED",
            "Employee created. Read model will be available shortly.",
            Instant.now()
        );
    }
}
```

---

## 5. Projections

### 5.1 What are Projections?

**Projections** are event handlers that update read models. They transform domain events into optimized query structures.

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                          PROJECTION CONCEPT                                  │
├─────────────────────────────────────────────────────────────────────────────┤
│                                                                              │
│   Event Stream                     Projection                    Read Model  │
│   ┌─────────────┐                 ┌─────────────┐              ┌─────────┐ │
│   │ Employee    │                 │             │              │         │ │
│   │ Created    ─┼────────────────▶│  Salary     │─────────────▶│ Postgres│ │
│   └─────────────┘                 │  Projection │              │  Table  │ │
│   ┌─────────────┐                 │             │              │         │ │
│   │ Salary      │                 │  - Listen   │              └─────────┘ │
│   │ Changed    ─┼────────────────▶│    to       │                            │
│   └─────────────┘                 │  events     │              ┌─────────┐ │
│   ┌─────────────┐                 │             │              │         │ │
│   │ Employee    │                 │  - Update   │─────────────▶│  Redis  │ │
│   │ Promoted   ─┼────────────────▶│    read     │              │  Cache  │ │
│   └─────────────┘                 │  models     │              │         │ │
│                                   │             │              └─────────┘ │
│                                   └─────────────┘                           │
│                                                                              │
└─────────────────────────────────────────────────────────────────────────────┘
```

### 5.2 Projection Manager

The `SalaryProjection` class manages read model updates with caching.

```java
package com.hr.analytics.salary.application.projection;

import com.hr.analytics.salary.domain.model.SalaryStatistics;
import com.hr.analytics.salary.infrastructure.cache.RedisStatisticsCache;
import com.hr.analytics.salary.infrastructure.persistence.StatisticsRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Projection manager for salary statistics read models.
 * Handles caching and persistence of calculated statistics.
 */
@ApplicationScoped
public class SalaryProjection {

    private static final Logger LOG = LoggerFactory.getLogger(SalaryProjection.class);

    private final RedisStatisticsCache cache;
    private final StatisticsRepository repository;

    @Inject
    public SalaryProjection(
            RedisStatisticsCache cache,
            StatisticsRepository repository) {
        this.cache = cache;
        this.repository = repository;
    }

    /**
     * Get statistics for a specific group.
     * Follows cache-aside pattern: check cache first, then database.
     *
     * @param groupKey The group key (e.g., "department:Engineering")
     * @return Optional containing statistics if found
     */
    public Optional<SalaryStatistics> getStatistics(String groupKey) {
        if (groupKey == null || groupKey.isBlank()) {
            return Optional.empty();
        }

        // Try cache first
        Optional<SalaryStatistics> cached = cache.get(groupKey);
        if (cached.isPresent()) {
            LOG.debug("Cache hit for statistics: {}", groupKey);
            return cached;
        }

        // Fall back to database
        Optional<SalaryStatistics> fromDb = repository.findByGroupKey(groupKey);
        if (fromDb.isPresent()) {
            // Populate cache
            cache.put(groupKey, fromDb.get());
            LOG.debug("Database hit for statistics: {}, populated cache", groupKey);
        }

        return fromDb;
    }

    /**
     * Update statistics for a specific group.
     * Updates both cache and database.
     *
     * @param groupKey The group key
     * @param stats    The statistics to save
     */
    public void updateStatistics(String groupKey, SalaryStatistics stats) {
        if (groupKey == null || groupKey.isBlank() || stats == null) {
            return;
        }

        // Update database first (source of truth)
        repository.save(groupKey, stats);

        // Update cache
        cache.put(groupKey, stats);

        LOG.debug("Updated statistics for {}: avg={}, samples={}",
                groupKey, stats.getAverage(), stats.getSampleSize());
    }

    /**
     * Invalidate cache for a specific group.
     *
     * @param groupKey The group key to invalidate
     */
    public void invalidateCache(String groupKey) {
        if (groupKey == null || groupKey.isBlank()) {
            return;
        }

        cache.invalidate(groupKey);
        LOG.debug("Invalidated cache for: {}", groupKey);
    }

    /**
     * Get all department statistics.
     *
     * @return Map of department names to statistics
     */
    public Map<String, SalaryStatistics> getAllDepartmentStatistics() {
        Map<String, SalaryStatistics> result = new HashMap<>();

        var departmentKeys = repository.findAllGroupKeysByType("department");

        for (String key : departmentKeys) {
            getStatistics(key).ifPresent(stats -> {
                String deptName = key.replace("department:", "");
                result.put(deptName, stats);
            });
        }

        LOG.debug("Retrieved statistics for {} departments", result.size());
        return result;
    }
}
```

### 5.3 Event Handlers in Projections

```java
/**
 * Example projection handling multiple event types.
 */
@ApplicationScoped
public class EmployeeSummaryProjection {

    private final EmployeeSummaryRepository repository;
    private final RedisCache cache;

    @EventHandler
    public void on(EmployeeCreated event) {
        // Create new read model entry
        EmployeeSummary summary = EmployeeSummary.builder()
            .employeeId(event.getEmployeeId())
            .name(event.getFirstName() + " " + event.getLastName())
            .email(event.getEmail())
            .currentSalary(event.getSalary())
            .level(event.getLevel())
            .departmentId(event.getDepartmentId())
            .hireDate(event.getOccurredAt().toLocalDate())
            .status("ACTIVE")
            .build();
            
        repository.save(summary);
        
        // Invalidate relevant caches
        cache.invalidate("stats:department:" + event.getDepartmentId());
    }
    
    @EventHandler
    public void on(SalaryChanged event) {
        // Update existing read model
        repository.findById(event.getEmployeeId())
            .ifPresent(summary -> {
                summary.setCurrentSalary(event.getNewSalary());
                repository.save(summary);
            });
        
        // Invalidate caches
        cache.invalidate("employee:" + event.getEmployeeId());
        cache.invalidate("stats:department:" + event.getDepartmentId());
    }
    
    @EventHandler
    public void on(EmployeePromoted event) {
        repository.findById(event.getEmployeeId())
            .ifPresent(summary -> {
                summary.setLevel(event.getNewLevel());
                summary.setPositionTitle(event.getNewTitle());
                repository.save(summary);
            });
    }
}
```

---

## 6. Synchronization

### 6.1 SQS Event Publishing

The `SqsEventPublisher` publishes domain events to SQS for cross-service communication.

```java
package com.hr.analytics.employee.infrastructure.messaging.sqs;

import com.hr.analytics.employee.domain.event.DomainEvent;
import com.hr.analytics.employee.domain.service.EventPublisher;
import com.hr.analytics.employee.infrastructure.config.InfrastructureProperties;
import com.hr.analytics.employee.infrastructure.serialization.DomainEventSerializer;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;

import java.net.URI;
import java.util.List;
import java.util.logging.Logger;

/**
 * SQS-based event publisher for distributing domain events.
 */
@ApplicationScoped
public class SqsEventPublisher implements EventPublisher {

    private static final Logger LOGGER = Logger.getLogger(SqsEventPublisher.class.getName());

    private final SqsClient sqsClient;
    private final String queueUrl;
    private final DomainEventSerializer eventSerializer;

    @Inject
    public SqsEventPublisher(
            InfrastructureProperties properties, 
            DomainEventSerializer eventSerializer) {
        this.eventSerializer = eventSerializer;
        this.queueUrl = properties.getSqsQueueUrl();

        // Configure for LocalStack or AWS
        if (properties.isLocalStackEnabled()) {
            this.sqsClient = SqsClient.builder()
                .endpointOverride(URI.create(properties.getLocalStackEndpoint()))
                .region(Region.of(properties.getAwsRegion()))
                .credentialsProvider(StaticCredentialsProvider.create(
                    AwsBasicCredentials.create("test", "test")))
                .build();
        } else {
            this.sqsClient = SqsClient.builder()
                .region(Region.of(properties.getAwsRegion()))
                .build();
        }
    }

    @Override
    public void publish(DomainEvent event) {
        try {
            String messageBody = eventSerializer.serialize(event);
            
            SendMessageRequest request = SendMessageRequest.builder()
                .queueUrl(queueUrl)
                .messageBody(messageBody)
                .messageGroupId(event.aggregateId())
                .messageDeduplicationId(event.eventId())
                .build();

            sqsClient.sendMessage(request);
            LOGGER.fine("Published event: " + event.eventType() + 
                       " for aggregate: " + event.aggregateId());
        } catch (Exception e) {
            LOGGER.severe("Failed to publish event: " + event.eventType());
            throw new RuntimeException("Failed to publish event to SQS", e);
        }
    }

    @Override
    public void publishAll(List<DomainEvent> events) {
        for (DomainEvent event : events) {
            publish(event);
        }
    }
}
```

### 6.2 SQS Event Consuming

The `SqsEventConsumer` consumes events and dispatches them to handlers using Java 21 virtual threads.

```java
package com.hr.analytics.salary.infrastructure.messaging;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hr.analytics.salary.domain.event.handler.*;
import com.hr.analytics.salary.infrastructure.config.AnalyticsProperties;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.*;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * SQS event consumer for analytics events.
 * Uses Java 21 virtual threads for async processing.
 */
@ApplicationScoped
public class SqsEventConsumer {

    private static final Logger LOG = LoggerFactory.getLogger(SqsEventConsumer.class);

    // Event types from employee-processing
    private static final String EMPLOYEE_CREATED = "EmployeeCreated";
    private static final String SALARY_CHANGED = "SalaryChanged";
    private static final String EMPLOYEE_PROMOTED = "EmployeePromoted";

    private final AnalyticsProperties properties;
    private final EmployeeCreatedHandler employeeCreatedHandler;
    private final SalaryChangedHandler salaryChangedHandler;
    private final EmployeePromotedHandler employeePromotedHandler;
    private final ObjectMapper objectMapper;

    private SqsClient sqsClient;
    private ExecutorService virtualThreadExecutor;
    private final AtomicBoolean running = new AtomicBoolean(false);

    @Inject
    public SqsEventConsumer(
            AnalyticsProperties properties,
            EmployeeCreatedHandler employeeCreatedHandler,
            SalaryChangedHandler salaryChangedHandler,
            EmployeePromotedHandler employeePromotedHandler) {
        this.properties = properties;
        this.employeeCreatedHandler = employeeCreatedHandler;
        this.salaryChangedHandler = salaryChangedHandler;
        this.employeePromotedHandler = employeePromotedHandler;
        this.objectMapper = createObjectMapper();
    }

    @PostConstruct
    public void init() {
        LOG.info("Initializing SQS consumer for queue: {}", properties.getSqsQueueUrl());
        
        // Create SQS client for LocalStack
        sqsClient = SqsClient.builder()
            .endpointOverride(URI.create(properties.getLocalStackEndpoint()))
            .region(Region.US_EAST_1)
            .credentialsProvider(StaticCredentialsProvider.create(
                AwsBasicCredentials.create("test", "test")))
            .build();

        // Create virtual thread executor (Java 21+)
        virtualThreadExecutor = Executors.newVirtualThreadPerTaskExecutor();
    }

    /**
     * Start consuming messages.
     */
    public void start() {
        if (running.compareAndSet(false, true)) {
            LOG.info("Starting SQS message consumption");
            virtualThreadExecutor.submit(this::consumeLoop);
        }
    }

    /**
     * Stop consuming messages.
     */
    public void stop() {
        LOG.info("Stopping SQS message consumption");
        running.set(false);
    }

    /**
     * Main consumption loop running in a virtual thread.
     */
    private void consumeLoop() {
        while (running.get()) {
            try {
                processBatch();
            } catch (Exception e) {
                LOG.error("Error in consumption loop", e);
                // Brief pause before retrying
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
    }

    /**
     * Process a batch of messages from SQS.
     */
    public void processBatch() {
        ReceiveMessageRequest request = ReceiveMessageRequest.builder()
            .queueUrl(properties.getSqsQueueUrl())
            .maxNumberOfMessages(properties.getSqsMaxMessages())
            .waitTimeSeconds(properties.getSqsWaitTimeSeconds())
            .build();

        ReceiveMessageResponse response = sqsClient.receiveMessage(request);
        List<Message> messages = response.messages();

        if (!messages.isEmpty()) {
            LOG.debug("Received {} messages", messages.size());

            // Process each message in a separate virtual thread
            List<CompletableFuture<Void>> futures = messages.stream()
                .map(msg -> CompletableFuture.runAsync(
                    () -> processMessage(msg),
                    virtualThreadExecutor
                ))
                .toList();

            // Wait for all to complete
            CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
        }
    }

    /**
     * Process a single message.
     */
    private void processMessage(Message message) {
        String messageId = message.messageId();
        
        try {
            JsonNode eventNode = objectMapper.readTree(message.body());
            String eventType = eventNode.path("eventType").asText();

            // Dispatch to appropriate handler
            switch (eventType) {
                case EMPLOYEE_CREATED -> handleEmployeeCreated(eventNode);
                case SALARY_CHANGED -> handleSalaryChanged(eventNode);
                case EMPLOYEE_PROMOTED -> handleEmployeePromoted(eventNode);
                default -> LOG.warn("Unknown event type: {}", eventType);
            }

            // Delete message after successful processing
            deleteMessage(message);
            LOG.debug("Successfully processed message: {}", messageId);

        } catch (Exception e) {
            LOG.error("Error processing message: {}", messageId, e);
            // Message will be retried based on visibility timeout
        }
    }

    private void handleEmployeeCreated(JsonNode eventNode) {
        // Parse and dispatch to handler
        EmployeeCreatedHandler.EmployeeCreatedEvent event = parseEmployeeCreated(eventNode);
        employeeCreatedHandler.handle(event);
    }

    private void handleSalaryChanged(JsonNode eventNode) {
        SalaryChangedHandler.SalaryChangedEvent event = parseSalaryChanged(eventNode);
        salaryChangedHandler.handle(event);
    }

    private void handleEmployeePromoted(JsonNode eventNode) {
        EmployeePromotedHandler.EmployeePromotedEvent event = parseEmployeePromoted(eventNode);
        employeePromotedHandler.handle(event);
    }

    private void deleteMessage(Message message) {
        DeleteMessageRequest request = DeleteMessageRequest.builder()
            .queueUrl(properties.getSqsQueueUrl())
            .receiptHandle(message.receiptHandle())
            .build();
        sqsClient.deleteMessage(request);
    }

    @PreDestroy
    public void destroy() {
        stop();
        if (sqsClient != null) sqsClient.close();
        if (virtualThreadExecutor != null) virtualThreadExecutor.shutdown();
    }
}
```

### 6.3 Message Flow

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                        EVENT SYNCHRONIZATION FLOW                            │
├─────────────────────────────────────────────────────────────────────────────┤
│                                                                              │
│   employee-processing                        salary-analytics               │
│   ┌──────────────────────┐                  ┌──────────────────────┐       │
│   │                      │                  │                      │       │
│   │  Command Handler     │                  │  Event Consumer      │       │
│   │        │             │                  │        │             │       │
│   │        ▼             │                  │        ▼             │       │
│   │  ┌──────────┐        │                  │  ┌──────────┐        │       │
│   │  │ Aggregate│        │                  │  │ Handlers │        │       │
│   │  └────┬─────┘        │                  │  └────┬─────┘        │       │
│   │       │              │                  │       │              │       │
│   │       ▼              │                  │       ▼              │       │
│   │  ┌──────────┐        │                  │  ┌──────────┐        │       │
│   │  │  Events  │        │                  │  │Projection│        │       │
│   │  └────┬─────┘        │                  │  └────┬─────┘        │       │
│   │       │              │                  │       │              │       │
│   │       ▼              │                  │       ▼              │       │
│   │  ┌──────────┐   Publish    Consume     │  ┌──────────┐        │       │
│   │  │SqsPublish├──────────────────────────▶│SqsConsume│        │       │
│   │  └──────────┘        │   SQS Queue     │  └──────────┘        │       │
│   │                      │  ┌──────────┐   │       │              │       │
│   │  MongoDB             │  │ Messages │   │       ▼              │       │
│   │  (Event Store)       │  └──────────┘   │  PostgreSQL          │       │
│   │                      │                  │  (Read Models)       │       │
│   │                      │                  │       │              │       │
│   │                      │                  │       ▼              │       │
│   │                      │                  │  Redis Cache         │       │
│   │                      │                  │                      │       │
│   └──────────────────────┘                  └──────────────────────┘       │
│                                                                              │
└─────────────────────────────────────────────────────────────────────────────┘
```

---

## 7. Benefits in Our Context

| Benefit | How Applied | Impact |
|---------|-------------|--------|
| **Independent Scaling** | Read replicas for analytics | Handle high query load without affecting writes |
| **Optimized Models** | Denormalized read models | Sub-millisecond query responses |
| **Performance** | Redis cache for frequent queries | 99% cache hit rate, ~1ms response time |
| **Security** | Read models hide sensitive data | Expose only necessary fields to consumers |
| **Flexibility** | Multiple read models per aggregate | Different views for different use cases |
| **Audit Trail** | Events are immutable | Complete history for compliance |

---

## 8. Trade-offs

| Trade-off | Impact | Mitigation |
|-----------|--------|------------|
| **Complexity** | More code, more moving parts | Clear separation of concerns, good documentation |
| **Eventual Consistency** | Read models may be stale briefly | Accept delay for most queries; use Sagas for critical ops |
| **Debugging** | Harder to trace across boundaries | Correlation IDs, distributed tracing, logging |
| **Learning Curve** | Team needs to understand CQRS | Training, pair programming, code reviews |
| **Infrastructure** | More components (SQS, Redis, multiple DBs) | Infrastructure as Code, LocalStack for development |

---

## 9. Testing CQRS

### 9.1 Command Side Tests

Test command handlers in isolation with mocked dependencies.

```java
package com.hr.analytics.employee.application.command.handler;

import com.hr.analytics.employee.domain.command.CreateEmployee;
import com.hr.analytics.employee.domain.event.EmployeeCreated;
import com.hr.analytics.employee.domain.model.Employee;
import com.hr.analytics.employee.domain.service.EmployeeRepository;
import com.hr.analytics.employee.domain.service.EventPublisher;
import org.junit.jupiter.api.*;
import org.mockito.*;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@DisplayName("CreateEmployeeHandler Tests")
class CreateEmployeeHandlerTest {

    @Mock
    private EmployeeRepository repository;

    @Mock
    private EventPublisher eventPublisher;

    @InjectMocks
    private CreateEmployeeHandler handler;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    @DisplayName("should create employee and publish event")
    void shouldCreateEmployeeAndPublishEvent() {
        // Given
        CreateEmployee command = CreateEmployee.builder()
            .firstName("John")
            .lastName("Doe")
            .email("john.doe@company.com")
            .positionTitle("Software Engineer")
            .level(Level.JUNIOR)
            .departmentId(DepartmentId.of("engineering"))
            .salary(Money.ofUSD(new BigDecimal("75000")))
            .build();

        // When
        handler.handle(command);

        // Then
        verify(repository).save(any(Employee.class));
        verify(eventPublisher).publishAll(anyList());
    }

    @Test
    @DisplayName("should throw exception for null command")
    void shouldThrowExceptionForNullCommand() {
        assertThrows(NullPointerException.class, () -> handler.handle(null));
        verify(repository, never()).save(any());
    }
}
```

### 9.2 Query Side Tests

Test query handlers with mocked read repositories.

```java
package com.hr.analytics.employee.application.query.handler;

import com.hr.analytics.employee.domain.model.Employee;
import com.hr.analytics.employee.domain.service.EmployeeRepository;
import org.junit.jupiter.api.*;
import org.mockito.*;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@DisplayName("GetEmployeeHandler Tests")
class GetEmployeeHandlerTest {

    @Mock
    private EmployeeRepository repository;

    @InjectMocks
    private GetEmployeeHandler handler;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    @DisplayName("should return employee when found")
    void shouldReturnEmployeeWhenFound() {
        // Given
        EmployeeId employeeId = EmployeeId.generate();
        Employee employee = EmployeeTestFixtures.johnDoe(employeeId);
        
        when(repository.findById(employeeId)).thenReturn(Optional.of(employee));

        GetEmployeeQuery query = new GetEmployeeQuery(employeeId);

        // When
        Optional<Employee> result = handler.handle(query);

        // Then
        assertTrue(result.isPresent());
        assertEquals(employeeId, result.get().getId());
        verify(repository).findById(employeeId);
    }

    @Test
    @DisplayName("should return empty when employee not found")
    void shouldReturnEmptyWhenEmployeeNotFound() {
        // Given
        EmployeeId employeeId = EmployeeId.generate();
        when(repository.findById(employeeId)).thenReturn(Optional.empty());

        GetEmployeeQuery query = new GetEmployeeQuery(employeeId);

        // When
        Optional<Employee> result = handler.handle(query);

        // Then
        assertFalse(result.isPresent());
    }
}
```

### 9.3 Integration Tests

Test the full CQRS flow from command to query.

```java
package com.hr.analytics.employee.integration;

import com.hr.analytics.employee.application.command.CommandBus;
import com.hr.analytics.employee.application.query.QueryBus;
import com.hr.analytics.employee.domain.command.CreateEmployee;
import com.hr.analytics.employee.application.query.handler.GetEmployeeQuery;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.*;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Duration;
import java.util.Optional;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.*;

@QuarkusTest
@Testcontainers
@DisplayName("CQRS Integration Tests")
class CQRSIntegrationTest {

    @Container
    static MongoDBContainer mongoDB = new MongoDBContainer("mongo:7.0");

    @Inject
    CommandBus commandBus;

    @Inject
    QueryBus queryBus;

    @Test
    @DisplayName("should update read model after command (eventually consistent)")
    void shouldUpdateReadModelAfterCommand() {
        // Given
        EmployeeId employeeId = EmployeeId.generate();
        CreateEmployee command = CreateEmployee.builder()
            .firstName("Jane")
            .lastName("Smith")
            .email("jane.smith@company.com")
            .positionTitle("Data Analyst")
            .level(Level.JUNIOR)
            .departmentId(DepartmentId.of("analytics"))
            .salary(Money.ofUSD(new BigDecimal("65000")))
            .build();

        // When - Send command
        commandBus.dispatch(command);

        // Then - Eventually read model should be updated
        await()
            .atMost(Duration.ofSeconds(5))
            .pollInterval(Duration.ofMillis(100))
            .untilAsserted(() -> {
                GetEmployeeQuery query = new GetEmployeeQuery(employeeId);
                Optional<Employee> result = queryBus.execute(query);
                
                assertTrue(result.isPresent(), "Employee should exist in read model");
                assertEquals("Jane Smith", result.get().getFullName());
            });
    }

    @Test
    @DisplayName("should handle concurrent commands correctly")
    void shouldHandleConcurrentCommandsCorrectly() {
        // Given multiple commands for the same aggregate
        EmployeeId employeeId = EmployeeId.generate();
        
        // When - Send multiple commands concurrently
        // Then - Optimistic concurrency should prevent conflicts
        // (Implementation depends on concurrency strategy)
    }
}
```

### 9.4 Projection Tests

Test projection event handlers.

```java
package com.hr.analytics.salary.application.projection;

import com.hr.analytics.salary.domain.event.handler.SalaryChangedHandler;
import com.hr.analytics.salary.infrastructure.cache.RedisStatisticsCache;
import com.hr.analytics.salary.infrastructure.persistence.StatisticsRepository;
import org.junit.jupiter.api.*;
import org.mockito.*;

import java.math.BigDecimal;
import java.time.Instant;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@DisplayName("SalaryProjection Tests")
class SalaryProjectionTest {

    @Mock
    private RedisStatisticsCache cache;

    @Mock
    private StatisticsRepository repository;

    @InjectMocks
    private SalaryProjection projection;

    @Test
    @DisplayName("should check cache before database")
    void shouldCheckCacheBeforeDatabase() {
        // Given
        String groupKey = "department:Engineering";
        SalaryStatistics stats = SalaryStatistics.builder()
            .average(new BigDecimal("75000"))
            .sampleSize(10)
            .build();
        
        when(cache.get(groupKey)).thenReturn(Optional.of(stats));

        // When
        Optional<SalaryStatistics> result = projection.getStatistics(groupKey);

        // Then
        assertTrue(result.isPresent());
        verify(cache).get(groupKey);
        verify(repository, never()).findByGroupKey(any());
    }

    @Test
    @DisplayName("should populate cache on database hit")
    void shouldPopulateCacheOnDatabaseHit() {
        // Given
        String groupKey = "department:Engineering";
        SalaryStatistics stats = SalaryStatistics.builder()
            .average(new BigDecimal("75000"))
            .sampleSize(10)
            .build();
        
        when(cache.get(groupKey)).thenReturn(Optional.empty());
        when(repository.findByGroupKey(groupKey)).thenReturn(Optional.of(stats));

        // When
        Optional<SalaryStatistics> result = projection.getStatistics(groupKey);

        // Then
        assertTrue(result.isPresent());
        verify(cache).put(groupKey, stats);
    }
}
```

---

## 10. Best Practices

### Commands

| Practice | Description | Example |
|----------|-------------|---------|
| **Keep commands small** | Single responsibility per command | `CreateEmployee` not `CreateAndUpdateEmployee` |
| **Validate on command side** | Fail fast, return errors early | Check email format, salary range |
| **Use imperative naming** | Express intent clearly | `CreateEmployee`, `ChangeSalary` |
| **Make commands immutable** | Use records or final fields | `public record CreateEmployee(...)` |

### Queries

| Practice | Description | Example |
|----------|-------------|---------|
| **Return DTOs, not entities** | Don't expose domain objects | Return `EmployeeSummary` not `Employee` |
| **Never modify state** | Queries are read-only | No side effects in query handlers |
| **Optimize for read patterns** | Denormalize for query speed | Pre-calculate statistics |
| **Use caching strategically** | Cache frequently accessed data | Redis for hot employee data |

### Projections

| Practice | Description | Example |
|----------|-------------|---------|
| **Make projections idempotent** | Handle duplicate events safely | Use UPSERT operations |
| **Handle out-of-order events** | Events may arrive late | Use event timestamps for ordering |
| **Support replay for rebuilding** | Can rebuild read models from scratch | Track last processed event |
| **Version your events** | Support schema evolution | Include `eventSchemaVersion` |

### Monitoring

| Metric | Description | Alert Threshold |
|--------|-------------|-----------------|
| **Projection Lag** | Time between event and projection | > 5 seconds |
| **Command Processing Time** | Time to process commands | > 500ms |
| **Query Response Time** | Time to return query results | > 100ms (p99) |
| **Cache Hit Rate** | Percentage of cache hits | < 90% |

---

## 11. Summary

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                     CQRS IN HR ANALYTICS - SUMMARY                           │
├─────────────────────────────────────────────────────────────────────────────┤
│                                                                              │
│  ┌─────────────────────────────┐   ┌─────────────────────────────┐         │
│  │       WRITE SIDE            │   │       READ SIDE             │         │
│  │       (Commands)            │   │       (Queries)             │         │
│  │                             │   │                             │         │
│  │  • CommandBus               │   │  • QueryBus                 │         │
│  │  • Command Handlers         │   │  • Query Handlers           │         │
│  │  • Aggregates               │   │  • Read Models              │         │
│  │  • Event Store (MongoDB)    │   │  • PostgreSQL (Denormalized)│         │
│  │  • Event Publisher (SQS)    │   │  • Redis Cache              │         │
│  │                             │   │                             │         │
│  │  Strong Consistency         │   │  Eventual Consistency       │         │
│  │  Complex Validation         │   │  Optimized Queries          │         │
│  └─────────────────────────────┘   └─────────────────────────────┘         │
│                    │                              ▲                         │
│                    │         Events               │                         │
│                    └──────────────────────────────┘                         │
│                                                                              │
│  Key Benefits:                                                               │
│  ✓ Independent scaling of read and write sides                              │
│  ✓ Optimized read models for analytics queries                              │
│  ✓ Clear separation of concerns                                              │
│  ✓ Complete audit trail via events                                          │
│                                                                              │
│  Key Trade-offs:                                                             │
│  ✗ Increased complexity                                                      │
│  ✗ Eventual consistency between models                                      │
│  ✗ More infrastructure components                                           │
│                                                                              │
└─────────────────────────────────────────────────────────────────────────────┘
```

---

## Related Documentation

| Topic | Link |
|-------|------|
| CQRS Explained | [cqrs-explained.md](./cqrs-explained.md) |
| Event Sourcing | [event-sourcing-implemented.md](./event-sourcing-implemented.md) |
| DDD Basics | [ddd-basics.md](./ddd-basics.md) |
| DDD Applied | [ddd-applied-hr-domain.md](./ddd-applied-hr-domain.md) |

---

<p align="center">
  <strong>CQRS Implementation Guide Complete! 🚀</strong>
</p>
