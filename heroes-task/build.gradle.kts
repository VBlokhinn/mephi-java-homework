plugins {
    id("java")
}

group = "ru.mephi"
version = "1.0-SNAPSHOT"

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

repositories {
    maven { url = uri("https://maven-central.storage-download.googleapis.com/maven2") }
    mavenCentral()
}

dependencies {
    compileOnly(files("libs/heroes_task_lib-1.0-SNAPSHOT.jar"))
    testImplementation(files("libs/heroes_task_lib-1.0-SNAPSHOT.jar"))
    testImplementation(platform("org.junit:junit-bom:6.0.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
}

tasks.jar {
    archiveFileName.set("heroes-task.jar")
    doLast {
        copy {
            from(archiveFile)
            into(layout.projectDirectory.dir("jars"))
        }
    }
}

tasks.test {
    useJUnitPlatform()
}
