import com.diffplug.gradle.spotless.SpotlessExtension

plugins {
    base
    id("com.diffplug.spotless") version "8.12.0" apply false
}

subprojects {
    apply(plugin = "java")
    apply(plugin = "com.diffplug.spotless")
    group = "dev.riverbank"
    version = "1.0.0"

    repositories { mavenCentral() }
    extensions.configure<JavaPluginExtension> {
        toolchain.languageVersion.set(JavaLanguageVersion.of(21))
    }
    extensions.configure<SpotlessExtension> {
        // Keep formatting opt-in until the existing Java sources are formatted.
        isEnforceCheck = false
        java {
            palantirJavaFormat()
        }
    }
    tasks.withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
        options.compilerArgs.add("-parameters")
    }
    tasks.withType<Test>().configureEach { useJUnitPlatform() }
}

val mapstructVersion = "1.6.3"

val bankingServices = file("services.txt").readLines().filter { it.isNotBlank() }
configure((bankingServices + "api-gateway").map { project(":$it") }) {
    dependencies {
        "runtimeOnly"("net.logstash.logback:logstash-logback-encoder:7.4")
    }
    tasks.named<ProcessResources>("processResources") {
        from(rootProject.file("infra/logback-spring.xml"))
    }
}

configure(bankingServices.map { project(":$it") }) {
    apply(plugin = "application")
    extensions.configure<JavaApplication> {
        val service = project.name
        mainClass.set("dev.riverbank.$service.${service.replaceFirstChar { it.uppercase() }}Application")
    }
    dependencies {
        "implementation"(project(":common"))
        "implementation"(project(":platform"))
        if (file("src/main/resources/db/migration").isDirectory) {
            "runtimeOnly"("org.flywaydb:flyway-core")
        }
        "compileOnly"("org.projectlombok:lombok")
        "annotationProcessor"("org.projectlombok:lombok:1.18.30")
        "implementation"("org.mapstruct:mapstruct:$mapstructVersion")
        "annotationProcessor"("org.mapstruct:mapstruct-processor:$mapstructVersion")
        "annotationProcessor"("org.projectlombok:lombok-mapstruct-binding:0.2.0")
        "testImplementation"("org.springframework.boot:spring-boot-starter-test")
        "testRuntimeOnly"("org.junit.platform:junit-platform-launcher")
    }
}

project(":auth") {
    dependencies {
        "implementation"("org.springframework.boot:spring-boot-starter-data-redis")
    }
}
