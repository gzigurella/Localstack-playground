plugins {
    `java-library`
    application
}

dependencies {
    implementation(platform("jakarta.platform:jakarta.jakartaee-api:${property("jakartaEeVersion")}"))
    implementation("jakarta.enterprise:jakarta.enterprise.cdi-api:${property("cdiVersion")}")
    implementation("jakarta.json.bind:jakarta.json.bind-api:3.0.1")
    
    implementation("org.mongodb:mongodb-driver-sync:${property("mongoDriverVersion")}")
    implementation(platform("software.amazon.awssdk:bom:${property("awsSdkVersion")}"))
    implementation("software.amazon.awssdk:sqs")
    
    implementation("com.opencsv:opencsv:5.9")
    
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
