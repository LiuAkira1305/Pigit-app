package com.pigit;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * Architecture constraint C1: only LedgerPostingService may write to main_ledgers
 * (enforced at code-structure level; DB triggers are the second line of defense).
 */
class LedgerPostingArchTest {

    private final JavaClasses classes = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("com.pigit");

    @Test
    void onlyLedgerPostingServiceMayDependOnMainLedgerWriteRepository() {
        noClasses()
                .that().resideOutsideOfPackages("com.pigit.ledger.application..", "com.pigit.ledger.infrastructure..")
                .should().dependOnClassesThat().haveSimpleName("MainLedgerRepository")
                .because("Main Ledger writes must go through LedgerPostingService / ledger infrastructure only")
                .check(classes);
    }
}
