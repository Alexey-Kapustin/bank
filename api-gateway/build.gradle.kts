plugins { application }
application { mainClass.set("dev.riverbank.gateway.GatewayApplication") }

dependencies {
    implementation(platform("org.springframework.boot:spring-boot-dependencies:3.5.15"))
    implementation("org.springframework.cloud:spring-cloud-starter-gateway-server-webflux:4.3.5")
    implementation("org.springframework.boot:spring-boot-starter-oauth2-resource-server")
    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}
