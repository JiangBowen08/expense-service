plugins {
    kotlin("plugin.serialization")
    application
}

application {
    mainClass.set("com.nuist.expense.server.ApplicationKt")
}

dependencies {
    implementation(project(":common"))

    implementation("io.ktor:ktor-server-core:3.6.2")
    implementation("io.ktor:ktor-server-netty:3.6.2")
    implementation("io.ktor:ktor-server-content-negotiation:3.6.2")
    implementation("io.ktor:ktor-serialization-kotlinx-json:3.6.2")
    implementation("io.ktor:ktor-server-status-pages:3.6.2")

    implementation("org.jetbrains.exposed:exposed-core:0.59.0")
    implementation("org.jetbrains.exposed:exposed-dao:0.59.0")
    implementation("org.jetbrains.exposed:exposed-jdbc:0.59.0")
    implementation("org.jetbrains.exposed:exposed-java-time:0.59.0")

    implementation("com.h2database:h2:2.5.252")
    implementation("org.postgresql:postgresql:42.7.15")
    implementation("ch.qos.logback:logback-classic:1.6.8")

    testImplementation("io.ktor:ktor-server-test-host:3.6.2")
    testImplementation("io.ktor:ktor-client-content-negotiation:3.6.2")
}

// Runs the standalone performance probe against an in-memory H2 server.
tasks.register<JavaExec>("performanceProbe") {
    group = "verification"
    mainClass.set("com.nuist.expense.server.benchmark.PerformanceProbeMainKt")
    classpath = sourceSets.test.get().runtimeClasspath
}
