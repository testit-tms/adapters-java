import org.gradle.api.tasks.testing.logging.TestLogEvent

description = "TestIT Appium Integration"

plugins {
    java
}

if (!JavaVersion.current().isCompatibleWith(JavaVersion.VERSION_11)) {
    logger.warn("Skipping testit-adapter-appium: requires Java 11+, current is ${JavaVersion.current()}")
    tasks.configureEach { enabled = false }
}

val seleniumVersion = "4.1.4"
val appiumJavaClientVersion = "9.3.0"
val mockitoVersion = "4.4.0"
val slf4jVersion = "1.7.36"

dependencies {
    // Companion depends on commons only (like a UI helper).
    implementation(project(":testit-java-commons"))
    implementation("org.slf4j:slf4j-api:$slf4jVersion")
    compileOnly("org.seleniumhq.selenium:selenium-api:$seleniumVersion")
    // JUnit5 adapter for SampleTests (same pattern as Selenide).
    testImplementation(project(":testit-adapter-junit5"))
    testImplementation("org.seleniumhq.selenium:selenium-api:$seleniumVersion")
    testImplementation("io.appium:java-client:$appiumJavaClientVersion")
    testImplementation(platform("org.junit:junit-bom:5.9.1"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testImplementation("org.mockito:mockito-inline:$mockitoVersion")
}

tasks.jar {
    manifest {
        attributes(
            mapOf(
                "Automatic-Module-Name" to "ru.testit.appium"
            )
        )
    }
}

tasks.compileTestJava {
    options.compilerArgs.add("-parameters")
}

tasks.test {
    useJUnitPlatform()
    exclude("**/samples/*")
    testLogging {
        events = setOf(TestLogEvent.FAILED, TestLogEvent.SKIPPED, TestLogEvent.PASSED)
        showCauses = true
        showStackTraces = true
        showStandardStreams = true
    }

    systemProperty("junit.jupiter.extensions.autodetection.enabled", "true")
    systemProperties(systemProperties)
    environment(environment)
}
