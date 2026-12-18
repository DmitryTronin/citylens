plugins {
    kotlin("jvm") version "2.2.21"
    kotlin("plugin.serialization") version "2.2.21"
    application
}

repositories {
    mavenCentral()
}

dependencies {
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.9.0")
    implementation("org.jetbrains.kotlinx:kotlinx-html-jvm:0.12.0")
    testImplementation(kotlin("test-junit5"))
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

kotlin {
    jvmToolchain(21)
}

application {
    mainClass = "citylens.MainKt"
    applicationDistribution.from("README.md", "LICENSE")
}

tasks.processResources {
    from(projectDir) {
        include("data/response-example.json", "skycons/skycons.js", "favicon.ico")
    }
}

tasks.test {
    useJUnitPlatform()
}
