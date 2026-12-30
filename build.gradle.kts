plugins {
    java
    application
    id("com.gradleup.shadow") version "8.3.5"
    id("io.freefair.lombok") version "8.12.2"
}

val jdaVersion = "5.2.2"


repositories {
    mavenCentral()
}

dependencies {
    implementation("net.dv8tion:JDA:$jdaVersion")
    implementation("ch.qos.logback:logback-classic:1.5.13")
    implementation("io.github.cdimascio:dotenv-java:2.2.4")
    implementation("com.google.guava:guava:17.0")
    implementation("io.freefair.lombok:io.freefair.lombok.gradle.plugin:8.12.2")
    implementation("com.google.code.gson:gson:2.8.0")
    implementation("commons-io:commons-io:2.18.0")
    implementation("org.xerial:sqlite-jdbc:3.49.1.0")
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
    options.isIncremental = true

    // Set this to the version of java you want to use,
    // the minimum required for JDA is 1.8
    sourceCompatibility = "1.8"
}

application {
    mainClass.set("com.prism.Main")
}

group = "com.prism"
version = "1.2.0"

tasks.named<com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar>("shadowJar") {
    archiveBaseName.set("VariColour-MediaServer")
    archiveClassifier.set("Release")
    archiveVersion.set(version.toString()) // Keeps the version out of the final filename string
}
