package com.pigit;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "com.pigit")
public class PigitApplication {
    public static void main(String[] args) {
        SpringApplication.run(PigitApplication.class, args);
    }
}
