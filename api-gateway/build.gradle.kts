plugins { application }
application { mainClass.set("dev.riverbank.gateway.GatewayApplication") }

dependencies {
    implementation(platform("org.springframework.boot:spring-boot-dependencies:3.5.15"))
    implementation("org.springframework.cloud:spring-cloud-starter-gateway-server-webflux:4.3.5")
    implementation("org.springframework.boot:spring-boot-starter-oauth2-resource-server")
    implementation("org.springframework.boot:spring-boot-starter-data-redis-reactive")
    implementation("org.springdoc:springdoc-openapi-starter-webflux-ui:2.8.17")
    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}
