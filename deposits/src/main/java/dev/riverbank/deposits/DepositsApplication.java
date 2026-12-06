package dev.riverbank.deposits;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication(scanBasePackages = {"dev.riverbank.common", "dev.riverbank.platform", "dev.riverbank.deposits"})
public class DepositsApplication {
    public static void main(String[] args) {
        SpringApplication.run(DepositsApplication.class, args);
    }
}
