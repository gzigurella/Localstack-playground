# 🔄 CQRS Explained

> Command Query Responsibility Segregation - Separate read and write operations for optimal performance.

---

## 🤔 What is CQRS?

CQRS stands for **Command Query Responsibility Segregation**. The core idea is simple:

> **Use different models for reading and writing data**

### Traditional Approach vs CQRS

```
┌─────────────────────────────────────────────────────────────────┐
│                 TRADITIONAL (CRUD)                               │
├─────────────────────────────────────────────────────────────────┤
│                                                                  │
│                    ┌─────────────┐                              │
│                    │   Service   │                              │
│                    └──────┬──────┘                              │
│                           │                                      │
│                           ▼                                      │
│                    ┌─────────────┐                              │
│                    │   Model     │                              │
│                    │  (Same for  │                              │
│                    │ Read/Write) │                              │
│                    └──────┬──────┘                              │
│                           │                                      │
│                           ▼                                      │
│                    ┌─────────────┐                              │
│                    │  Database   │                              │
│                    └─────────────┘                              │
│                                                                  │
│  ❌ Same model for complex reads and writes                     │
│  ❌ Optimized for neither                                       │
│  ❌ Complex queries hurt write performance                      │
│                                                                  │
└─────────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────────┐
│                      CQRS                                        │
├─────────────────────────────────────────────────────────────────┤
│                                                                  │
│     COMMANDS (Writes)           QUERIES (Reads)                 │
│            │                          │                          │
│            ▼                          ▼                          │
│     ┌─────────────┐           ┌─────────────┐                  │
│     │   Command   │           │   Query     │                  │
│     │   Handler   │           │   Handler   │                  │
│     └──────┬──────┘           └──────┬──────┘                  │
│            │                          │                          │
│            ▼                          ▼                          │
│     ┌─────────────┐           ┌─────────────┐                  │
│     │   Write     │           │    Read     │                  │
│     │   Model     │           │   Model     │                  │
│     │ (Aggregate) │           │ (Projection)│                  │
│     └──────┬──────┘           └──────┬──────┘                  │
│            │                          │                          │
│            ▼                          ▼                          │
│     ┌─────────────┐           ┌─────────────┐                  │
│     │  Event      │──Events──▶│ PostgreSQL  │                  │
│     │  Store      │           │  (Read DB)  │                  │
│     │ (MongoDB)   │           │             │                  │
│     └─────────────┘           └─────────────┘                  │
│                                                                  │
│  ✅ Each model optimized for its purpose                        │
│  ✅ Scale read and write independently                          │
│  ✅ Complex queries don't affect writes                         │
│                                                                  │
└─────────────────────────────────────────────────────────────────┘
```

---

## 📚 Core Concepts

### 1. Commands

Commands express **intent** to change state. They are imperatives:

```java
// Command - expresses intent to do something
public record HireEmployeeCommand(
    EmployeeId employeeId,
    FullName name,
    Email email,
    Salary initialSalary,
    DepartmentId departmentId,
    Level level
) {
    // Commands are immutable data carriers
    // No behavior, just data
}

public record UpdateSalaryCommand(
    EmployeeId employeeId,
    Salary newSalary,
    String reason
) {}

public record PromoteEmployeeCommand(
    EmployeeId employeeId,
    Level newLevel
) {}
```

**Command Characteristics:**
- Named as imperatives (Hire, Update, Promote)
- Immutable
- Validated before processing
- Return nothing (or just success/failure)

---

### 2. Command Handlers

Process commands and update the write model:

