import java.util.*

plugins {
    java
}

group = "com.playground.hr"
version = "1.0.0-SNAPSHOT"

allprojects {
    repositories {
        mavenCentral()
        maven { url = uri("https://jakarta.oss.sonatype.org/content/repositories/snapshots/") }
    }
}

subprojects {
    apply(plugin = "java")

    java {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    tasks.withType<JavaCompile> {
        options.encoding = "UTF-8"
        options.compilerArgs.addAll(listOf(
            "--enable-preview",
            "-Xlint:preview"
        ))
    }

    tasks.withType<Test> {
        useJUnitPlatform()
        jvmArgs("--enable-preview")
    }

    tasks.withType<JavaExec> {
        jvmArgs("--enable-preview")
    }
}

tasks.register("runAll") {
    description = "Run all applications"
    dependsOn(
        ":employee-processing:run",
        ":salary-analytics:run",
        ":career-replay:run"
    )
}

tasks.register("loadDataset") {
    description = "Load the employee dataset"
    dependsOn(":datasets:run")
}
