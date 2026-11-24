plugins {
    application
}

repositories {
    mavenCentral()
}

dependencies {
    implementation("com.recurrence:lib")
    testImplementation("org.junit.jupiter:junit-jupiter:5.12.1")
    testImplementation("com.tngtech.archunit:archunit-junit5:1.4.1")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(16)
    }
}

application {
    mainClass = "avaliacao.EvaluationScenario"
}

tasks.named<JavaExec>("run") {
    workingDir = projectDir
}

tasks.named<Test>("test") {
    useJUnitPlatform()
    workingDir = projectDir
    testLogging {
        events("passed", "failed")
        showStandardStreams = true
    }
}
