plugins {
    `java-library`
}

dependencies {
    api(platform("jakarta.platform:jakarta.jakartaee-api:${property("jakartaEeVersion")}"))
    
    api("jakarta.enterprise:jakarta.enterprise.cdi-api:${property("cdiVersion")}")
    api("jakarta.ws.rs:jakarta.ws.rs-api:${property("jaxrsVersion")}")
    api("jakarta.persistence:jakarta.persistence-api:${property("jpaVersion")}")
    api("jakarta.json.bind:jakarta.json.bind-api:3.0.1")
    api("jakarta.validation:jakarta.validation-api:3.0.2")
    
    implementation("org.glassfish.jersey.core:jersey-server:${property("jerseyVersion")}")
    implementation("org.glassfish.jersey.inject:jersey-hk2:${property("jerseyVersion")}")
    implementation("org.glassfish.jersey.containers:jersey-container-servlet:${property("jerseyVersion")}")
    
    implementation("org.hibernate.orm:hibernate-core:${property("hibernateVersion")}")
    implementation("org.mongodb:mongodb-driver-sync:${property("mongoDriverVersion")}")
    implementation("redis.clients:jedis:${property("redisVersion")}")
    implementation("org.postgresql:postgresql:${property("postgresVersion")}")
    
    implementation(platform("software.amazon.awssdk:bom:${property("awsSdkVersion")}"))
    implementation("software.amazon.awssdk:sqs")
    implementation("software.amazon.awssdk:s3")
    implementation("software.amazon.awssdk:lambda")
    implementation("software.amazon.awssdk:dynamodb")
    implementation("software.amazon.awssdk:sns")
    
    testImplementation("org.junit.jupiter:junit-jupiter:${property("junitVersion")}")
    testImplementation("org.testcontainers:testcontainers:${property("testcontainersVersion")}")
    testImplementation("org.testcontainers:junit-jupiter:${property("testcontainersVersion")}")
    testImplementation("org.testcontainers:postgresql:${property("testcontainersVersion")}")
    testImplementation("org.testcontainers:mongodb:${property("testcontainersVersion")}")
    testImplementation("org.testcontainers:localstack:${property("testcontainersVersion")}")
    testImplementation("org.mockito:mockito-core:${property("mockitoVersion")}")
    testImplementation("org.mockito:mockito-junit-jupiter:${property("mockitoVersion")}")
}

tasks.withType<JavaCompile> {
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
