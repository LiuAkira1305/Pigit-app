package com.pigit;

import com.pigit.ledger.domain.LedgerEntry;
import com.pigit.ledger.infrastructure.MainLedgerWriteRepository;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.core.domain.JavaCall.Predicates.target;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.assignableTo;
import static com.tngtech.archunit.core.domain.properties.HasName.Predicates.nameStartingWith;
import static com.tngtech.archunit.core.domain.properties.HasOwner.Predicates.With.owner;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * Architecture constraint C1: ONLY {@code LedgerPostingService} may write to {@code main_ledgers}
 * (enforced strictly at build time by ArchUnit; DB triggers & privileges form layers 2 and 3).
 */
class LedgerPostingArchTest {

    private final JavaClasses classes = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("com.pigit");

    @Test
    void onlyLedgerPostingServiceMayDependOnMainLedgerWriteRepository() {
        noClasses()
                .that().doNotHaveSimpleName("LedgerPostingService")
                .should().dependOnClassesThat().haveSimpleName("MainLedgerWriteRepository")
                .because("Constraint C1: Main Ledger writes must go exclusively through LedgerPostingService")
                .check(classes);
    }

    @Test
    void onlyLedgerPostingServiceMayCallMainLedgerWriteRepositorySave() {
        noClasses()
                .that().doNotHaveSimpleName("LedgerPostingService")
                .should().callMethod(MainLedgerWriteRepository.class, "save", LedgerEntry.class)
                .because("Constraint C1: Main Ledger INSERT must go exclusively through LedgerPostingService")
                .check(classes);
    }

    @Test
    void onlyLedgerPostingServiceMayInvokeLedgerEntryFactories() {
        noClasses()
                .that().doNotHaveSimpleName("LedgerPostingService")
                .and().doNotHaveSimpleName("LedgerEntry")
                .should().callMethodWhere(
                        target(owner(assignableTo(LedgerEntry.class)))
                                .and(target(nameStartingWith("from")))
                )
                .because("Constraint C1: Only LedgerPostingService may instantiate Main Ledger entries")
                .check(classes);
    }
}
