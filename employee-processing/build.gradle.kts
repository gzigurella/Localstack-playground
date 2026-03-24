plugins {
    `java-library`
}

dependencies {
    // Jakarta EE
    api(platform("jakarta.platform:jakarta.jakartaee-api:10.0.0"))
    api("jakarta.enterprise:jakarta.enterprise.cdi-api:4.0.1")
    api("jakarta.ws.rs:jakarta.ws.rs-api:3.1.0")
    api("jakarta.persistence:jakarta.persistence-api:3.1.0")
    api("jakarta.json.bind:jakarta.json.bind-api:3.0.1")
    api("jakarta.validation:jakarta.validation-api:3.0.2")
    
    // Jersey (JAX-RS implementation)
    implementation("org.glassfish.jersey.core:jersey-server:3.1.5")
    implementation("org.glassfish.jersey.inject:jersey-hk2:3.1.5")
    implementation("org.glassfish.jersey.containers:jersey-container-servlet:3.1.5")
    
    // Hibernate
    implementation("org.hibernate.orm:hibernate-core:6.4.4.Final")
    
    // MongoDB
    implementation("org.mongodb:mongodb-driver-sync:4.11.1")
    
    // Redis
    implementation("redis.clients:jedis:5.1.0")
    
    // PostgreSQL
    implementation("org.postgresql:postgresql:42.7.1")
    
    // Connection pooling
    implementation("com.zaxxer:HikariCP:5.1.0")
    
    // Jackson
    implementation("com.fasterxml.jackson.core:jackson-databind:2.16.1")
    implementation("com.fasterxml.jackson.datatype:jackson-datatype-jsr310:2.16.1")
    
    // AWS SDK
    implementation(platform("software.amazon.awssdk:bom:2.25.0"))
    implementation("software.amazon.awssdk:sqs")
    implementation("software.amazon.awssdk:s3")
    implementation("software.amazon.awssdk:lambda")
    implementation("software.amazon.awssdk:dynamodb")
    implementation("software.amazon.awssdk:sns")
    
    // Testing
    testImplementation("org.junit.jupiter:junit-jupiter:5.10.2")
    testImplementation("org.junit.platform:junit-platform-launcher:1.10.2")
    testImplementation("org.assertj:assertj-core:3.25.3")
    testImplementation("org.testcontainers:testcontainers:1.19.7")
    testImplementation("org.testcontainers:junit-jupiter:1.19.7")
    testImplementation("org.testcontainers:postgresql:1.19.7")
    testImplementation("org.testcontainers:mongodb:1.19.7")
    testImplementation("org.testcontainers:localstack:1.19.7")
    testImplementation("org.mockito:mockito-core:5.11.0")
    testImplementation("org.mockito:mockito-junit-jupiter:5.11.0")
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
    options.compilerArgs.addAll(listOf(
        "--enable-preview",
        "-Xlint:preview",
        "-parameters"
    ))
}

tasks.withType<Test> {
    useJUnitPlatform()
    jvmArgs("--enable-preview")
}
