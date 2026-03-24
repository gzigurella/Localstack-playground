# Testing Strategy: HR Analytics Playground

## 1. Test Pyramid

### 1.1 Overview

```
        ┌──────────────┐
        │   E2E Tests  │ (10 tests, slow, 30s+)
        ├──────────────┤
        │Integration   │ (50 tests, medium, 5-10s)
        │   Tests      │
        ├──────────────┤
        │  Unit Tests  │ (150+ tests, fast, <1s)
        └──────────────┘
```

### 1.2 Test Distribution

| Level | Count | Speed | Purpose |
|-------|-------|-------|---------|
| Unit | 150+ | < 1s | Business logic, invariants |
| Integration | 50 | 5-10s | Database, messaging, cache |
| E2E | 10 | 30s+ | Full system flows |

---

## 2. Unit Tests

### 2.1 Domain Layer Testing

**What to test:**
- Aggregate invariants
- Value object validation
- Domain events emission
- Business rules

**Example: EmployeeTest**
```java
@Nested
@DisplayName("Salary Change")
class SalaryChange {
    
    @Test
    @DisplayName("Should throw when new salary is lower")
    void shouldThrowWhenNewSalaryIsLower() {
        Employee employee = EmployeeBuilder.anEmployee().build();
        
        assertThrows(InvalidSalaryException.class,
            () -> employee.changeSalary(Money.ofUSD(50000))
        );
    }
}
```

### 2.2 Application Layer Testing

**What to test:**
- Command handlers
- Query handlers
- Event handlers

**Example: CreateEmployeeHandlerTest**
```java
@ExtendWith(MockitoExtension.class)
class CreateEmployeeHandlerTest {
    
    @Mock EmployeeRepository repository;
    @Mock EventPublisher publisher;
    
    @Test
    void shouldCreateEmployee() {
        CreateEmployee command = new CreateEmployee(...);
        CreateEmployeeHandler handler = new CreateEmployeeHandler(repository, publisher);
        
        handler.handle(command);
        
        verify(repository).save(any(Employee.class));
        verify(publisher).publishAll(any());
    }
}
```

### 2.3 Test Data Builders

**EmployeeBuilder:**
```java
Employee employee = EmployeeBuilder.anEmployee()
    .withFirstName("Mario")
    .withLastName("Rossi")
    .withSalary(75000)
    .asSenior()
    .build();
```

**Complete Builder Implementation:**
```java
public class EmployeeBuilder {
    
    private EmployeeId id = EmployeeId.generate();
    private String firstName = "Mario";
    private String lastName = "Rossi";
    private String email = "mario.rossi@example.com";
    private Money salary = Money.ofUSD(75000);
    private Level level = Level.SENIOR;
    private Department department = Department.of("Engineering");
    private LocalDate hireDate = LocalDate.now();
    
    public static EmployeeBuilder anEmployee() {
        return new EmployeeBuilder();
    }
    
    public EmployeeBuilder withFirstName(String firstName) {
        this.firstName = firstName;
        return this;
    }
    
    public EmployeeBuilder withLastName(String lastName) {
        this.lastName = lastName;
        return this;
    }
    
    public EmployeeBuilder withEmail(String email) {
        this.email = email;
        return this;
    }
    
    public EmployeeBuilder withSalary(int amount) {
        this.salary = Money.ofUSD(amount);
        return this;
    }
    
    public EmployeeBuilder asJunior() {
        this.level = Level.JUNIOR;
        this.salary = Money.ofUSD(45000);
        return this;
    }
    
    public EmployeeBuilder asMid() {
        this.level = Level.MID;
        this.salary = Money.ofUSD(65000);
        return this;
    }
    
    public EmployeeBuilder asSenior() {
        this.level = Level.SENIOR;
        this.salary = Money.ofUSD(85000);
        return this;
    }
    
    public EmployeeBuilder inDepartment(String name) {
        this.department = Department.of(name);
        return this;
    }
    
    public EmployeeBuilder hiredOn(LocalDate date) {
        this.hireDate = date;
        return this;
    }
    
    public Employee build() {
        return Employee.create(id, firstName, lastName, email, salary, level, department, hireDate);
    }
}
```

---

## 3. Integration Tests

### 3.1 TestContainers Setup

**Base Class:**
```java
@Testcontainers
abstract class AbstractMongoTest {
    
    @Container
    static final MongoDBContainer mongo = 
        new MongoDBContainer("mongo:7.0");
    
    @BeforeAll
    static void setup() {
        System.setProperty("mongodb.host", mongo.getHost());
        System.setProperty("mongodb.port", mongo.getFirstMappedPort());
    }
}
```

