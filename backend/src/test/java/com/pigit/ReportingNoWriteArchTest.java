package com.pigit;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import static com.tngtech.archunit.core.domain.JavaCall.Predicates.target;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.assignableTo;
import static com.tngtech.archunit.core.domain.properties.HasName.Predicates.name;
import static com.tngtech.archunit.core.domain.properties.HasOwner.Predicates.With.owner;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/** Reporting is a read-only OPEN module — must not mutate data. */
class ReportingNoWriteArchTest {

    private final JavaClasses classes = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("com.pigit.reporting");

    @Test
    void reportingMustNotCallJdbcTemplateUpdate() {
        noClasses()
                .that().resideInAPackage("com.pigit.reporting..")
                .should().callMethodWhere(target(owner(assignableTo(JdbcTemplate.class))).and(target(name("update"))))
                .because("Reporting module is read-only and must not write via JdbcTemplate.update")
                .allowEmptyShould(true)
                .check(classes);
    }

    @Test
    void reportingMustNotCallJdbcTemplateBatchUpdate() {
        noClasses()
                .that().resideInAPackage("com.pigit.reporting..")
                .should().callMethodWhere(target(owner(assignableTo(JdbcTemplate.class))).and(target(name("batchUpdate"))))
                .because("Reporting module is read-only and must not write via JdbcTemplate.batchUpdate")
                .allowEmptyShould(true)
                .check(classes);
    }

    @Test
    void reportingMustNotUseEntityManager() {
        noClasses()
                .that().resideInAPackage("com.pigit.reporting..")
                .should().dependOnClassesThat().areAssignableTo(EntityManager.class)
                .because("Reporting must not own JPA write ports")
                .allowEmptyShould(true)
                .check(classes);
    }
}
