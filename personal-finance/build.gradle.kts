plugins {
    id("java")
    application
}

group = "ru.mephi"
version = "1.0-SNAPSHOT"

repositories {
    maven { url = uri("https://maven-central.storage-download.googleapis.com/maven2") }
    mavenCentral()
}

dependencies {
    implementation("com.fasterxml.jackson.core:jackson-databind:2.18.11")
    implementation("com.fasterxml.jackson.datatype:jackson-datatype-jsr310:2.18.11")

    testImplementation(platform("org.junit:junit-bom:6.0.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

application {
    mainClass.set("ru.mephi.finance.Main")
}

tasks.named<JavaExec>("run") {
    standardInput = System.`in`
}

tasks.test {
    useJUnitPlatform()
}
