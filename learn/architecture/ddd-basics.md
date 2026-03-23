# 🎯 Domain-Driven Design (DDD) Basics

> Modeling complex business domains with precision and clarity.

---

## 🤔 What is Domain-Driven Design?

Domain-Driven Design is an approach to software development that:

1. **Focuses on the core domain** and domain logic
2. **Bases complex designs on a model** of the domain
3. **Collaborates with domain experts** to improve the model
4. **Uses a shared language** (Ubiquitous Language) across the team

### Why DDD?

```
┌─────────────────────────────────────────────────────────────────┐
│                 WITHOUT DDD                                      │
├─────────────────────────────────────────────────────────────────┤
│                                                                  │
│  Developer: "I need to update the employee table"               │
│  Business:  "We need to promote John to Senior level"           │
│                                                                  │
│  ❌ Different languages → Miscommunication                       │
│  ❌ Anemic domain model → Business logic scattered               │
│  ❌ Database-driven design → Hard to change                      │
│                                                                  │
└─────────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────────┐
│                 WITH DDD                                         │
├─────────────────────────────────────────────────────────────────┤
│                                                                  │
│  Developer: "I'll execute the PromoteEmployee command"          │
│  Business:  "We need to promote John to Senior level"           │
│                                                                  │
│  ✅ Same language → Clear communication                          │
│  ✅ Rich domain model → Logic encapsulated                       │
│  ✅ Domain-driven → Flexible and maintainable                    │
│                                                                  │
└─────────────────────────────────────────────────────────────────┘
```

---

## 📚 Core Concepts

### 1. Ubiquitous Language

A shared language used by everyone on the project:

| Business Term | Code Term | Description |
|---------------|-----------|-------------|
| Employee | `Employee` | A person working in the company |
| Promote | `promote()` | Move employee to higher level |
| Salary Raise | `updateSalary()` | Change employee's compensation |
| Hire | `hire()` | Add new employee to company |

**Example in HR Domain:**

```java
// ❌ BAD: Technical language
public void updateEmployeeTable(Long id, BigDecimal newSalary) {
    // SQL: UPDATE employees SET salary = ? WHERE id = ?
}

// ✅ GOOD: Ubiquitous language
public class Employee {
    public void updateSalary(Salary newSalary, PromotionReason reason) {
        // Business logic speaks the domain language
        if (!canReceiveSalaryUpdate()) {
            throw new SalaryUpdateNotAllowedException(
                "Employee cannot receive salary update within 6 months"
            );
        }
        // Record the domain event
        registerEvent(new SalaryUpdatedEvent(
            this.id, 
            this.salary, 
            newSalary, 
            reason
        ));
        this.salary = newSalary;
    }
}
```

---

### 2. Bounded Contexts

A **Bounded Context** is a boundary within which a particular model is defined and applicable.

```
┌─────────────────────────────────────────────────────────────────┐
│                    HR ANALYTICS BOUNDED CONTEXTS                 │
├─────────────────────────────────────────────────────────────────┤
│                                                                  │
│  ┌─────────────────────────┐  ┌─────────────────────────┐      │
│  │  EMPLOYEE PROCESSING    │  │  SALARY ANALYTICS       │      │
│  │                         │  │                         │      │
│  │  Employee:              │  │  EmployeeSummary:       │      │
│  │  - id: EmployeeId       │  │  - id: String           │
│  │  - name: FullName       │  │  - name: String         │
│  │  - salary: Salary       │  │  - avgSalary: Double    │
│  │  - level: Level         │  │  - percentiles: Map     │
│  │  - history: Event[]     │  │                         │
│  │                         │  │  Same concept,          │
│  │  Rich domain model      │  │  different model!       │
│  │  with full behavior     │  │  Optimized for queries  │
│  └─────────────────────────┘  └─────────────────────────┘      │
│                                                                  │
│  Context Map:                                                    │
│  ┌─────────────────────────────────────────────────────────┐   │
│  │  Employee Processing ────[Events]───▶ Salary Analytics   │   │
│  │                                                          │   │
│  │  Relationship: Customer/Supplier                         │   │
│  │  (Processing provides events to Analytics)               │   │
│  └─────────────────────────────────────────────────────────┘   │
│                                                                  │
└─────────────────────────────────────────────────────────────────┘
```

**Why Different Models?**

- **Employee Processing** needs: Validation, invariants, business rules
- **Salary Analytics** needs: Fast queries, aggregations, statistics

---

### 3. Entities vs Value Objects

#### Entities

Have a unique identity that persists over time:

```java
// ENTITY: Has identity
public class Employee {
    private final EmployeeId id;        // Identity!
    private FullName name;              // Can change
    private Salary salary;              // Can change
    private Level level;                // Can change
    
    // Two employees with same data but different IDs are DIFFERENT
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Employee other)) return false;
        return id.equals(other.id);  // Only compare IDs
    }
}
```

