package com.pigit;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest
@TestPropertySource(properties = {
        "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration,"
                + "org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration,"
                + "org.springframework.boot.autoconfigure.jdbc.DataSourceTransactionManagerAutoConfiguration"
})
class PigitApplicationTests {

    @Test
    void contextLoadsWithoutDatabase() {
        // Smoke test for classpath / bean wiring of non-DB components is limited;
        // full context requires MySQL. ModulithArchitectureTest covers module boundaries.
    }
}