```java
@ApplicationScoped
public class HireEmployeeCommandHandler implements CommandHandler<HireEmployeeCommand> {
    
    private final EmployeeRepository employeeRepository;
    private final EventPublisher eventPublisher;
    private final UniqueEmailChecker emailChecker;
    
    @Override
    public void handle(HireEmployeeCommand command) {
        // 1. Validate business rules
        if (!emailChecker.isUnique(command.email())) {
            throw new DuplicateEmailException(command.email());
        }
        
        // 2. Create aggregate
        Employee employee = Employee.hire(
            command.employeeId(),
            command.name(),
            command.initialSalary(),
            command.level()
        );
        
        // 3. Persist
        employeeRepository.save(employee);
        
        // 4. Events will be published by infrastructure
    }
}

@ApplicationScoped
public class UpdateSalaryCommandHandler implements CommandHandler<UpdateSalaryCommand> {
    
    private final EmployeeRepository employeeRepository;
    
    @Override
    public void handle(UpdateSalaryCommand command) {
        // 1. Load aggregate
        Employee employee = employeeRepository
            .findById(command.employeeId())
            .orElseThrow(() -> new EmployeeNotFoundException(command.employeeId()));
        
        // 2. Execute business logic
        employee.updateSalary(command.newSalary());
        
        // 3. Save (events are persisted and published)
        employeeRepository.save(employee);
    }
}
```

---

### 3. Queries

Queries request data without changing state:

```java
// Query - requests data
public record GetEmployeeByIdQuery(
    EmployeeId employeeId
) {}

public record GetSalaryStatisticsQuery(
    DepartmentId departmentId,
    DateRange period
) {}

public record SearchEmployeesQuery(
    String searchTerm,
    int page,
    int size
) {}

// Query result - DTO for read side
public record EmployeeSummary(
    String employeeId,
    String name,
    BigDecimal currentSalary,
    String level,
    String department,
    int yearsOfService
) {}
```

**Query Characteristics:**
- Named as questions (Get, Find, Search)
- Immutable
- Never modify state
- Return DTOs, not domain objects

---

### 4. Query Handlers

Process queries against the read model:

```java
@ApplicationScoped
public class GetEmployeeByIdQueryHandler implements QueryHandler<GetEmployeeByIdQuery, EmployeeSummary> {
    
    private final EmployeeReadRepository readRepository;
    
    @Override
    public EmployeeSummary handle(GetEmployeeByIdQuery query) {
        // Direct read from optimized read model
        return readRepository.findSummaryById(query.employeeId())
            .orElseThrow(() -> new EmployeeNotFoundException(query.employeeId()));
    }
}

@ApplicationScoped
public class GetSalaryStatisticsQueryHandler implements QueryHandler<GetSalaryStatisticsQuery, SalaryStatistics> {
    
    private final SalaryAnalyticsRepository analyticsRepository;
    
    @Override
    public SalaryStatistics handle(GetSalaryStatisticsQuery query) {
        // Complex queries are easy with denormalized read models
        return SalaryStatistics.builder()
            .averageSalary(analyticsRepository.getAverageSalary(query.departmentId()))
            .medianSalary(analyticsRepository.getMedianSalary(query.departmentId()))
            .percentiles(analyticsRepository.getPercentiles(query.departmentId()))
            .employeeCount(analyticsRepository.getEmployeeCount(query.departmentId()))
            .build();
    }
}
```

---

### 5. Read Models (Projections)

Read models are **denormalized** views optimized for queries:

