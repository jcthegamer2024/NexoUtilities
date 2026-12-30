plugins {
    id("java")
    id("com.gradleup.shadow") version "9.6.1"
}

group = "org.sylvarion"
version = "1.5.3-dev"

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://repo.nexomc.com/releases")
}

dependencies {
    // Compile against the minimum supported API to keep one jar for 1.21.10 through 26.3.
    compileOnly("io.papermc.paper:paper-api:1.21.10-R0.1-SNAPSHOT")
    compileOnly("com.nexomc:nexo:1.30.2") { isTransitive = false }
    // Creative is supplied by Nexo at runtime.
    compileOnly("team.unnamed:creative-api:1.15.4") { isTransitive = false }
    compileOnly("com.nexomc:protectionlib:1.0.8") { isTransitive = false }
    compileOnly("it.unimi.dsi:fastutil:8.5.15")
    compileOnly("org.jetbrains.kotlin:kotlin-stdlib:2.3.20")
    // Compile against the Java 21 BetterModel API shared by the 2.x and 3.x lines.
    compileOnly("io.github.toxicity188:bettermodel-api:2.2.0") { isTransitive = false }
    compileOnly("io.github.toxicity188:bettermodel-bukkit-api:2.2.0") { isTransitive = false }
    implementation("org.bstats:bstats-bukkit:3.2.1")
    testImplementation(platform("org.junit:junit-bom:6.0.0"))
    testImplementation("net.kyori:adventure-api:4.20.0")
    testImplementation("io.papermc.paper:paper-api:1.21.10-R0.1-SNAPSHOT")
    testImplementation("org.junit.jupiter:junit-jupiter")
    testImplementation("org.mockito:mockito-core:5.20.0")
    testImplementation("team.unnamed:creative-api:1.15.4") { isTransitive = false }
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

java {
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(21)
    options.encoding = "UTF-8"
}

tasks.processResources {
    inputs.property("version", project.version)
    filesMatching("paper-plugin.yml") {
        expand("version" to project.version)
    }
}

tasks.test {
    useJUnitPlatform()
}

tasks.jar {
    archiveClassifier.set("plain")
}

tasks.shadowJar {
    archiveClassifier.set("")
    relocate("org.bstats", "org.sylvarion.nexoutilities.lib.bstats")
}

tasks.assemble {
    dependsOn(tasks.shadowJar)
}
