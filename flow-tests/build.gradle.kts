plugins { java }

dependencies {
    testImplementation(project(":platform"))
    for (service in listOf("users", "accounts", "cards", "payments", "loans", "deposits", "notifications")) {
        testImplementation(project(":$service"))
    }
    testImplementation("com.h2database:h2:2.1.214")
    testImplementation("org.mapstruct:mapstruct:1.6.3")
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}