```
┌─────────────────────────────────────────────────────────────────┐
│                     READ MODELS                                  │
├─────────────────────────────────────────────────────────────────┤
│                                                                  │
│  WRITE MODEL (Normalized)                                       │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │ Employee Aggregate                                        │  │
│  │ - id: EmployeeId                                         │  │
│  │ - name: FullName                                         │  │
│  │ - salary: Salary                                         │  │
│  │ - level: Level                                           │  │
│  │ - departmentId: DepartmentId                             │  │
│  │ - hireDate: LocalDate                                    │  │
│  │ - salaryHistory: List<SalaryEntry>                       │  │
│  └──────────────────────────────────────────────────────────┘  │
│                           │                                      │
│                           │ Events                               │
│                           ▼                                      │
│  READ MODELS (Denormalized)                                     │
│                                                                  │
│  ┌─────────────────────────┐  ┌─────────────────────────┐      │
│  │ employee_summary        │  │ salary_statistics       │      │
│  │ (PostgreSQL)            │  │ (PostgreSQL)            │      │
│  │                         │  │                         │      │
│  │ id (PK)                 │  │ department_id (PK)      │      │
│  │ name                    │  │ avg_salary              │      │
│  │ current_salary          │  │ median_salary           │      │
│  │ level                   │  │ min_salary              │      │
│  │ department_name         │  │ max_salary              │      │
│  │ years_of_service        │  │ employee_count          │      │
│  │ hire_date               │  │ last_updated            │      │
│  │                         │  │                         │      │
│  │ Indexed for fast lookup │  │ Pre-aggregated for      │      │
│  │ by id, name, department │  │ instant statistics      │      │
│  └─────────────────────────┘  └─────────────────────────┘      │
│                                                                  │
│  ┌─────────────────────────┐  ┌─────────────────────────┐      │
│  │ employee_search         │  │ salary_history_view     │      │
│  │ (Elasticsearch)         │  │ (PostgreSQL)            │      │
│  │                         │  │                         │      │
│  │ Full-text search on     │  │ id (PK)                 │      │
│  │ name, skills, title     │  │ employee_id (FK)        │      │
│  │                         │  │ old_salary              │      │
│  │                         │  │ new_salary              │      │
│  │                         │  │ changed_at              │      │
│  │                         │  │ reason                  │      │
│  └─────────────────────────┘  └─────────────────────────┘      │
│                                                                  │
└─────────────────────────────────────────────────────────────────┘
```

---

### 6. Projectors (Event Handlers)

Build and maintain read models from events:

```java
@ApplicationScoped
public class EmployeeSummaryProjector {
    
    private final EmployeeSummaryRepository repository;
    
    @EventHandler
    public void on(EmployeeHiredEvent event) {
        // Create new read model entry
        EmployeeSummary summary = EmployeeSummary.builder()
            .employeeId(event.employeeId())
            .name(event.name())
            .currentSalary(event.initialSalary())
            .level(event.level())
            .hireDate(event.occurredAt().toLocalDate())
            .yearsOfService(0)
            .build();
            
        repository.save(summary);
    }
    
    @EventHandler
    public void on(SalaryUpdatedEvent event) {
        // Update existing read model
        repository.findById(event.employeeId())
            .ifPresent(summary -> {
                summary.setCurrentSalary(event.newSalary());
                repository.save(summary);
            });
    }
    
    @EventHandler
    public void on(EmployeePromotedEvent event) {
        repository.findById(event.employeeId())
            .ifPresent(summary -> {
                summary.setLevel(event.newLevel());
                repository.save(summary);
            });
    }
}

@ApplicationScoped
public class SalaryStatisticsProjector {
    
    private final SalaryStatisticsRepository repository;
    
    @EventHandler
    public void on(EmployeeHiredEvent event) {
        // Update department statistics
        repository.incrementEmployeeCount(event.departmentId());
        repository.recalculateStatistics(event.departmentId());
    }
    
    @EventHandler
    public void on(SalaryUpdatedEvent event) {
        // Recalculate aggregates
        repository.recalculateStatistics(event.departmentId());
    }
}
```

---

