package dev.ledgerflow.core;

import static com.tngtech.archunit.base.DescribedPredicate.describe;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAnyPackage;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideOutsideOfPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;
import static org.assertj.core.api.Assertions.assertThat;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Hexagonal architecture: dependencies point inward and features meet only at their ports. */
class ArchitectureTest {

    private static final String ROOT = "dev.ledgerflow.core.";

    private static JavaClasses core;

    @BeforeAll
    static void importClasses() {
        core = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("dev.ledgerflow.core");
        // Guards against an importer that cannot read the bytecode version and would make every rule vacuous.
        assertThat(core.stream().filter(resideInAPackage("..domain..")::test)).hasSizeGreaterThan(15);
    }

    @Test
    void domainIsPlainJava() {
        classes().that().resideInAPackage("..domain..")
                .should().onlyDependOnClassesThat(resideInAnyPackage("java..", "..domain.."))
                .check(core);
        noClasses().that().resideInAPackage("..domain..")
                .should().dependOnClassesThat().resideInAnyPackage("java.sql..", "java.net.http..")
                .check(core);
    }

    @Test
    void applicationKnowsOnlyTheDomainPortsAndTransactionDemarcation() {
        classes().that().resideInAPackage("..application..")
                .should().onlyDependOnClassesThat(resideInAnyPackage("java..", "..domain..", "..application..",
                        "org.springframework.stereotype..", "org.springframework.transaction.annotation.."))
                .check(core);
        noClasses().that().resideInAPackage("..application..")
                .should().dependOnClassesThat().resideInAnyPackage("java.sql..", "..adapter..")
                .check(core);
    }

    @Test
    void portsAreIndependentOfTheServicesBehindThem() {
        noClasses().that().resideInAPackage("..application.port..")
                .should().dependOnClassesThat(resideInAPackage("..application")
                        .or(resideInAPackage("org.springframework..")))
                .check(core);
        classes().that().resideInAPackage("..application.port.out..").should().beInterfaces().check(core);
    }

    @Test
    void webAdaptersUseInboundPortsOnly() {
        noClasses().that().resideInAPackage("..adapter.in..")
                .should().dependOnClassesThat(resideInAnyPackage("..adapter.out..", "..application.port.out..", "..application",
                        "java.sql..", "org.springframework.jdbc.."))
                .check(core);
    }

    @Test
    void outboundAdaptersDoNotCallUseCasesOrWeb() {
        noClasses().that().resideInAPackage("..adapter.out..")
                .should().dependOnClassesThat(resideInAnyPackage("..adapter.in..", "..application.port.in..", "..application"))
                .check(core);
    }

    @ParameterizedTest
    @ValueSource(strings = {"empresa", "cuenta", "tipopoliza", "poliza", "balance", "report"})
    void featuresReachEachOtherOnlyThroughApplicationPorts(String feature) {
        noClasses().that().resideInAPackage(ROOT + feature + "..")
                .should().dependOnClassesThat(describe("belong to another feature but are not one of its ports",
                        (JavaClass c) -> c.getPackageName().startsWith(ROOT)
                                && !c.getPackageName().startsWith(ROOT + feature + ".")
                                && !c.getPackageName().startsWith(ROOT + "shared.")
                                && resideOutsideOfPackage("..application.port..").test(c)))
                .check(core);
    }

    @Test
    void sharedCodeAndFeaturesDoNotDependOnTheCompositionRoot() {
        noClasses().that().resideInAPackage(ROOT + "shared..")
                .should().dependOnClassesThat(resideInAPackage("dev.ledgerflow.core..").and(resideOutsideOfPackage(ROOT + "shared..")))
                .check(core);
        noClasses().that().resideOutsideOfPackage(ROOT + "config..")
                .should().dependOnClassesThat().resideInAPackage(ROOT + "config..")
                .check(core);
    }

    @Test
    void thereAreNoCycles() {
        slices().matching(ROOT + "(*)..").should().beFreeOfCycles().check(core);
        slices().matching(ROOT + "(**)").should().beFreeOfCycles().check(core);
    }
}