**PostgreSQL TestContainer:**
```java
@Testcontainers
abstract class AbstractPostgresTest {
    
    @Container
    static final PostgreSQLContainer<?> postgres = 
        new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("hr_analytics")
            .withUsername("test")
            .withPassword("test");
    
    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }
}
```

### 3.2 Repository Tests

**Example: MongoEventStoreTest**
```java
class MongoEventStoreTest extends AbstractMongoTest {
    
    @Autowired
    private MongoEventStore eventStore;
    
    @Test
    void shouldSaveAndRetrieveEvents() {
        List<DomainEvent> events = List.of(
            new EmployeeCreated(...),
            new SalaryChanged(...)
        );
        
        eventStore.saveEvents("EMP-001", "Employee", events, 0L);
        
        List<DomainEvent> retrieved = eventStore.loadEvents("EMP-001", "Employee");
        assertEquals(2, retrieved.size());
    }
    
    @Test
    void shouldReturnEmptyListForNonExistentAggregate() {
        List<DomainEvent> events = eventStore.loadEvents("NON-EXISTENT", "Employee");
        assertTrue(events.isEmpty());
    }
    
    @Test
    void shouldHandleConcurrentSaves() {
        String aggregateId = "EMP-CONCURRENT";
        
        // Simulate concurrent saves
        List<Thread> threads = IntStream.range(0, 5)
            .mapToObj(i -> new Thread(() -> {
                DomainEvent event = new EmployeeCreated(
                    new EmployeeId(aggregateId),
                    "Name" + i,
                    "Last" + i,
                    "email" + i + "@test.com"
                );
                eventStore.saveEvents(aggregateId, "Employee", List.of(event), i);
            }))
            .collect(Collectors.toList());
        
        threads.forEach(Thread::start);
        threads.forEach(t -> {
            try { t.join(); } catch (InterruptedException e) { }
        });
        
        List<DomainEvent> events = eventStore.loadEvents(aggregateId, "Employee");
        assertEquals(5, events.size());
    }
}
```

### 3.3 Messaging Tests

**SQS with LocalStack:**
```java
class SqsEventPublisherTest extends AbstractLocalStackTest {
    
    @Container
    static final LocalStackContainer localStack = 
        new LocalStackContainer(LocalStackContainer.Service.SQS);
    
    private SqsClient sqsClient;
    private SqsEventPublisher publisher;
    private String queueUrl;
    
    @BeforeEach
    void setUp() {
        sqsClient = SqsClient.builder()
            .endpointOverride(localStack.getEndpoint())
            .credentialsProvider(StaticCredentialsProvider.create(
                AwsBasicCredentials.create(
                    localStack.getAccessKey(),
                    localStack.getSecretKey()
                )
            ))
            .region(Region.of(localStack.getRegion()))
            .build();
        
        CreateQueueResponse response = sqsClient.createQueue(builder -> 
            builder.queueName("hr-events")
        );
        queueUrl = response.queueUrl();
        
        publisher = new SqsEventPublisher(sqsClient, queueUrl, new ObjectMapper());
    }
    
    @Test
    void shouldPublishEvent() {
        DomainEvent event = new EmployeeCreated(...);
        
        publisher.publish(event);
        
        // Verify message in SQS
        ReceiveMessageResponse response = sqsClient.receiveMessage(builder -> 
            builder.queueUrl(queueUrl).maxNumberOfMessages(1)
        );
        assertEquals(1, response.messages().size());
    }
    
    @Test
    void shouldSerializeEventCorrectly() throws JsonProcessingException {
        EmployeeCreated event = new EmployeeCreated(
            EmployeeId.generate(),
            "Mario",
            "Rossi",
            "mario.rossi@example.com"
        );
        
        publisher.publish(event);
        
        ReceiveMessageResponse response = sqsClient.receiveMessage(builder -> 
            builder.queueUrl(queueUrl).maxNumberOfMessages(1)
        );
        
        String body = response.messages().get(0).body();
        JsonNode json = new ObjectMapper().readTree(body);
        
        assertEquals("EmployeeCreated", json.get("eventType").asText());
        assertEquals("Mario", json.get("firstName").asText());
    }
}
```

### 3.4 Cache Tests

