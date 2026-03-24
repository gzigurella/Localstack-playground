plugins {
    `java-library`
    application
}

application {
    mainClass.set("com.hr.analytics.demo.DemoRunner")
}

dependencies {
    // Project modules
    implementation(project(":employee-processing"))
    implementation(project(":salary-analytics"))
    implementation(project(":career-replay"))
    
    // Jakarta EE
    api(platform("jakarta.platform:jakarta.jakartaee-api:${property("jakartaEeVersion")}"))
    api("jakarta.enterprise:jakarta.enterprise.cdi-api:${property("cdiVersion")}")
    api("jakarta.json.bind:jakarta.json.bind-api:3.0.1")
    
    // Jackson for JSON serialization
    implementation("com.fasterxml.jackson.core:jackson-databind:2.16.1")
    implementation("com.fasterxml.jackson.datatype:jackson-datatype-jsr310:2.16.1")
    implementation("com.fasterxml.jackson.core:jackson-core:2.16.1")
    implementation("com.fasterxml.jackson.core:jackson-annotations:2.16.1")
    
    // MongoDB
    implementation("org.mongodb:mongodb-driver-sync:${property("mongoDriverVersion")}")
    
    // Redis client
    implementation("redis.clients:jedis:${property("redisVersion")}")
    
    // Logging
    implementation("org.slf4j:slf4j-api:2.0.9")
    implementation("ch.qos.logback:logback-classic:1.4.14")
    
    // Testing
    testImplementation("org.junit.jupiter:junit-jupiter:${property("junitVersion")}")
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
}
