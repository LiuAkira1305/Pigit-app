package com.pigit;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication(scanBasePackages = "com.pigit")
@ConfigurationPropertiesScan("com.pigit")
public class PigitApplication {
    public static void main(String[] args) {
        SpringApplication.run(PigitApplication.class, args);
    }
}