#### Value Objects

No identity, defined by their attributes:

```java
// VALUE OBJECT: No identity, immutable
public final class Salary {
    private final BigDecimal amount;
    private final Currency currency;
    
    public Salary(BigDecimal amount, Currency currency) {
        if (amount.compareTo(BigDecimal.ZERO) < 0) {
            throw new InvalidSalaryException("Salary cannot be negative");
        }
        this.amount = amount;
        this.currency = currency;
    }
    
    // Two salaries with same amount and currency are EQUAL
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Salary other)) return false;
        return amount.equals(other.amount) && 
               currency.equals(other.currency);
    }
    
    // Value objects are immutable - return new instance
    public Salary increaseBy(Percentage percentage) {
        BigDecimal newAmount = amount.multiply(
            percentage.asDecimal().add(BigDecimal.ONE)
        );
        return new Salary(newAmount, currency);
    }
}
```

**When to Use What?**

| Use Entity When | Use Value Object When |
|-----------------|----------------------|
| Has unique identity | No identity needed |
| Lifecycle matters | Describes/Measures something |
| Mutable (carefully) | Immutable |
| Examples: Employee, Department | Examples: Salary, Address, DateRange |

---

### 4. Aggregates

An **Aggregate** is a cluster of associated objects that we treat as a unit for data changes.

```
┌─────────────────────────────────────────────────────────────────┐
│                     EMPLOYEE AGGREGATE                           │
├─────────────────────────────────────────────────────────────────┤
│                                                                  │
│  ┌─────────────────────────────────────────────────────────┐   │
│  │                    AGGREGATE ROOT                        │   │
│  │                                                          │   │
│  │    ┌─────────────────────────────────────────────────┐  │   │
│  │    │                  Employee                       │  │   │
│  │    │                                                 │  │   │
│  │    │  - id: EmployeeId                              │  │   │
│  │    │  - name: FullName                              │  │   │
│  │    │  - salary: Salary                              │  │   │
│  │    │  - level: Level                                │  │   │
│  │    │  - departmentId: DepartmentId                  │  │   │
│  │    │                                                 │  │   │
│  │    │  + promote(to: Level): void                    │  │   │
│  │    │  + updateSalary(newSalary: Salary): void       │  │   │
│  │    │  + assignDepartment(dept: DepartmentId): void  │  │   │
│  │    │                                                 │  │   │
│  │    │  ALL external access goes through here!        │  │   │
│  │    └─────────────────────────────────────────────────┘  │   │
│  │                         │                               │   │
│  │                         │ contains                      │   │
│  │                         ▼                               │   │
│  │    ┌─────────────────────────────────────────────────┐  │   │
│  │    │              SalaryHistory (Entity)             │  │   │
│  │    │                                                 │  │   │
│  │    │  - entries: List<SalaryHistoryEntry>           │  │   │
│  │    │                                                 │  │   │
│  │    │  + add(entry: SalaryHistoryEntry): void        │  │   │
│  │    │  + getLatest(): SalaryHistoryEntry             │  │   │
│  │    │  + getAt(date: LocalDate): Salary              │  │   │
│  │    └─────────────────────────────────────────────────┘  │   │
│  │                                                          │   │
│  │  BOUNDARY: All changes must go through Employee root    │   │
│  │                                                          │   │
│  └─────────────────────────────────────────────────────────┘   │
│                                                                  │
│  ┌─────────────────────────────────────────────────────────┐   │
│  │  INVARIANTS (Business Rules enforced by Aggregate)       │   │
│  │                                                          │   │
│  │  • Salary cannot decrease                               │   │
│  │  • Must wait 6 months between salary updates            │   │
│  │  • Promotion requires minimum experience                │   │
│  │  • All changes emit domain events                       │   │
│  └─────────────────────────────────────────────────────────┘   │
│                                                                  │
└─────────────────────────────────────────────────────────────────┘
```

**Aggregate Rules:**

1. **Root controls access** - External objects can only hold references to the root
2. **Consistency boundary** - Invariants are enforced within the aggregate
3. **Eventual consistency between aggregates** - Use domain events for cross-aggregate coordination

**Implementation:**

