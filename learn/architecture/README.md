# 🏗️ Architecture Overview

> Understanding the architectural patterns that power the HR Analytics platform.

---

## 🎯 Why These Patterns?

Enterprise applications face unique challenges:

| Challenge | Solution | Pattern |
|-----------|----------|---------|
| Complex business logic | Model the domain accurately | **DDD** |
| Read/write performance | Separate concerns | **CQRS** |
| Audit & history | Never lose data | **Event Sourcing** |
| Maintainability | Isolate from infrastructure | **Hexagonal** |
| Team autonomy | Clear boundaries | **Bounded Contexts** |

---

## 🏛️ The Big Picture

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                          ARCHITECTURE LAYERS                                 │
├─────────────────────────────────────────────────────────────────────────────┤
│                                                                              │
│    ┌─────────────────────────────────────────────────────────────────────┐  │
│    │                        PRESENTATION LAYER                            │  │
│    │                    (REST APIs, GraphQL, gRPC)                       │  │
│    └─────────────────────────────────────────────────────────────────────┘  │
│                                    │                                         │
│                                    ▼                                         │
│    ┌─────────────────────────────────────────────────────────────────────┐  │
│    │                       APPLICATION LAYER                              │  │
│    │           (Command Handlers, Query Handlers, Services)              │  │
│    │                                                                      │  │
│    │    ┌───────────────────┐         ┌───────────────────┐             │  │
│    │    │   Command Side    │         │    Query Side     │             │  │
│    │    │      (CQRS)       │         │      (CQRS)       │             │  │
│    │    └───────────────────┘         └───────────────────┘             │  │
│    └─────────────────────────────────────────────────────────────────────┘  │
│                                    │                                         │
│                                    ▼                                         │
│    ┌─────────────────────────────────────────────────────────────────────┐  │
│    │                          DOMAIN LAYER                                │  │
│    │              (Aggregates, Entities, Value Objects,                   │  │
│    │                    Domain Events, Domain Services)                   │  │
│    │                                                                      │  │
│    │                         ┌───────────────────┐                       │  │
│    │                         │ Event Sourcing   │                       │  │
│    │                         │   (State = Events)│                       │  │
│    │                         └───────────────────┘                       │  │
│    └─────────────────────────────────────────────────────────────────────┘  │
│                                    │                                         │
│                                    ▼                                         │
│    ┌─────────────────────────────────────────────────────────────────────┐  │
│    │                      INFRASTRUCTURE LAYER                            │  │
│    │         (Repositories, Event Store, Message Bus, Cache)              │  │
│    │                                                                      │  │
│    │  ┌──────────┐  ┌──────────┐  ┌──────────┐  ┌──────────┐           │  │
│    │  │ MongoDB  │  │PostgreSQL│  │  Redis   │  │LocalStack│           │  │
│    │  │(Events)  │  │ (Read)   │  │ (Cache)  │  │ (SQS/SNS)│           │  │
│    │  └──────────┘  └──────────┘  └──────────┘  └──────────┘           │  │
│    └─────────────────────────────────────────────────────────────────────┘  │
│                                                                              │
│                        ═════════════════════════════════                    │
│                              HEXAGONAL CORE                                  │
│                    (Protected by Ports & Adapters)                          │
│                                                                              │
└─────────────────────────────────────────────────────────────────────────────┘
```

---

## 📚 Pattern Overview

### 1. Domain-Driven Design (DDD)

**Focus**: Model the business domain accurately

**Key Concepts**:
- **Ubiquitous Language** - Shared vocabulary between developers and domain experts
- **Bounded Contexts** - Clear boundaries around domain models
- **Aggregates** - Consistency boundaries for entity clusters
- **Domain Events** - Things that happen in the domain

**Learn More**: [DDD Basics →](./ddd-basics.md)

---

### 2. CQRS (Command Query Responsibility Segregation)

**Focus**: Separate read and write operations

```
┌─────────────────────────────────────────────────────────────────┐
│                         CQRS FLOW                                │
├─────────────────────────────────────────────────────────────────┤
│                                                                  │
│    COMMAND (Write)              QUERY (Read)                    │
│         │                            │                          │
│         ▼                            ▼                          │
│    ┌─────────┐                  ┌─────────┐                     │
│    │ Command │                  │  Query  │                     │
│    │ Handler │                  │ Handler │                     │
│    └────┬────┘                  └────┬────┘                     │
│         │                            │                          │
│         ▼                            ▼                          │
│    ┌─────────┐                  ┌─────────┐                     │
│    │Aggregate│                  │   Read  │                     │
│    │ (Write) │                  │  Model  │                     │
│    └────┬────┘                  └────┬────┘                     │
│         │                            │                          │
│         │    ┌────────────────┐      │                          │
│         └───▶│  Event Store   │◀─────┘ (Projection)             │
│              │   (MongoDB)    │                                 │
│              └────────────────┘                                 │
│                     │                                           │
│                     ▼ (Events)                                  │
│              ┌────────────────┐                                 │
│              │  Read Model    │                                 │
│              │ (PostgreSQL)   │                                 │
│              └────────────────┘                                 │
│                                                                  │
└─────────────────────────────────────────────────────────────────┘
```

**Learn More**: [CQRS Explained →](./cqrs-explained.md)

---

### 3. Event Sourcing

**Focus**: Store all state changes as events

**Current State vs. Event Log**:
```
┌─────────────────────────────────────────────────────────────────┐
│                  TRADITIONAL APPROACH                            │
├─────────────────────────────────────────────────────────────────┤
│                                                                  │
│  Employee Table (Current State Only)                            │
│  ┌─────────┬────────┬────────┬────────┐                        │
│  │ ID      │ Name   │ Salary │ Level  │                        │
│  ├─────────┼────────┼────────┼────────┤                        │
│  │ EMP-001 │ Alice  │ 95000  │ Senior │  ← Only current state  │
│  └─────────┴────────┴────────┴────────┘                        │
│                                                                  │
│  ❌ History is lost!                                            │
│  ❌ Can't answer: "What was Alice's salary 6 months ago?"       │
│                                                                  │
└─────────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────────┐
│                  EVENT SOURCING APPROACH                         │
├─────────────────────────────────────────────────────────────────┤
│                                                                  │
│  Event Stream for Employee EMP-001                              │
│  ┌────────────────────────────────────────────────────────────┐│
│  │ 1. EmployeeHired     { name: "Alice", salary: 70000 }      ││
│  │ 2. SalaryUpdated     { oldSalary: 70000, newSalary: 80000 }││
│  │ 3. EmployeePromoted  { toLevel: "Senior" }                 ││
│  │ 4. SalaryUpdated     { oldSalary: 80000, newSalary: 95000 }││
│  └────────────────────────────────────────────────────────────┘│
│                                                                  │
│  ✅ Complete audit trail                                        │
│  ✅ Replay to any point in time                                 │
│  ✅ Debug friendly                                              │
│                                                                  │
└─────────────────────────────────────────────────────────────────┘
```

**Learn More**: [Event Sourcing →](./event-sourcing.md)

---

### 4. Hexagonal Architecture (Ports & Adapters)

**Focus**: Isolate the domain from external concerns

```
┌─────────────────────────────────────────────────────────────────┐
│                    HEXAGONAL ARCHITECTURE                        │
├─────────────────────────────────────────────────────────────────┤
│                                                                  │
│                    ┌─────────────────┐                          │
│                    │   REST API      │                          │
│                    │   (Adapter)     │                          │
│                    └────────┬────────┘                          │
│                             │                                    │
│                    ┌────────▼────────┐                          │
│     ┌──────────────┤   PRIMARY       ├──────────────┐          │
│     │              │   PORTS         │              │          │
│     │              │  (Interfaces)   │              │          │
│     │              └────────┬────────┘              │          │
│     │                       │                        │          │
│     │    ┌──────────────────┼──────────────────┐    │          │
│     │    │                  ▼                  │    │          │
│     │    │           ┌─────────────┐           │    │          │
│     │    │           │             │           │    │          │
│     │    │           │    DOMAIN   │           │    │          │
│     │    │           │    CORE     │           │    │          │
│     │    │           │             │           │    │          │
│     │    │           │  (Hexagon)  │           │    │          │
│     │    │           │             │           │    │          │
│     │    │           └─────────────┘           │    │          │
│     │    │                  │                  │    │          │
│     │    └──────────────────┼──────────────────┘    │          │
│     │                       │                        │          │
│     │              ┌────────▼────────┐              │          │
│     │              │  SECONDARY      │              │          │
│     │              │   PORTS         │              │          │
│     │              │ (Interfaces)    │              │          │
│     │              └────────┬────────┘              │          │
│     │                       │                        │          │
│     ▼                       ▼                        ▼          │
│ ┌───────────┐      ┌─────────────┐          ┌─────────────┐    │
│ │   Event   │      │  Repository │          │   Message   │    │
│ │   Store   │      │   Adapter   │          │    Bus      │    │
│ │  Adapter  │      │ (PostgreSQL)│          │   Adapter   │    │
│ │ (MongoDB) │      └─────────────┘          │   (SQS)     │    │
│ └───────────┘                               └─────────────┘    │
│                                                                  │
│    ADAPTERS (Infrastructure implementations)                    │
│                                                                  │
└─────────────────────────────────────────────────────────────────┘
```

**Learn More**: [Hexagonal Architecture →](./hexagonal-architecture.md)

---

### 5. Bounded Contexts

**Focus**: Define clear boundaries between domain models

```
┌─────────────────────────────────────────────────────────────────┐
│                     BOUNDED CONTEXTS                             │
├─────────────────────────────────────────────────────────────────┤
│                                                                  │
│  ┌───────────────────────┐      ┌───────────────────────┐      │
│  │   EMPLOYEE            │      │   SALARY              │      │
│  │   PROCESSING          │      │   ANALYTICS           │      │
│  │                       │      │                       │      │
│  │  • Employee Aggregate │      │  • Salary Projection  │      │
│  │  • Commands           │◄────►│  • Statistics         │      │
│  │  • Events             │      │  • Reports            │      │
│  │                       │      │                       │      │
│  │  Employee:            │      │  EmployeeSummary:     │      │
│  │  - id                 │      │  - id                 │      │
│  │  - name               │      │  - currentSalary      │      │
│  │  - salaryHistory[]    │      │  - departmentStats    │      │
│  │  - level              │      │                       │      │
│  └───────────────────────┘      └───────────────────────┘      │
│              │                              │                   │
│              │         Events               │                   │
│              └──────────────────────────────┘                   │
│                              │                                   │
│                              ▼                                   │
│                  ┌───────────────────────┐                      │
│                  │   CAREER REPLAY       │                      │
│                  │                       │                      │
│                  │  • Event Replay       │                      │
│                  │  • Timeline Builder   │                      │
│                  │  • History Queries    │                      │
│                  └───────────────────────┘                      │
│                                                                  │
└─────────────────────────────────────────────────────────────────┘
```

**Learn More**: [Bounded Contexts →](./bounded-contexts.md)

---

## 🔄 How Patterns Work Together

```
┌─────────────────────────────────────────────────────────────────┐
│              PATTERN INTERACTIONS                                │
├─────────────────────────────────────────────────────────────────┤
│                                                                  │
│  User Request: "Give Alice a 10% raise"                         │
│                                                                  │
│  ┌──────────────────────────────────────────────────────────┐   │
│  │ 1. HEXAGONAL: REST Adapter receives request               │   │
│  │    └─▶ Converts to UpdateSalaryCommand                    │   │
│  └──────────────────────────────────────────────────────────┘   │
│                           │                                      │
│                           ▼                                      │
│  ┌──────────────────────────────────────────────────────────┐   │
│  │ 2. CQRS: Command Handler processes command                │   │
│  │    └─▶ Loads Employee Aggregate                           │   │
│  └──────────────────────────────────────────────────────────┘   │
│                           │                                      │
│                           ▼                                      │
│  ┌──────────────────────────────────────────────────────────┐   │
│  │ 3. DDD: Aggregate validates business rules                │   │
│  │    └─▶ Emits SalaryUpdated event                          │   │
│  └──────────────────────────────────────────────────────────┘   │
│                           │                                      │
│                           ▼                                      │
│  ┌──────────────────────────────────────────────────────────┐   │
│  │ 4. EVENT SOURCING: Event stored in Event Store            │   │
│  │    └─▶ MongoDB appends to event stream                    │   │
│  └──────────────────────────────────────────────────────────┘   │
│                           │                                      │
│                           ▼                                      │
│  ┌──────────────────────────────────────────────────────────┐   │
│  │ 5. PROJECTION: Read model updated                         │   │
│  │    └─▶ PostgreSQL employee_summary table updated          │   │
│  └──────────────────────────────────────────────────────────┘   │
│                           │                                      │
│                           ▼                                      │
│  ┌──────────────────────────────────────────────────────────┐   │
│  │ 6. BOUNDED CONTEXT: Other contexts notified               │   │
│  │    └─▶ Salary Analytics receives event via SQS            │   │
│  └──────────────────────────────────────────────────────────┘   │
│                                                                  │
└─────────────────────────────────────────────────────────────────┘
```

---

## 📊 Pattern Selection Guide

| Scenario | Pattern | Why? |
|----------|---------|------|
| Complex business rules | **DDD** | Rich domain model captures complexity |
| High read/write ratio | **CQRS** | Optimize each path independently |
| Audit requirements | **Event Sourcing** | Complete history of all changes |
| Multiple integrations | **Hexagonal** | Easy to swap infrastructure |
| Multiple teams | **Bounded Contexts** | Clear ownership and boundaries |

---

## 🎯 Learning Order

We recommend learning in this order:

1. **DDD Basics** - Foundation for everything
2. **Hexagonal Architecture** - Structure your code
3. **CQRS** - Separate concerns
4. **Event Sourcing** - Persist events
5. **Bounded Contexts** - Define boundaries

---

## 📚 Next Steps

| Ready to dive deep? | |
|---------------------|--|
| Start with DDD | [DDD Basics →](./ddd-basics.md) |
| Understand CQRS | [CQRS Explained →](./cqrs-explained.md) |
| Learn Event Sourcing | [Event Sourcing →](./event-sourcing.md) |

---

<p align="center">
  <strong>Choose a pattern to explore in depth! 🏗️</strong>
</p>