**Redis Integration:**
```java
@Testcontainers
class RedisCacheTest {
    
    @Container
    static final GenericContainer<?> redis = 
        new GenericContainer<>("redis:7-alpine")
            .withExposedPorts(6379);
    
    private RedisCacheManager cacheManager;
    
    @BeforeEach
    void setUp() {
        RedisConnectionFactory factory = new LettuceConnectionFactory(
            redis.getHost(),
            redis.getMappedPort(6379)
        );
        cacheManager = RedisCacheManager.builder(factory).build();
    }
    
    @Test
    void shouldCacheStatistics() {
        Cache cache = cacheManager.getCache("employee-statistics");
        
        Statistics stats = new Statistics(100, 75000.0);
        cache.put("total", stats);
        
        Statistics cached = cache.get("total", Statistics.class);
        assertEquals(stats, cached);
    }
}
```

---

## 4. End-to-End Tests

### 4.1 Full Flow Testing

**Example: Employee Creation E2E**
```java
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class EmployeeCreationE2ETest {
    
    @Container
    static final MongoDBContainer mongo = 
        new MongoDBContainer("mongo:7.0");
    
    @Container
    static final LocalStackContainer localStack = 
        new LocalStackContainer(LocalStackContainer.Service.SQS);
    
    @LocalServerPort
    private int port;
    
    private RequestSpecification requestSpec;
    
    @BeforeEach
    void setUp() {
        requestSpec = new RequestSpecBuilder()
            .setBaseUri("http://localhost")
            .setPort(port)
            .setBasePath("/api")
            .build();
    }
    
    @Test
    void shouldCreateEmployeeAndUpdateAnalytics() {
        CreateEmployeeRequest request = new CreateEmployeeRequest(
            "Mario",
            "Rossi",
            "mario.rossi@example.com",
            75000,
            "SENIOR",
            "Engineering"
        );
        
        // 1. Send command via REST API
        given()
            .spec(requestSpec)
            .contentType(ContentType.JSON)
            .body(request)
        .when()
            .post("/employees")
        .then()
            .statusCode(201)
            .body("id", notNullValue())
            .body("firstName", equalTo("Mario"));
        
        // 2. Wait for eventual consistency
        await().atMost(5, SECONDS).pollInterval(500, MILLISECONDS).until(() -> {
            // 3. Query analytics
            Integer count = given()
                .spec(requestSpec)
            .when()
                .get("/analytics/statistics")
            .then()
                .statusCode(200)
                .extract().path("employeeCount", Integer.class);
            
            return count != null && count > 0;
        });
    }
    
    @Test
    void shouldRejectInvalidEmployeeCreation() {
        CreateEmployeeRequest invalidRequest = new CreateEmployeeRequest(
            "", // Invalid: empty name
            "Rossi",
            "invalid-email", // Invalid: malformed email
            -5000, // Invalid: negative salary
            "INVALID_LEVEL",
            "Engineering"
        );
        
        given()
            .spec(requestSpec)
            .contentType(ContentType.JSON)
            .body(invalidRequest)
        .when()
            .post("/employees")
        .then()
            .statusCode(400)
            .body("errors", hasSize(greaterThan(0)));
    }
}
```

### 4.2 Career Replay E2E Test

```java
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CareerReplayE2ETest {
    
    @Test
    void shouldReplayEmployeeCareer() {
        String employeeId = createEmployee();
        changeSalary(employeeId, 80000);
        promoteEmployee(employeeId, "LEAD");
        transferDepartment(employeeId, "Architecture");
        
        // Replay career
        CareerHistory history = given()
            .pathParam("id", employeeId)
        .when()
            .get("/employees/{id}/career")
        .then()
            .statusCode(200)
            .extract().as(CareerHistory.class);
        
        assertEquals(4, history.getEvents().size());
        
        // Verify chronological order
        List<String> eventTypes = history.getEvents().stream()
            .map(CareerEvent::getEventType)
            .collect(Collectors.toList());
        
        assertEquals(List.of(
            "EmployeeCreated",
            "SalaryChanged",
            "EmployeePromoted",
            "DepartmentChanged"
        ), eventTypes);
    }
    
    private String createEmployee() {
        return given()
            .body(new CreateEmployeeRequest(...))
        .when()
            .post("/employees")
        .then()
            .extract().path("id");
    }
}
```

---

## 5. Coverage Goals

### 5.1 Module Targets

| Module | Line Coverage | Branch Coverage |
|---------|---------------|-----------------|
| employee-processing domain | ≥ 90% | ≥ 85% |
| salary-analytics domain | ≥ 85% | ≥ 80% |
| career-replay domain | ≥ 85% | ≥ 80% |
| Overall project | ≥ 80% | ≥ 70% |

### 5.2 JaCoCo Configuration

