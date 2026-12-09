plugins { `java-library` }

dependencies {
    api(project(":common"))
    api(platform("org.springframework.boot:spring-boot-dependencies:3.2.1"))
    api(platform("org.springframework.cloud:spring-cloud-dependencies:2023.0.5"))
    api("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    api("org.springframework.boot:spring-boot-starter-oauth2-resource-server")
    api("org.springframework.cloud:spring-cloud-starter-openfeign")
    implementation("org.springdoc:springdoc-openapi-starter-webmvc-api:2.5.0")
    api("org.springframework.kafka:spring-kafka")
    compileOnly("org.projectlombok:lombok")
    annotationProcessor("org.projectlombok:lombok:1.18.30")
    runtimeOnly("org.postgresql:postgresql")
}
