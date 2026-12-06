plugins {
    kotlin("plugin.serialization")
    application
}

application {
    mainClass.set("com.nuist.expense.client.MainKt")
}

dependencies {
    implementation(project(":common"))

    implementation("io.ktor:ktor-client-core:3.6.2")
    implementation("io.ktor:ktor-client-cio:3.6.2")
    implementation("io.ktor:ktor-client-content-negotiation:3.6.2")
    implementation("io.ktor:ktor-serialization-kotlinx-json:3.6.2")

    testImplementation("io.ktor:ktor-client-mock:3.6.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.11.0")
}