```java
public class Employee {  // Aggregate Root
    private final EmployeeId id;
    private FullName name;
    private Salary salary;
    private Level level;
    private final SalaryHistory salaryHistory;
    private final List<DomainEvent> pendingEvents = new ArrayList<>();
    
    // Factory method for creation
    public static Employee hire(
        EmployeeId id, 
        FullName name, 
        Salary initialSalary,
        Level level
    ) {
        Employee employee = new Employee(id, name, initialSalary, level);
        employee.registerEvent(new EmployeeHiredEvent(id, name, initialSalary, level));
        return employee;
    }
    
    // Business method - enforces invariants
    public void updateSalary(Salary newSalary) {
        // Invariant: Salary cannot decrease
        if (newSalary.isLessThan(this.salary)) {
            throw new SalaryDecreaseNotAllowedException(
                "Salary cannot be decreased from " + this.salary + " to " + newSalary
            );
        }
        
        // Invariant: Must wait 6 months between updates
        if (!salaryHistory.canUpdateNow()) {
            throw new SalaryUpdateTooSoonException(
                "Must wait " + salaryHistory.daysUntilNextUpdate() + " days"
            );
        }
        
        Salary oldSalary = this.salary;
        this.salary = newSalary;
        salaryHistory.add(new SalaryHistoryEntry(oldSalary, newSalary, LocalDate.now()));
        
        registerEvent(new SalaryUpdatedEvent(id, oldSalary, newSalary));
    }
    
    public void promote(Level newLevel) {
        // Invariant: Cannot skip levels
        if (!this.level.canPromoteTo(newLevel)) {
            throw new InvalidPromotionException(
                "Cannot promote from " + this.level + " to " + newLevel
            );
        }
        
        Level oldLevel = this.level;
        this.level = newLevel;
        
        registerEvent(new EmployeePromotedEvent(id, oldLevel, newLevel));
    }
    
    // Event registration
    private void registerEvent(DomainEvent event) {
        pendingEvents.add(event);
    }
    
    public List<DomainEvent> pullPendingEvents() {
        List<DomainEvent> events = new ArrayList<>(pendingEvents);
        pendingEvents.clear();
        return events;
    }
}
```

---

### 5. Domain Events

Something that happened in the domain that domain experts care about:

```java
// Base interface
public interface DomainEvent {
    EventId getId();
    Instant getOccurredAt();
    String getAggregateType();
    String getAggregateId();
    long getVersion();
}

// Concrete event
public record SalaryUpdatedEvent(
    EventId id,
    Instant occurredAt,
    EmployeeId employeeId,
    Salary oldSalary,
    Salary newSalary,
    long version
) implements DomainEvent {
    
    @Override
    public String getAggregateType() {
        return "Employee";
    }
    
    @Override
    public String getAggregateId() {
        return employeeId.value();
    }
}

// Event handler in another bounded context
@EventHandler
public class SalaryAnalyticsEventHandler {
    
    public void on(SalaryUpdatedEvent event) {
        // Update read model
        salaryProjection.updateEmployeeSalary(
            event.employeeId(),
            event.newSalary()
        );
        
        // Update statistics
        salaryStatistics.recalculate(
            event.employeeId().departmentId()
        );
    }
}
```

---

### 6. Repositories

Provide the illusion of an in-memory collection of aggregates:

```java
// Repository interface (in domain layer)
public interface EmployeeRepository {
    Optional<Employee> findById(EmployeeId id);
    void save(Employee employee);
    void delete(Employee employee);
    
    // Query methods (return full aggregates)
    List<Employee> findByDepartment(DepartmentId departmentId);
    List<Employee> findByLevel(Level level);
}

// Implementation (in infrastructure layer)
@ApplicationScoped
public class MongoEmployeeRepository implements EmployeeRepository {
    
    private final MongoCollection<Document> collection;
    private final EventStore eventStore;
    
    @Override
    public Optional<Employee> findById(EmployeeId id) {
        // Load all events for this aggregate
        List<DomainEvent> events = eventStore.getEvents(
            "Employee", 
            id.value()
        );
        
        if (events.isEmpty()) {
            return Optional.empty();
        }
        
        // Rebuild aggregate from events
        Employee employee = Employee.recreateFrom(id, events);
        return Optional.of(employee);
    }
    
    @Override
    public void save(Employee employee) {
        // Get new events
        List<DomainEvent> newEvents = employee.pullPendingEvents();
        
        // Append to event store
        eventStore.append(
            "Employee",
            employee.getId().value(),
            newEvents
        );
    }
}
```

---

### 7. Domain Services

Operations that don't naturally fit in an entity or value object:

```java
// Domain service for complex business rules
public interface SalaryCalculationService {
    Salary calculateMarketRate(Employee employee);
    Salary calculateRaise(Employee employee, PerformanceRating rating);
    boolean isWithinRange(Salary salary, Level level);
}

@DomainService
public class StandardSalaryCalculationService implements SalaryCalculationService {
    
    private final SalaryRangeRepository salaryRanges;
    
    @Override
    public Salary calculateRaise(Employee employee, PerformanceRating rating) {
        Salary baseSalary = employee.getSalary();
        Percentage raisePercentage = switch (rating) {
            case EXCEPTIONAL -> Percentage.of(15);
            case EXCEEDS_EXPECTATIONS -> Percentage.of(10);
            case MEETS_EXPECTATIONS -> Percentage.of(5);
            case NEEDS_IMPROVEMENT -> Percentage.of(0);
        };
        
        return baseSalary.increaseBy(raisePercentage);
    }
    
    @Override
    public boolean isWithinRange(Salary salary, Level level) {
        SalaryRange range = salaryRanges.findByLevel(level);
        return range.contains(salary);
    }
}
```