**build.gradle.kts:**
```kotlin
plugins {
    jacoco
}

jacoco {
    toolVersion = "0.8.11"
}

tasks.jacocoTestReport {
    dependsOn(tasks.test)
    
    reports {
        xml.required.set(true)
        html.required.set(true)
        csv.required.set(false)
    }
    
    classDirectories.setFrom(
        files(classDirectories.files.map {
            fileTree(it) {
                exclude(
                    "**/dto/**",
                    "**/exception/**",
                    "**/config/**",
                    "**/Application.class",
                    "**/*Application.class",
                    "**/*Configuration.class",
                    "**/*Config.class"
                )
            }
        })
    )
}

tasks.jacocoTestCoverageVerification {
    violationRules {
        rule {
            limit {
                minimum = "0.80".toBigDecimal()
            }
        }
        
        rule {
            element = "CLASS"
            excludes = listOf(
                "*.dto.*",
                "*.exception.*",
                "*.config.*"
            )
            limit {
                minimum = "0.75".toBigDecimal()
            }
        }
    }
}

tasks.check {
    dependsOn(tasks.jacocoTestCoverageVerification)
}
```

### 5.3 Maven Configuration (Alternative)

**pom.xml:**
```xml
<plugin>
    <groupId>org.jacoco</groupId>
    <artifactId>jacoco-maven-plugin</artifactId>
    <version>0.8.11</version>
    <executions>
        <execution>
            <goals>
                <goal>prepare-agent</goal>
            </goals>
        </execution>
        <execution>
            <id>report</id>
            <phase>test</phase>
            <goals>
                <goal>report</goal>
            </goals>
        </execution>
        <execution>
            <id>check</id>
            <goals>
                <goal>check</goal>
            </goals>
            <configuration>
                <rules>
                    <rule>
                        <element>BUNDLE</element>
                        <limits>
                            <limit>
                                <counter>LINE</counter>
                                <value>COVEREDRATIO</value>
                                <minimum>0.80</minimum>
                            </limit>
                        </limits>
                    </rule>
                </rules>
            </configuration>
        </execution>
    </executions>
</plugin>
```

---

## 6. Test Execution

### 6.1 Running Tests

**All tests:**
```bash
./gradlew test
```

**Specific module:**
```bash
./gradlew :employee-processing:test
```

**Integration tests only:**
```bash
./gradlew integrationTest
```

**With coverage report:**
```bash
./gradlew test jacocoTestReport
```

**Specific test class:**
```bash
./gradlew test --tests "EmployeeTest"
```

**Specific test method:**
```bash
./gradlew test --tests "EmployeeTest.shouldThrowWhenSalaryDecreases"
```

### 6.2 Test Reports

**Location:** `build/reports/tests/test/index.html`
**Coverage:** `build/reports/jacoco/test/html/index.html`

### 6.3 Test Categories (JUnit 5 Tags)

**Tagging Tests:**
```java
@Tag("unit")
class EmployeeTest {
    // ...
}

@Tag("integration")
class MongoEventStoreTest {
    // ...
}

@Tag("e2e")
class EmployeeCreationE2ETest {
    // ...
}
```

**build.gradle.kts:**
```kotlin
tasks.test {
    useJUnitPlatform {
        excludeTags("integration", "e2e")
    }
}

tasks.register<Test>("integrationTest") {
    useJUnitPlatform {
        includeTags("integration")
    }
}

tasks.register<Test>("e2eTest") {
    useJUnitPlatform {
        includeTags("e2e")
    }
}
```

---

## 7. CI/CD Integration

### 7.1 GitHub Actions

```yaml
name: Tests

on:
  push:
    branches: [main, develop]
  pull_request:
    branches: [main]

jobs:
  unit-tests:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      
      - uses: actions/setup-java@v4
        with:
          java-version: '21'
          distribution: 'temurin'
          cache: 'gradle'
      
      - name: Run unit tests
        run: ./gradlew test
      
      - name: Generate coverage report
        run: ./gradlew jacocoTestReport
      
      - name: Upload coverage to Codecov
        uses: codecov/codecov-action@v4
        with:
          files: ./build/reports/jacoco/test/jacocoTestReport.xml
          fail_ci_if_error: true

  integration-tests:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      
      - uses: actions/setup-java@v4
        with:
          java-version: '21'
          distribution: 'temurin'
          cache: 'gradle'
      
      - name: Run integration tests
        run: ./gradlew integrationTest

  e2e-tests:
    runs-on: ubuntu-latest
    needs: [unit-tests, integration-tests]
    steps:
      - uses: actions/checkout@v4
      
      - uses: actions/setup-java@v4
        with:
          java-version: '21'
          distribution: 'temurin'
          cache: 'gradle'
      
      - name: Run E2E tests
        run: ./gradlew e2eTest

  coverage-check:
    runs-on: ubuntu-latest
    needs: [unit-tests]
    steps:
      - uses: actions/checkout@v4
      
      - uses: actions/setup-java@v4
        with:
          java-version: '21'
          distribution: 'temurin'
          cache: 'gradle'
      
      - name: Verify coverage
        run: ./gradlew jacocoTestCoverageVerification
```