## 🏗️ CQRS Architecture in HR Analytics

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                        HR ANALYTICS CQRS FLOW                                │
├─────────────────────────────────────────────────────────────────────────────┤
│                                                                              │
│  API LAYER                                                                   │
│  ┌──────────────────────────────────────────────────────────────────────┐  │
│  │  POST /api/v1/employees           │  GET /api/v1/employees/{id}      │  │
│  │  PUT /api/v1/employees/{id}/salary│  GET /api/v1/employees           │  │
│  │  POST /api/v1/employees/{id}/promote│ GET /api/v1/salaries/stats     │  │
│  └──────────────────────────────────────────────────────────────────────┘  │
│                    │                                │                        │
│                    │ Commands                       │ Queries                │
│                    ▼                                ▼                        │
│  ┌─────────────────────────────┐  ┌─────────────────────────────┐          │
│  │     COMMAND BUS             │  │     QUERY BUS               │          │
│  └─────────────────────────────┘  └─────────────────────────────┘          │
│                    │                                │                        │
│                    ▼                                ▼                        │
│  ┌─────────────────────────────┐  ┌─────────────────────────────┐          │
│  │   COMMAND HANDLERS          │  │   QUERY HANDLERS            │          │
│  │                             │  │                             │          │
│  │  • HireEmployeeHandler      │  │  • GetEmployeeByIdHandler   │          │
│  │  • UpdateSalaryHandler      │  │  • SearchEmployeesHandler   │          │
│  │  • PromoteEmployeeHandler   │  │  • GetSalaryStatsHandler    │          │
│  └─────────────────────────────┘  └─────────────────────────────┘          │
│                    │                                │                        │
│                    ▼                                │                        │
│  ┌─────────────────────────────┐                  │                        │
│  │      WRITE MODEL            │                  │                        │
│  │                             │                  │                        │
│  │   Employee Aggregate        │                  │                        │
│  │   (Validates, emits events) │                  │                        │
│  └─────────────────────────────┘                  │                        │
│                    │                                │                        │
│                    ▼                                │                        │
│  ┌─────────────────────────────┐                  │                        │
│  │      EVENT STORE            │                  │                        │
│  │        (MongoDB)            │                  │                        │
│  └─────────────────────────────┘                  │                        │
│                    │                                │                        │
│                    │ Events                         │                        │
│                    ▼                                │                        │
│  ┌─────────────────────────────┐                  │                        │
│  │      PROJECTORS             │                  │                        │
│  │                             │                  │                        │
│  │  • EmployeeSummaryProjector │                  │                        │
│  │  • SalaryStatsProjector     │                  │                        │
│  │  • SearchIndexProjector     │                  │                        │
│  └─────────────────────────────┘                  │                        │
│                    │                                │                        │
│                    ▼                                ▼                        │
│  ┌──────────────────────────────────────────────────────────────────────┐  │
│  │                         READ MODELS                                   │  │
│  │                                                                       │  │
│  │  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐               │  │
│  │  │ PostgreSQL   │  │ PostgreSQL   │  │    Redis     │               │  │
│  │  │ employee_    │  │ salary_      │  │   Cache      │               │  │
│  │  │ summary      │  │ statistics   │  │              │               │  │
│  │  └──────────────┘  └──────────────┘  └──────────────┘               │  │
│  └──────────────────────────────────────────────────────────────────────┘  │
│                                                                              │
└─────────────────────────────────────────────────────────────────────────────┘
```

---

## 📊 When to Use CQRS

### Good Candidates

| Scenario | Why CQRS Helps |
|----------|----------------|
| **High read/write ratio** | Scale reads independently |
| **Complex queries** | Denormalize for performance |
| **Different models needed** | Read model ≠ Write model |
| **Event Sourcing** | Natural fit with ES |
| **Team separation** | Different teams for read/write |

### When to Avoid

| Scenario | Why Avoid |
|----------|-----------|
| **Simple CRUD** | Overkill for basic operations |
| **Small teams** | Complexity overhead |
| **Similar read/write** | No benefit from separation |
| **Tight consistency** | Eventual consistency challenges |

---

## ⚖️ Consistency Models

### Strong Consistency (Write Model)

```java
// Commands are strongly consistent
@Transactional
public void handle(UpdateSalaryCommand command) {
    Employee employee = repository.findById(command.employeeId());
    employee.updateSalary(command.newSalary());  // Immediate validation
    repository.save(employee);  // Immediate persistence
}
```

### Eventual Consistency (Read Model)

```java
// Read models are eventually consistent
@EventHandler
public void on(SalaryUpdatedEvent event) {
    // This might happen milliseconds later
    // Read model might be slightly stale
    readRepository.updateSalary(event.employeeId(), event.newSalary());
}
```

```
┌─────────────────────────────────────────────────────────────────┐
│                    CONSISTENCY TIMELINE                          │
├─────────────────────────────────────────────────────────────────┤
│                                                                  │
│  Time ──────────────────────────────────────────────────────▶   │
│                                                                  │
│  Command: UpdateSalary                                          │
│  ──────┬────────────────────────────────────────────────────    │
│        │                                                         │
│        ▼                                                         │
│  Write Model Updated: ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━   │
│                                                                  │
│        │                                                         │
│        │ Async                                                   │
│        ▼                                                         │
│  Event Published:     ╭──────────────────────────────────────   │
│                       │                                         │
│        │              ▼                                         │
│  Read Model Updated:  ╰─────────────────────────────────────    │
│                                                                  │
│        └─────── Latency (usually milliseconds) ───────┘         │
│                                                                  │
└─────────────────────────────────────────────────────────────────┘
```

---

## 🧪 Testing CQRS

### Command Side Tests

```java
@Nested
@DisplayName("UpdateSalary Command")
class UpdateSalaryCommandTests {
    
