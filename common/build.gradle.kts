plugins { `java-library` }

dependencies {
    api(platform("org.springframework.boot:spring-boot-dependencies:3.2.1"))
    api("org.springframework.boot:spring-boot-starter-web")
    api("org.springframework.boot:spring-boot-starter-validation")
}