### 7.2 Quality Gates

- All tests must pass
- Coverage ≥ 80% line, ≥ 70% branch
- No critical vulnerabilities
- No compiler warnings
- Code style checks pass (Checkstyle/Spotless)

### 7.3 SonarQube Integration

**build.gradle.kts:**
```kotlin
plugins {
    id("org.sonarqube") version "4.4.1.3373"
}

sonar {
    properties {
        property("sonar.projectKey", "hr-analytics")
        property("sonar.coverage.jacoco.xmlReportPaths", 
            "$buildDir/reports/jacoco/test/jacocoTestReport.xml")
        property("sonar.exclusions", 
            "**/dto/**,**/exception/**,**/config/**")
    }
}
```

**sonar-project.properties:**
```properties
sonar.projectKey=hr-analytics
sonar.sources=src/main/java
sonar.tests=src/test/java
sonar.java.binaries=build/classes
sonar.coverage.jacoco.xmlReportPaths=build/reports/jacoco/test/jacocoTestReport.xml
```

---

## 8. Testing Best Practices

### 8.1 Naming Convention

**Test class:** `{Class}Test`
**Test method:** `should{ExpectedBehavior}When{Condition}`

**Examples:**
```java
class EmployeeTest {
    @Test
    void shouldThrowWhenSalaryDecreases() { }
    
    @Test
    void shouldPromoteEmployeeWhenCriteriaMet() { }
    
    @Test
    void shouldReturnEmptyWhenEmployeeNotFound() { }
}

class EmployeeRepositoryTest {
    @Test
    void shouldSaveEmployee() { }
    
    @Test
    void shouldFindEmployeeById() { }
    
    @Test
    void shouldThrowWhenDuplicateEmail() { }
}
```

### 8.2 Test Structure

**AAA Pattern:**
```java
@Test
void shouldPromoteEmployee() {
    // Arrange (Given)
    Employee employee = EmployeeBuilder.anEmployee()
        .asMid()
        .build();
    Level newLevel = Level.SENIOR;
    String newTitle = "Software Engineer II";
    
    // Act (When)
    employee.promote(newLevel, newTitle);
    
    // Assert (Then)
    assertEquals(Level.SENIOR, employee.getLevel());
    assertEquals("Software Engineer II", employee.getTitle());
}

// BDD Style with AssertJ
@Test
void shouldPromoteEmployee() {
    // Given
    Employee employee = EmployeeBuilder.anEmployee().asMid().build();
    
    // When
    employee.promote(Level.SENIOR, "Software Engineer II");
    
    // Then
    assertThat(employee)
        .hasLevel(Level.SENIOR)
        .hasTitle("Software Engineer II");
}
```

### 8.3 Test Independence

- Each test must be independent
- Use @BeforeEach for setup
- Use @AfterEach for cleanup
- No shared mutable state

**Example:**
```java
class EmployeeRepositoryTest {
    
    private EmployeeRepository repository;
    private Employee testEmployee;
    
    @BeforeEach
    void setUp() {
        repository = new InMemoryEmployeeRepository();
        testEmployee = EmployeeBuilder.anEmployee().build();
    }
    
    @AfterEach
    void tearDown() {
        repository.clear(); // Clean up for next test
    }
    
    @Test
    void shouldSaveEmployee() {
        repository.save(testEmployee);
        
        Optional<Employee> found = repository.findById(testEmployee.getId());
        assertTrue(found.isPresent());
    }
    
    @Test
    void shouldFindAllEmployees() {
        repository.save(testEmployee);
        repository.save(EmployeeBuilder.anEmployee().withEmail("other@test.com").build());
        
        List<Employee> all = repository.findAll();
        assertEquals(2, all.size());
    }
}
```

### 8.4 Test Data Management