---

## 🏢 HR Domain Model Example

Let's model our HR domain using DDD:

```
┌─────────────────────────────────────────────────────────────────┐
│                     HR DOMAIN MODEL                              │
├─────────────────────────────────────────────────────────────────┤
│                                                                  │
│  AGGREGATES:                                                     │
│  ┌──────────────────────────────────────────────────────────┐   │
│  │  Employee (Root)                                          │   │
│  │  ├── SalaryHistory (Entity)                              │   │
│  │  └── PromotionRecord (Entity)                            │   │
│  └──────────────────────────────────────────────────────────┘   │
│                                                                  │
│  ┌──────────────────────────────────────────────────────────┐   │
│  │  Department (Root)                                        │   │
│  │  └── Budget (Value Object)                               │   │
│  └──────────────────────────────────────────────────────────┘   │
│                                                                  │
│  VALUE OBJECTS:                                                  │
│  ┌────────────────┐ ┌────────────────┐ ┌────────────────┐      │
│  │ EmployeeId     │ │ Salary         │ │ Level          │      │
│  │ - value: UUID  │ │ - amount       │ │ - JUNIOR       │      │
│  │                │ │ - currency     │ │ - MID          │      │
│  │                │ │                │ │ - SENIOR       │      │
│  │                │ │                │ │ - PRINCIPAL    │      │
│  └────────────────┘ └────────────────┘ └────────────────┘      │
│                                                                  │
│  ┌────────────────┐ ┌────────────────┐ ┌────────────────┐      │
│  │ FullName       │ │ DateRange      │ │ Percentage     │      │
│  │ - first        │ │ - start        │ │ - value        │      │
│  │ - last         │ │ - end          │ │                │      │
│  └────────────────┘ └────────────────┘ └────────────────┘      │
│                                                                  │
│  DOMAIN EVENTS:                                                  │
│  ┌────────────────────────────────────────────────────────┐    │
│  │  • EmployeeHiredEvent                                  │    │
│  │  • EmployeeTerminatedEvent                             │    │
│  │  • SalaryUpdatedEvent                                  │    │
│  │  • EmployeePromotedEvent                               │    │
│  │  • DepartmentChangedEvent                              │    │
│  └────────────────────────────────────────────────────────┘    │
│                                                                  │
│  REPOSITORIES:                                                   │
│  ┌────────────────────────────────────────────────────────┐    │
│  │  • EmployeeRepository                                  │    │
│  │  • DepartmentRepository                                │    │
│  └────────────────────────────────────────────────────────┘    │
│                                                                  │
│  DOMAIN SERVICES:                                                │
│  ┌────────────────────────────────────────────────────────┐    │
│  │  • SalaryCalculationService                            │    │
│  │  • PromotionEligibilityService                         │    │
│  │  • OrgChartService                                     │    │
│  └────────────────────────────────────────────────────────┘    │
│                                                                  │
└─────────────────────────────────────────────────────────────────┘
```

---

## ✅ DDD Checklist

When applying DDD, ensure you have:

- [ ] **Ubiquitous Language** defined and documented
- [ ] **Bounded Contexts** identified and mapped
- [ ] **Aggregates** with clear boundaries
- [ ] **Entities** with proper identity
- [ ] **Value Objects** for concepts without identity
- [ ] **Domain Events** for important occurrences
- [ ] **Repositories** for persistence abstraction
- [ ] **Domain Services** for cross-aggregate logic

---

## 📚 Further Reading

| Resource | Type | Description |
|----------|------|-------------|
| Domain-Driven Design | Book | Eric Evans' classic |
| Implementing DDD | Book | Vaughn Vernon's practical guide |
| [DDD Quickly](https://www.infoq.com/minibooks/domain-driven-design-quickly/) | Free eBook | Quick introduction |

---

## 🔗 Next Steps

| Topic | Link |
|-------|------|
| CQRS Pattern | [CQRS Explained →](./cqrs-explained.md) |
| Hexagonal Architecture | [Hexagonal Architecture →](./hexagonal-architecture.md) |
| Event Sourcing | [Event Sourcing →](./event-sourcing.md) |

---

<p align="center">
  <strong>Now you understand DDD! Let's explore CQRS → 🚀</strong>
</p>
