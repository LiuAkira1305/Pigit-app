package com.pigit;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication(scanBasePackages = "com.pigit")
@ConfigurationPropertiesScan("com.pigit")
@EnableScheduling
@EnableAsync
public class PigitApplication {
    public static void main(String[] args) {
        SpringApplication.run(PigitApplication.class, args);
    }
}