**Use Builders for Complex Objects:**
```java
// Bad - verbose and error-prone
Employee employee = new Employee(
    EmployeeId.generate(),
    "Mario",
    "Rossi",
    "mario.rossi@example.com",
    Money.ofUSD(75000),
    Level.SENIOR,
    Department.of("Engineering"),
    LocalDate.now()
);

// Good - readable and flexible
Employee employee = EmployeeBuilder.anEmployee()
    .withFirstName("Mario")
    .asSenior()
    .build();
```

**Use Fixtures for Common Test Data:**
```java
class TestFixtures {
    public static Employee seniorEngineer() {
        return EmployeeBuilder.anEmployee()
            .asSenior()
            .inDepartment("Engineering")
            .build();
    }
    
    public static Employee juniorInHR() {
        return EmployeeBuilder.anEmployee()
            .asJunior()
            .inDepartment("HR")
            .build();
    }
}
```

---

## 9. Performance Testing

### 9.1 Load Testing

**Tool:** JMH for benchmarks

**build.gradle.kts:**
```kotlin
dependencies {
    implementation("org.openjdk.jmh:jmh-core:1.37")
    annotationProcessor("org.openjdk.jmh:jmh-generator-annprocess:1.37")
}
```

**Example Benchmark:**
```java
@State(Scope.Benchmark)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MILLISECONDS)
public class StatisticsCalculatorBenchmark {
    
    private StatisticsCalculator calculator;
    private List<Salary> salaries;
    
    @Setup
    public void setup() {
        calculator = new StatisticsCalculator();
        salaries = IntStream.range(0, 10000)
            .mapToObj(i -> Salary.of(BigDecimal.valueOf(50000 + i * 100)))
            .collect(Collectors.toList());
    }
    
    @Benchmark
    public Statistics calculateStatistics() {
        return calculator.calculate(salaries);
    }
}
```

### 9.2 Stress Testing

**Tool:** Gatling

**build.gradle.kts:**
```kotlin
dependencies {
    testImplementation("io.gatling.highcharts:gatling-charts-highcharts:3.9.5")
}
```

**EmployeeApiSimulation.scala:**
```scala
import io.gatling.core.Predef._
import io.gatling.http.Predef._
import scala.concurrent.duration._

class EmployeeApiSimulation extends Simulation {
  
  val httpProtocol = http
    .baseUrl("http://localhost:8080/api")
    .acceptHeader("application/json")
    .contentTypeHeader("application/json")
  
  val createEmployee = exec(
    http("Create Employee")
      .post("/employees")
      .body(StringBody("""{"firstName":"Test","lastName":"User","email":"test@example.com","salary":75000,"level":"SENIOR","department":"Engineering"}"""))
      .check(status.is(201))
  )
  
  val scn = scenario("Employee Creation Load Test")
    .exec(createEmployee)
  
  setUp(
    scn.inject(
      rampUsersPerSec(10) to 100 during (60.seconds),
      constantUsersPerSec(100) during (120.seconds)
    )
  ).protocols(httpProtocol)
    .assertions(
      global.responseTime.max.lt(2000),
      global.successfulRequests.percent.gt(95)
    )
}
```

### 9.3 Memory Testing

**Detect Memory Leaks:**
```java
@Test
void shouldNotLeakMemoryWhenProcessingManyEmployees() {
    // Arrange
    WeakReference<Employee> weakRef = new WeakReference<>(null);
    
    // Act - create many employees in a loop
    for (int i = 0; i < 100000; i++) {
        Employee temp = EmployeeBuilder.anEmployee()
            .withEmail("employee" + i + "@test.com")
            .build();
        weakRef = new WeakReference<>(temp);
    }
    
    // Force GC
    System.gc();
    
    // Assert - employee should be collected
    assertNull(weakRef.get(), "Employee should be garbage collected");
}
```

---

## 10. Contract Testing

### 10.1 API Contracts

**Tool:** OpenAPI/Swagger

**openapi.yaml:**
```yaml
openapi: 3.0.3
info:
  title: HR Analytics API
  version: 1.0.0

paths:
  /api/employees:
    post:
      summary: Create a new employee
      requestBody:
        required: true
        content:
          application/json:
            schema:
              $ref: '#/components/schemas/CreateEmployeeRequest'
      responses:
        '201':
          description: Employee created
          content:
            application/json:
              schema:
                $ref: '#/components/schemas/EmployeeResponse'
        '400':
          description: Invalid request
          
components:
  schemas:
    CreateEmployeeRequest:
      type: object
      required:
        - firstName
        - lastName
        - email
        - salary
        - level
        - department
      properties:
        firstName:
          type: string
          minLength: 1
          maxLength: 100
        lastName:
          type: string
          minLength: 1
          maxLength: 100
        email:
          type: string
          format: email
        salary:
          type: integer
          minimum: 0
        level:
          type: string
          enum: [JUNIOR, MID, SENIOR, LEAD, PRINCIPAL]
        department:
          type: string
```

