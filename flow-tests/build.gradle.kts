plugins { java }

dependencies {
    testImplementation(project(":platform"))
    for (service in listOf("customers", "accounts", "cards", "payments", "loans", "deposits", "notifications")) {
        testImplementation(project(":$service"))
    }
    testImplementation("org.flywaydb:flyway-core")
    testImplementation(platform("org.testcontainers:testcontainers-bom:1.21.4"))
    testImplementation("org.testcontainers:junit-jupiter")
    testImplementation("org.testcontainers:postgresql")
    testImplementation("org.mapstruct:mapstruct:1.6.3")
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}
