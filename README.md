# 🏢 HR Analytics Backend Playground

> Enterprise-grade Java backend for HR Analytics using **DDD, CQRS, Event Sourcing** and **Hexagonal Architecture** — without Spring!

[![Java 21](https://img.shields.io/badge/Java-21-orange.svg)](https://openjdk.org/projects/jdk/21/)
[![Jakarta EE](https://img.shields.io/badge/Jakarta%20EE-10-blue.svg)](https://jakarta.ee/)
[![Gradle](https://img.shields.io/badge/Gradle-8.5-green.svg)](https://gradle.org/)
[![License](https://img.shields.io/badge/License-Unlicense-blue.svg)](LICENSE)

---

## 📖 About This Project

This is a **learning playground** for building enterprise-grade backend systems using modern architectural patterns and cutting-edge Java technologies. We process **250,000+ employee records** with salary data to demonstrate real-world scenarios.

### What Makes This Special?

- 🚫 **No Spring Framework** — Pure Jakarta EE implementation
- ⚡ **Java 21** — Leveraging Virtual Threads (Project Loom)
- 🏗️ **Hexagonal Architecture** — Clean separation of concerns
- 📊 **Event Sourcing** — Complete audit trail of all changes
- 🔄 **CQRS** — Optimized read and write paths
- ☁️ **LocalStack** — AWS cloud services emulation

---

## 🏛️ Architecture Overview

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                           HR Analytics Platform                              │
├─────────────────────────────────────────────────────────────────────────────┤
│                                                                              │
│  ┌──────────────────┐  ┌──────────────────┐  ┌──────────────────┐          │
│  │ employee-        │  │ salary-          │  │ career-          │          │
│  │ processing       │  │ analytics        │  │ replay           │          │
│  │                  │  │                  │  │                  │          │
│  │ • CQRS/ES Core   │  │ • Projections    │  │ • Event Replay   │          │
│  │ • Aggregates     │  │ • Aggregations   │  │ • Timeline View  │          │
│  │ • Commands       │  │ • Reports        │  │ • History        │          │
│  └────────┬─────────┘  └────────┬─────────┘  └────────┬─────────┘          │
│           │                     │                     │                     │
│           └─────────────────────┼─────────────────────┘                     │
│                                 │                                           │
│                    ┌────────────▼────────────┐                              │
│                    │     Event Bus           │                              │
│                    │   (AWS SQS/SNS)         │                              │
│                    └────────────┬────────────┘                              │
│                                 │                                           │
├─────────────────────────────────┼───────────────────────────────────────────┤
│                         INFRASTRUCTURE                                       │
│                                 │                                           │
│  ┌──────────────┐  ┌───────────▼───────────┐  ┌──────────────┐             │
│  │   MongoDB    │  │      PostgreSQL       │  │    Redis     │             │
│  │ Event Store  │  │     Read Models       │  │    Cache     │             │
│  └──────────────┘  └───────────────────────┘  └──────────────┘             │
│                                                                              │
│                    ┌────────────────────────┐                               │
│                    │      LocalStack        │                               │
│                    │  SQS • SNS • S3 • Lambda│                               │
│                    └────────────────────────┘                               │
└─────────────────────────────────────────────────────────────────────────────┘
```

### Key Architectural Patterns

| Pattern | Purpose | Implementation |
|---------|---------|----------------|
| **DDD** | Model complex business domains | Aggregates, Entities, Value Objects |
| **CQRS** | Separate read/write models | Command Handlers, Query Services |
| **Event Sourcing** | Store state as events | MongoDB Event Store |
| **Hexagonal** | Isolate core from infrastructure | Ports & Adapters |

---

## 🔧 Technology Stack

### Core Technologies

| Technology | Version | Purpose |
|------------|---------|---------|
| **Java** | 21 LTS | Runtime with Virtual Threads |
| **Jakarta EE** | 10 | Enterprise specifications |
| **Gradle** | 8.5+ | Build tool (multi-module) |

### Jakarta EE Specifications Used

- **Jakarta CDI** (Contexts and Dependency Injection) - DI container
- **Jakarta JAX-RS** - REST APIs
- **Jakarta JSON-B** - JSON serialization
- **Jakarta Validation** - Bean validation
- **Jakarta Transactions** - Transaction management

### Data Stores

| Store | Purpose | Why? |
|-------|---------|------|
| **MongoDB** | Event Store | Document-based, perfect for event storage |
| **PostgreSQL** | Read Models | ACID compliance, complex queries |
| **Redis** | Cache | High-performance caching layer |

### Cloud Services (LocalStack)

| Service | Purpose |
|---------|---------|
| **SQS** | Command/Event queues |
| **SNS** | Event notifications |
| **S3** | File storage (CSV imports) |
| **Lambda** | Event processors |

### Infrastructure

| Tool | Purpose |
|------|---------|
| **Docker Compose** | Local orchestration |
| **Terraform** | Infrastructure as Code |
| **LocalStack** | AWS emulation |

### Testing

| Tool | Purpose |
|------|---------|
| **JUnit 5** | Test framework |
| **TestContainers** | Integration testing |
| **Mockito** | Mocking framework |
| **ArchUnit** | Architecture tests |

---

## ⚡ Prerequisites

Before starting, ensure you have the following installed:

### Required Software

```bash
# Java 21 (LTS)
java --version
# Expected: openjdk 21.x.x

# Docker & Docker Compose
docker --version
docker compose version
# Expected: Docker version 24.x+

# Gradle (or use wrapper)
gradle --version
# Expected: Gradle 8.5+

# Terraform
terraform --version
# Expected: Terraform v1.6+
```

### Optional but Recommended

```bash
# MongoDB Shell (for debugging)
mongosh --version

# PostgreSQL Client
psql --version

# Redis CLI
redis-cli --version
```

### System Requirements

- **RAM**: Minimum 8GB (16GB recommended)
- **Disk**: 10GB free space
- **CPU**: 4+ cores recommended

---

## 🚀 Quick Start

### 1. Clone the Repository

```bash
git clone <repository-url>
cd LocalStack-Playground
```

### 2. Start Infrastructure Services

```bash
# Start all services (MongoDB, PostgreSQL, Redis, LocalStack)
docker compose up -d

# Verify services are running
docker compose ps
```

Expected output:
```
NAME                    STATUS    PORTS
localstack              running   4566->4566
mongodb                 running   27017->27017
postgresql              running   5432->5432
redis                   running   6379->6379
```

### 3. Initialize Terraform (AWS Resources)

```bash
# Navigate to Terraform directory
cd terraform

# Initialize Terraform
terraform init

# Plan infrastructure
terraform plan

# Apply configuration (creates SQS, SNS, S3 in LocalStack)
terraform apply -auto-approve

# Return to root
cd ..
```

### 4. Build the Project

```bash
# Build all modules
./gradlew build

# Or without tests (faster)
./gradlew build -x test

# Clean build
./gradlew clean build
```

### 5. Run Tests

```bash
# Run all tests
./gradlew test

# Run specific module tests
./gradlew :employee-processing:test

# Run integration tests only
./gradlew integrationTest

# Run with TestContainers (requires Docker)
./gradlew test -Dtestcontainers.enabled=true
```

### 6. Load Dataset

```bash
# Load the 250k employee records
./gradlew :employee-processing:loadDataset

# Or via API after starting the application
curl -X POST http://localhost:8080/api/v1/employees/import \
  -H "Content-Type: multipart/form-data" \
  -F "file=@job_salary_prediction_dataset.csv"
```

### 7. Run Applications

```bash
# Start all applications
./gradlew run

# Or start individual modules
./gradlew :employee-processing:run    # Port 8080
./gradlew :salary-analytics:run       # Port 8081
./gradlew :career-replay:run          # Port 8082
```

### 8. Verify Everything Works

```bash
# Health checks
curl http://localhost:8080/health
curl http://localhost:8081/health
curl http://localhost:8082/health

# LocalStack health
curl http://localhost:4566/_localstack/health
```

---

## 📁 Project Structure

```
LocalStack-Playground/
├── 📄 README.md                          # This file
├── 📄 LICENSE                            # Unlicense
├── 📄 gradle.properties                  # Gradle configuration
├── 📄 settings.gradle                    # Multi-module settings
├── 📄 build.gradle                       # Root build config
│
├── 📁 buildSrc/                          # Custom Gradle plugins
│   └── src/main/kotlin/
│       └── conventions/
│           ├── java-conventions.gradle.kts
│           └── testing-conventions.gradle.kts
│
├── 📁 employee-processing/               # Module 1: Core Domain
│   ├── build.gradle
│   └── src/
│       ├── main/java/
│       │   └── com/hr/analytics/employee/
│       │       ├── domain/               # Domain layer
│       │       │   ├── model/            # Aggregates, Entities, VOs
│       │       │   ├── event/            # Domain events
│       │       │   ├── command/          # Commands
│       │       │   └── service/          # Domain services
│       │       ├── application/          # Application layer
│       │       │   ├── handler/          # Command/Query handlers
│       │       │   ├── service/          # Application services
│       │       │   └── port/             # Ports (interfaces)
│       │       └── infrastructure/       # Infrastructure layer
│       │           ├── persistence/      # MongoDB adapters
│       │           ├── messaging/        # SQS/SNS adapters
│       │           └── rest/             # JAX-RS resources
│       └── test/java/
│           ├── unit/
│           └── integration/
│
├── 📁 salary-analytics/                  # Module 2: Analytics
│   ├── build.gradle
│   └── src/main/java/com/hr/analytics/salary/
│       ├── projection/                   # Read model projections
│       ├── aggregator/                   # Data aggregations
│       └── reporter/                     # Report generation
│
├── 📁 career-replay/                     # Module 3: Event Replay
│   ├── build.gradle
│   └── src/main/java/com/hr/analytics/career/
│       ├── replay/                       # Event replay engine
│       ├── timeline/                     # Timeline builder
│       └── history/                      # History queries
│
├── 📁 terraform/                         # Infrastructure as Code
│   ├── main.tf
│   ├── variables.tf
│   ├── outputs.tf
│   └── modules/
│       ├── sqs/
│       ├── sns/
│       └── s3/
│
├── 📁 docker/                            # Docker configurations
│   ├── docker-compose.yml
│   ├── docker-compose.override.yml
│   └── init-scripts/
│       ├── mongodb-init.js
│       └── postgresql-init.sql
│
├── 📁 learn/                             # Learning documentation
│   ├── README.md
│   ├── architecture/
│   ├── technologies/
│   ├── implementation/
│   ├── best-practices/
│   └── exercises/
│
├── 📁 scripts/                           # Utility scripts
│   ├── load-dataset.sh
│   ├── reset-environment.sh
│   └── localstack-setup.sh
│
└── 📄 job_salary_prediction_dataset.csv  # 250k employee records
```

---

## 📦 Modules

### 1️⃣ employee-processing (Core Module)

**Purpose**: Core domain logic with full CQRS/ES implementation

**Features**:
- Employee aggregate root
- Command handling (HireEmployee, UpdateSalary, PromoteEmployee)
- Event sourcing (all state changes as events)
- Event store persistence (MongoDB)
- REST API endpoints

**Key Concepts**:
```
Command → CommandHandler → Aggregate → Events → EventStore
                                     ↓
                              EventPublisher (SQS/SNS)
```

---

### 2️⃣ salary-analytics (Analytics Module)

**Purpose**: Event-driven analytics and projections

**Features**:
- Real-time projections from events
- Salary statistics and trends
- Department analytics
- Performance reports

**Event Handlers**:
- `EmployeeHiredEventHandler` → Update headcount projection
- `SalaryUpdatedEventHandler` → Update salary statistics
- `EmployeePromotedEventHandler` → Update career metrics

---

### 3️⃣ career-replay (Timeline Module)

**Purpose**: Event replay and historical queries

**Features**:
- Rebuild state from events
- Point-in-time queries
- Employee career timeline
- Event replay for debugging

**Use Cases**:
- "What was this employee's salary 6 months ago?"
- "Show all changes to this employee"
- "Rebuild read model from events"

---

## 🔄 Development Workflow

### Daily Development

```bash
# 1. Start infrastructure
docker compose up -d

# 2. Make code changes

# 3. Run tests
./gradlew test

# 4. Run application
./gradlew :employee-processing:run
```

### Testing Strategy

```bash
# Unit tests (fast, no external dependencies)
./gradlew test --tests "*UnitTest"

# Integration tests (TestContainers)
./gradlew integrationTest

# Architecture tests (ArchUnit)
./gradlew archTest

# All tests with coverage
./gradlew test jacocoTestReport
```

### Code Quality

```bash
# Checkstyle
./gradlew checkstyleMain

# SpotBugs
./gradlew spotbugsMain

# All quality gates
./gradlew check
```

### Database Migrations

```bash
# Apply PostgreSQL migrations
./gradlew :employee-processing:flywayMigrate

# MongoDB migrations (custom scripts)
./scripts/mongodb-migrate.sh
```

---

## 🎓 Learning Outcomes

After completing this project, you will understand:

### Architecture & Design
- ✅ How to implement DDD in Java
- ✅ CQRS pattern with separate read/write models
- ✅ Event Sourcing with complete audit trail
- ✅ Hexagonal Architecture with ports & adapters
- ✅ Bounded Contexts and Context Mapping

### Java & Jakarta EE
- ✅ Java 21 features (Virtual Threads, Pattern Matching)
- ✅ Jakarta EE without Spring Framework
- ✅ CDI dependency injection
- ✅ JAX-RS REST APIs
- ✅ JSON-B serialization

### Infrastructure
- ✅ Docker Compose orchestration
- ✅ Terraform Infrastructure as Code
- ✅ LocalStack AWS emulation
- ✅ MongoDB as Event Store
- ✅ PostgreSQL for CQRS read models
- ✅ Redis caching strategies

### Testing
- ✅ TestContainers for integration testing
- ✅ Architecture testing with ArchUnit
- ✅ Event-sourced aggregate testing
- ✅ Test data management

---

## 📚 Resources

### Official Documentation

| Resource | Link |
|----------|------|
| Jakarta EE Tutorial | https://eclipse-ee4j.github.io/jakartaee-tutorial/ |
| Java 21 Documentation | https://openjdk.org/projects/jdk/21/ |
| MongoDB Manual | https://www.mongodb.com/docs/manual/ |
| PostgreSQL Docs | https://www.postgresql.org/docs/ |
| Terraform Docs | https://developer.hashicorp.com/terraform/docs |
| LocalStack Docs | https://docs.localstack.cloud/ |

### Books & Articles

| Resource | Author | Topic |
|----------|--------|-------|
| Domain-Driven Design | Eric Evans | DDD Fundamentals |
| Implementing DDD | Vaughn Vernon | Practical DDD |
| Building Event-Sourced Systems | Liju Joseph | Event Sourcing |
| CQRS Pattern | Martin Fowler | CQRS |

### Learning Materials

See the [`learn/`](./learn/) directory for comprehensive guides on:
- Architecture patterns
- Technology deep-dives
- Implementation guides
- Best practices
- Hands-on exercises

---

## 🤝 Contributing

This is a learning project! Contributions are welcome:

1. Fork the repository
2. Create a feature branch (`git checkout -b feature/amazing-feature`)
3. Commit your changes (`git commit -m 'Add amazing feature'`)
4. Push to the branch (`git push origin feature/amazing-feature`)
5. Open a Pull Request

---

## 📝 License

This project is released into the public domain under the Unlicense - see the [LICENSE](LICENSE) file for details.

---

## 🙏 Acknowledgments

- The DDD/CQRS/ES community for patterns and best practices
- LocalStack team for excellent AWS emulation
- Jakarta EE community for enterprise Java standards

---

<p align="center">
  <strong>Happy Learning! 🚀</strong>
</p>

<p align="center">
  Built with ☕ and ❤️ for the Java community
</p>