**Validation in Tests:**
```java
@SpringBootTest
class OpenApiContractTest {
    
    @Autowired
    private WebTestClient webTestClient;
    
    @Test
    void shouldMatchOpenApiSpec() {
        webTestClient
            .get()
            .uri("/v3/api-docs")
            .exchange()
            .expectStatus().isOk()
            .expectBody()
            .jsonPath("$.openapi").isEqualTo("3.0.3");
    }
}
```

### 10.2 Consumer-Driven Contracts

**Tool:** Pact

**Provider Test:**
```java
@Provider("HRAnalyticsProvider")
@PactBroker(url = "http://localhost:9292")
class EmployeeProviderPactTest {
    
    @TestTemplate
    @ExtendWith(PactVerificationSpringProvider.class)
    void pactVerificationTestTemplate(PactVerificationContext context) {
        context.verifyInteraction();
    }
    
    @State("employee exists")
    void employeeExists() {
        Employee employee = EmployeeBuilder.anEmployee()
            .withId(EmployeeId.of("EMP-001"))
            .build();
        when(employeeRepository.findById(EmployeeId.of("EMP-001")))
            .thenReturn(Optional.of(employee));
    }
}
```

**Consumer Test:**
```java
@PactTestFor(providerName = "HRAnalyticsProvider")
class EmployeeConsumerPactTest {
    
    @Pact(consumer = "AnalyticsConsumer")
    public RequestResponsePact createEmployeePact(PactDslWithProvider builder) {
        return builder
            .given("employee exists")
            .uponReceiving("a request for employee")
            .path("/api/employees/EMP-001")
            .method("GET")
            .willRespondWith()
            .status(200)
            .body(new PactDslJsonBody()
                .stringType("id", "EMP-001")
                .stringType("firstName", "Mario")
                .stringType("lastName", "Rossi")
            )
            .toPact();
    }
    
    @Test
    @PactTestFor(pactMethod = "createEmployeePact")
    void shouldGetEmployee(MockServer mockServer) {
        EmployeeClient client = new EmployeeClient(mockServer.getUrl());
        
        Employee employee = client.getEmployee("EMP-001");
        
        assertEquals("EMP-001", employee.getId());
        assertEquals("Mario", employee.getFirstName());
    }
}
```

---

## 11. Mutation Testing

### 11.1 Pitest Configuration

**build.gradle.kts:**
```kotlin
plugins {
    id("info.solidsoft.pitest") version "1.15.0"
}

pitest {
    targetClasses.set(listOf("com.hr.analytics.*"))
    excludedClasses.set(listOf(
        "com.hr.analytics.dto.*",
        "com.hr.analytics.exception.*"
    ))
    threads.set(4)
    outputFormats.set(listOf("HTML", "XML"))
    mutationThreshold.set(75)
    coverageThreshold.set(80)
}
```

**Run Mutation Testing:**
```bash
./gradlew pitest
```

**Report Location:** `build/reports/pitest/index.html`

### 11.2 Understanding Mutations

| Mutator | Description | Example |
|---------|-------------|---------|
| `NEGATE_CONDITIONALS` | Negates conditionals | `if (a > b)` → `if (a <= b)` |
| `RETURN_VALS` | Changes return values | `return true` → `return false` |
| `MATH` | Modifies math operations | `a + b` → `a - b` |
| `INCREMENTS` | Changes increments | `i++` → `i--` |
| `CONDITIONALS_BOUNDARY` | Changes boundaries | `<` → `<=` |

---

## 12. Test Doubles

### 12.1 Mocks vs Stubs vs Fakes

| Type | Purpose | Example Use Case |
|------|---------|------------------|
| **Mock** | Verify interactions | Verify repository.save() called |
| **Stub** | Provide canned answers | Return fixed employee by ID |
| **Fake** | Working implementation | In-memory repository |
| **Spy** | Partial mock | Wrap real object, track calls |

### 12.2 In-Memory Repository (Fake)

```java
public class InMemoryEmployeeRepository implements EmployeeRepository {
    
    private final Map<EmployeeId, Employee> storage = new ConcurrentHashMap<>();
    
    @Override
    public void save(Employee employee) {
        storage.put(employee.getId(), employee);
    }
    
    @Override
    public Optional<Employee> findById(EmployeeId id) {
        return Optional.ofNullable(storage.get(id));
    }
    
    @Override
    public List<Employee> findAll() {
        return new ArrayList<>(storage.values());
    }
    
    @Override
    public void delete(EmployeeId id) {
        storage.remove(id);
    }
    
    public void clear() {
        storage.clear();
    }
}
```

