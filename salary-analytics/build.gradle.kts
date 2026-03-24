plugins {
    `java-library`
}

dependencies {
    api(platform("jakarta.platform:jakarta.jakartaee-api:${property("jakartaEeVersion")}"))
    
    api("jakarta.enterprise:jakarta.enterprise.cdi-api:${property("cdiVersion")}")
    api("jakarta.ws.rs:jakarta.ws.rs-api:${property("jaxrsVersion")}")
    api("jakarta.json.bind:jakarta.json.bind-api:3.0.1")
    
    implementation("org.glassfish.jersey.core:jersey-server:${property("jerseyVersion")}")
    implementation("org.glassfish.jersey.inject:jersey-hk2:${property("jerseyVersion")}")
    implementation("org.glassfish.jersey.containers:jersey-container-servlet:${property("jerseyVersion")}")
    
    implementation("org.mongodb:mongodb-driver-sync:${property("mongoDriverVersion")}")
    implementation("redis.clients:jedis:${property("redisVersion")}")
    implementation("org.postgresql:postgresql:${property("postgresVersion")}")
    
    implementation("com.fasterxml.jackson.core:jackson-databind:2.17.0")
    implementation("com.fasterxml.jackson.datatype:jackson-datatype-jsr310:2.17.0")
    implementation("com.zaxxer:HikariCP:5.1.0")
    implementation("org.slf4j:slf4j-api:2.0.12")
    
    implementation(platform("software.amazon.awssdk:bom:${property("awsSdkVersion")}"))
    implementation("software.amazon.awssdk:sqs")
    implementation("software.amazon.awssdk:sns")
    
    testImplementation("org.junit.jupiter:junit-jupiter:${property("junitVersion")}")
    testImplementation("org.testcontainers:testcontainers:${property("testcontainersVersion")}")
    testImplementation("org.testcontainers:junit-jupiter:${property("testcontainersVersion")}")
    testImplementation("org.mockito:mockito-core:${property("mockitoVersion")}")
    testImplementation("org.assertj:assertj-core:3.25.3")
    testImplementation("org.junit.platform:junit-platform-launcher:1.10.2")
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
