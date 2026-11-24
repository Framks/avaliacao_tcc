plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "cenario-q2"

if (!file(".sdk/settings.gradle.kts").exists()) {
    throw GradleException("SDK ausente em .sdk/. Rode ./run.sh preparar (clona a tag v0.0.1-pre-avaliacao).")
}
includeBuild(".sdk") {
    dependencySubstitution {
        substitute(module("com.recurrence:lib")).using(project(":lib"))
    }
}