### 12.3 Test Configuration

```java
@TestConfiguration
public class TestConfig {
    
    @Bean
    @Primary
    public EmployeeRepository inMemoryEmployeeRepository() {
        return new InMemoryEmployeeRepository();
    }
    
    @Bean
    @Primary
    public EventPublisher testEventPublisher() {
        return new TestEventPublisher();
    }
}
```

---

## 13. Test Utilities

### 13.1 Awaitility for Async Testing

```java
import static org.awaitility.Awaitility.await;

@Test
void shouldEventuallyUpdateAnalytics() {
    // Trigger async operation
    employeeService.createEmployee(request);
    
    // Wait for completion
    await()
        .atMost(5, SECONDS)
        .pollInterval(100, MILLISECONDS)
        .untilAsserted(() -> {
            Statistics stats = analyticsService.getStatistics();
            assertEquals(1, stats.getEmployeeCount());
        });
}
```

### 13.2 AssertJ Assertions

```java
import static org.assertj.core.api.Assertions.*;

@Test
void shouldCreateEmployeeWithAllFields() {
    Employee employee = EmployeeBuilder.anEmployee()
        .withFirstName("Mario")
        .withLastName("Rossi")
        .asSenior()
        .build();
    
    assertThat(employee)
        .isNotNull()
        .extracting("firstName", "lastName", "level")
        .containsExactly("Mario", "Rossi", Level.SENIOR);
    
    assertThat(employee.getSalary())
        .isGreaterThan(Money.ofUSD(50000));
    
    assertThatThrownBy(() -> employee.changeSalary(Money.ofUSD(100)))
        .isInstanceOf(InvalidSalaryException.class)
        .hasMessageContaining("lower than current");
}
```

### 13.3 Custom Assertions

```java
public class EmployeeAssert extends AbstractAssert<EmployeeAssert, Employee> {
    
    public EmployeeAssert(Employee employee) {
        super(employee, EmployeeAssert.class);
    }
    
    public static EmployeeAssert assertThat(Employee actual) {
        return new EmployeeAssert(actual);
    }
    
    public EmployeeAssert hasLevel(Level level) {
        isNotNull();
        if (actual.getLevel() != level) {
            failWithMessage("Expected employee level to be <%s> but was <%s>", 
                level, actual.getLevel());
        }
        return this;
    }
    
    public EmployeeAssert hasSalaryGreaterThan(Money amount) {
        isNotNull();
        if (!actual.getSalary().isGreaterThan(amount)) {
            failWithMessage("Expected salary to be greater than <%s> but was <%s>", 
                amount, actual.getSalary());
        }
        return this;
    }
    
    public EmployeeAssert isInDepartment(String departmentName) {
        isNotNull();
        if (!actual.getDepartment().getName().equals(departmentName)) {
            failWithMessage("Expected department to be <%s> but was <%s>", 
                departmentName, actual.getDepartment().getName());
        }
        return this;
    }
}

// Usage
assertThat(employee)
    .hasLevel(Level.SENIOR)
    .hasSalaryGreaterThan(Money.ofUSD(50000))
    .isInDepartment("Engineering");
```

---

## 14. Summary

### Key Takeaways

1. **Follow the Test Pyramid** - Many unit tests, fewer integration tests, minimal E2E tests
2. **Use TestContainers** - Real infrastructure for reliable integration tests
3. **Test Independence** - Each test must be isolated and repeatable
4. **Meaningful Names** - Test names should describe behavior, not implementation
5. **Coverage is a Metric, Not a Goal** - Aim for meaningful tests, not just high coverage
6. **Fast Feedback** - Unit tests should run in milliseconds
7. **Contract Testing** - Ensure API compatibility between services
8. **Continuous Integration** - Run all tests on every commit

### Quick Reference Commands

```bash
# Run all tests
./gradlew test

# Run with coverage
./gradlew test jacocoTestReport

# Run integration tests
./gradlew integrationTest

# Run mutation testing
./gradlew pitest

# Verify coverage thresholds
./gradlew jacocoTestCoverageVerification

# Run specific test
./gradlew test --tests "EmployeeTest"
```

---

*This testing strategy ensures robust, maintainable, and well-tested code for the HR Analytics Playground project.*