    @Test
    @DisplayName("should update salary when valid command")
    void shouldUpdateSalaryWhenValidCommand() {
        // Given
        Employee employee = EmployeeTestFixtures.juniorEmployee();
        when(employeeRepository.findById(employee.getId())).thenReturn(Optional.of(employee));
        
        UpdateSalaryCommand command = new UpdateSalaryCommand(
            employee.getId(),
            Salary.of(60000, Currency.USD)
        );
        
        // When
        commandHandler.handle(command);
        
        // Then
        verify(employeeRepository).save(argThat(e -> 
            e.getSalary().equals(Salary.of(60000, Currency.USD))
        ));
    }
    
    @Test
    @DisplayName("should reject salary decrease")
    void shouldRejectSalaryDecrease() {
        // Given
        Employee employee = EmployeeTestFixtures.seniorEmployee();
        when(employeeRepository.findById(employee.getId())).thenReturn(Optional.of(employee));
        
        UpdateSalaryCommand command = new UpdateSalaryCommand(
            employee.getId(),
            Salary.of(10000, Currency.USD)  // Lower than current
        );
        
        // When/Then
        assertThrows(SalaryDecreaseNotAllowedException.class, 
            () -> commandHandler.handle(command));
    }
}
```

### Query Side Tests

```java
@Nested
@DisplayName("GetEmployeeById Query")
class GetEmployeeByIdQueryTests {
    
    @Test
    @DisplayName("should return employee summary")
    void shouldReturnEmployeeSummary() {
        // Given
        EmployeeId employeeId = EmployeeId.generate();
        EmployeeSummary expected = EmployeeSummaryTestFixtures.johnDoe();
        
        when(readRepository.findSummaryById(employeeId))
            .thenReturn(Optional.of(expected));
        
        GetEmployeeByIdQuery query = new GetEmployeeByIdQuery(employeeId);
        
        // When
        EmployeeSummary result = queryHandler.handle(query);
        
        // Then
        assertThat(result).isEqualTo(expected);
    }
}
```

---

## 📚 Best Practices

### Commands

1. ✅ Use imperative naming (HireEmployee, not EmployeeHire)
2. ✅ Validate in command handler
3. ✅ Return success/failure only
4. ✅ Make commands immutable

### Queries

1. ✅ Use question naming (GetEmployee, FindByDepartment)
2. ✅ Return DTOs, never entities
3. ✅ Never modify state
4. ✅ Optimize for read patterns

### Projections

1. ✅ Make projections idempotent
2. ✅ Handle out-of-order events
3. ✅ Support replay for rebuilding
4. ✅ Use transactions appropriately

---

## 🔗 Next Steps

| Topic | Link |
|-------|------|
| Event Sourcing | [Event Sourcing →](./event-sourcing.md) |
| Hexagonal Architecture | [Hexagonal Architecture →](./hexagonal-architecture.md) |
| Implementation | [Module 02 →](../implementation/module-02-employee-processing.md) |

---

<p align="center">
  <strong>CQRS mastered! Now explore Event Sourcing → 🔄</strong>
</p>
