plugins {
    `java-library`
    application
}

dependencies {
    // Jakarta EE
    implementation(platform("jakarta.platform:jakarta.jakartaee-api:${property("jakartaEeVersion")}"))
    implementation("jakarta.enterprise:jakarta.enterprise.cdi-api:${property("cdiVersion")}")
    implementation("jakarta.inject:jakarta.inject-api:2.0.1")
    implementation("jakarta.annotation:jakarta.annotation-api:2.1.1")
    
    // AWS SDK
    implementation(platform("software.amazon.awssdk:bom:${property("awsSdkVersion")}"))
    implementation("software.amazon.awssdk:sqs")
    
    // CSV Parsing
    implementation("com.opencsv:opencsv:5.9")
    
    // JSON Processing (Jackson)
    implementation("com.fasterxml.jackson.core:jackson-databind:2.17.0")
    implementation("com.fasterxml.jackson.datatype:jackson-datatype-jsr310:2.17.0")
    
    // Weld CDI Implementation (for standalone CDI)
    implementation("org.jboss.weld.se:weld-se-core:5.1.2.Final")
    implementation("org.jboss.weld:weld-core-impl:5.1.2.Final")
    
    // Logging
    implementation("org.slf4j:slf4j-api:2.0.12")
    runtimeOnly("org.slf4j:slf4j-simple:2.0.12")
    
    // Testing
    testImplementation("org.junit.jupiter:junit-jupiter:${property("junitVersion")}")
}

application {
    mainClass.set("com.hr.analytics.datasets.DatasetLoader")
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

tasks.withType<JavaExec> {
    jvmArgs("--enable-preview")
    
    // Default configuration for LocalStack
    environment("LOCALSTACK_ENABLED", "true")
    environment("LOCALSTACK_ENDPOINT", "http://localhost:4566")
    environment("AWS_REGION", "us-east-1")
    environment("SQS_QUEUE_URL", "http://localhost:4566/000000000000/employee-events")
}
