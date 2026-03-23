# 📚 Learning Center

> Your comprehensive guide to mastering DDD, CQRS, Event Sourcing, and modern Java backend development.

---

## 🎯 Learning Objectives

This learning center is designed to take you from **concept to implementation** of enterprise-grade backend systems. By the end, you will be able to:

- Design complex domains using **Domain-Driven Design**
- Implement **CQRS** with separate read/write models
- Build **Event-Sourced** systems with complete audit trails
- Apply **Hexagonal Architecture** for maintainable code
- Use **Jakarta EE** without Spring Framework
- Deploy with **Terraform** and **LocalStack**

---

## 📖 Learning Path

### 🏗️ Phase 1: Architecture Fundamentals

Start here to understand the architectural patterns we use:

| Document | Description | Time |
|----------|-------------|------|
| [Architecture Overview](./architecture/README.md) | High-level overview of all patterns | 15 min |
| [DDD Basics](./architecture/ddd-basics.md) | Domain-Driven Design fundamentals | 45 min |
| [CQRS Explained](./architecture/cqrs-explained.md) | Command Query Responsibility Segregation | 30 min |
| [Event Sourcing](./architecture/event-sourcing.md) | Storing state as events | 40 min |
| [Hexagonal Architecture](./architecture/hexagonal-architecture.md) | Ports & Adapters pattern | 30 min |
| [Bounded Contexts](./architecture/bounded-contexts.md) | Context mapping & boundaries | 25 min |

**Total Phase 1**: ~3 hours

---

### 🔧 Phase 2: Technology Stack

Understand the technologies we use:

| Document | Description | Time |
|----------|-------------|------|
| [Technology Overview](./technologies/README.md) | Complete stack overview | 15 min |
| [Jakarta EE](./technologies/jakarta-ee.md) | Enterprise Java without Spring | 45 min |
| [LocalStack](./technologies/localstack.md) | AWS cloud emulation | 30 min |
| [Terraform](./technologies/terraform.md) | Infrastructure as Code | 35 min |
| [MongoDB Event Store](./technologies/mongodb-event-store.md) | Event storage patterns | 40 min |
| [PostgreSQL Read Models](./technologies/postgresql-read-models.md) | CQRS read side | 30 min |
| [Redis Cache](./technologies/redis-cache.md) | Caching strategies | 25 min |

**Total Phase 2**: ~3.5 hours

---

### 💻 Phase 3: Implementation

Build the actual modules:

| Document | Description | Time |
|----------|-------------|------|
| [Implementation Guide](./implementation/README.md) | Overview of all modules | 15 min |
| [Module 01: Foundation](./implementation/module-01-foundation.md) | Project setup & configuration | 60 min |
| [Module 02: Employee Processing](./implementation/module-02-employee-processing.md) | Core CQRS/ES implementation | 120 min |
| [Module 03: Salary Analytics](./implementation/module-03-salary-analytics.md) | Event-driven projections | 90 min |
| [Module 04: Career Replay](./implementation/module-04-career-replay.md) | Event replay & timelines | 75 min |

**Total Phase 3**: ~6 hours

---

### ⭐ Phase 4: Best Practices

Master advanced techniques:

| Document | Description | Time |
|----------|-------------|------|
| [Testing Strategy](./best-practices/testing-strategy.md) | TestContainers & testing | 45 min |
| [Event Versioning](./best-practices/event-versioning.md) | Evolving event schemas | 30 min |
| [Saga Pattern](./best-practices/saga-pattern.md) | Distributed transactions | 40 min |
| [Error Handling](./best-practices/error-handling.md) | Resilient systems | 35 min |

**Total Phase 4**: ~2.5 hours

---

### 🎯 Phase 5: Exercises

Practice what you've learned:

| Exercise | Description | Difficulty |
|----------|-------------|------------|
| [Domain Modeling](./exercises/exercise-01-domain-modeling.md) | Model an HR domain | ⭐⭐ |
| [Event Storming](./exercises/exercise-02-event-storming.md) | Discover domain events | ⭐⭐ |
| [CQRS Implementation](./exercises/exercise-03-cqrs-implementation.md) | Build a CQRS module | ⭐⭐⭐ |

---

## 🗺️ Visual Learning Path

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                           LEARNING JOURNEY                                   │
└─────────────────────────────────────────────────────────────────────────────┘

    START
      │
      ▼
┌──────────────────┐     ┌──────────────────┐     ┌──────────────────┐
│   PHASE 1        │     │   PHASE 2        │     │   PHASE 3        │
│   Architecture   │────▶│   Technology     │────▶│   Implementation │
│   ~3 hours       │     │   ~3.5 hours     │     │   ~6 hours       │
└──────────────────┘     └──────────────────┘     └──────────────────┘
                                                          │
                                                          ▼
                          ┌──────────────────┐     ┌──────────────────┐
                          │   PHASE 5        │     │   PHASE 4        │
                          │   Exercises      │◀────│   Best Practices │
                          │   ~4 hours       │     │   ~2.5 hours     │
                          └──────────────────┘     └──────────────────┘
                                    │
                                    ▼
                              ┌──────────┐
                              │  MASTERY │
                              │   🎓     │
                              └──────────┘
```

---

## 📋 Prerequisites Checklist

Before starting, ensure you have:

- [ ] Java 21 installed
- [ ] Docker & Docker Compose running
- [ ] Basic understanding of Java
- [ ] Familiarity with REST APIs
- [ ] Git installed
- [ ] An IDE (IntelliJ IDEA recommended)

---

## 🎮 How to Use This Learning Center

### For Beginners

1. Start with **Phase 1: Architecture**
2. Read documents in order
3. Take notes and draw diagrams
4. Move to Phase 2 when comfortable

### For Experienced Developers

1. Skim **Phase 1** for review
2. Focus on **Phase 2** for Jakarta EE specifics
3. Jump to **Phase 3** for implementation details
4. Use **Phase 4** for reference

### For Quick Reference

- Use the search function in your IDE
- Jump directly to specific topics
- Copy code examples as needed

---

## 🔗 Quick Links

| Need | Go To |
|------|-------|
| Understand DDD | [DDD Basics](./architecture/ddd-basics.md) |
| Learn Jakarta EE | [Jakarta EE Guide](./technologies/jakarta-ee.md) |
| Start Building | [Module 01](./implementation/module-01-foundation.md) |
| Fix Tests | [Testing Strategy](./best-practices/testing-strategy.md) |
| Handle Event Changes | [Event Versioning](./best-practices/event-versioning.md) |

---

## 💡 Tips for Success

1. **Read the code alongside docs** - Clone the repo and explore
2. **Draw diagrams** - Visualize the architecture
3. **Write tests** - Testing reinforces understanding
4. **Experiment** - Modify code and see what happens
5. **Ask questions** - Open issues for clarifications

---

## 📊 Time Investment

| Level | Time Commitment | Outcome |
|-------|-----------------|---------|
| **Casual** | 2-3 hours/week | Basic understanding |
| **Regular** | 5-7 hours/week | Working knowledge |
| **Intensive** | 15-20 hours/week | Full mastery |

**Total Content**: ~19 hours of material

---

<p align="center">
  <strong>Ready to start? Head to <a href="./architecture/README.md">Architecture Overview</a>! 🚀</strong>
</p>
