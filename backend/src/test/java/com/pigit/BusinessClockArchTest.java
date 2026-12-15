package com.pigit;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * Architecture rule (Section 1.7.1): business dates must always come from BusinessClock
 * (Asia/Ho_Chi_Minh), never directly from LocalDate.now().
 */
class BusinessClockArchTest {

    private final JavaClasses classes = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("com.pigit");

    @Test
    void businessModulesMustUseBusinessClockInsteadOfLocalDateNow() {
        noClasses()
                .that().resideOutsideOfPackage("com.pigit.shared.time..")
                .should().callMethod(LocalDate.class, "now")
                .because("All business dates must be obtained through BusinessClock (Asia/Ho_Chi_Minh)")
                .check(classes);
    }
}
