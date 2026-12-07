package com.pigit;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

class ModulithArchitectureTest {

    private final ApplicationModules modules = ApplicationModules.of(PigitApplication.class);

    @Test
    void verifiesModularBoundaries() {
        modules.verify();
    }
}
