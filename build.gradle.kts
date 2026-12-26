plugins {
    id("java")
}

group = "com.heroes_task"
version = "1.0"

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

repositories {
    mavenCentral()
}

dependencies {
    compileOnly(files("libs/heroes_task_lib-1.0-SNAPSHOT.jar"))
    testImplementation(files("libs/heroes_task_lib-1.0-SNAPSHOT.jar"))
    testImplementation(platform("org.junit:junit-bom:5.10.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
}

tasks.test {
    useJUnitPlatform()
}

tasks.jar {
    archiveFileName.set("obf.jar")
    isPreserveFileTimestamps = false
    isReproducibleFileOrder = true
}

tasks.register<Copy>("installGameJar") {
    from(tasks.jar)
    into(layout.projectDirectory.dir("heroes/jars"))
}
