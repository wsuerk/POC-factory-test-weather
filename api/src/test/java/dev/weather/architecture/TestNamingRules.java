package dev.weather.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import org.springframework.test.context.BootstrapWith;
import org.springframework.test.context.ContextConfiguration;

/**
 * The test conventions ADR 0003 records: a test that starts a Spring context is a scenario test named {@code *IT}, and
 * a unit test named {@code *Test} starts none.
 */
@AnalyzeClasses(packages = "dev.weather", importOptions = ImportOption.OnlyIncludeTests.class)
class TestNamingRules {

    @ArchTest
    static final ArchRule SPRING_CONTEXT_TESTS_ARE_NAMED_IT = classes()
            .that().areMetaAnnotatedWith(BootstrapWith.class)
            .or().areMetaAnnotatedWith(ContextConfiguration.class)
            .should().haveSimpleNameEndingWith("IT")
            .allowEmptyShould(true)
            .as("classes that start a Spring context are named *IT");

    @ArchTest
    static final ArchRule UNIT_TESTS_START_NO_SPRING_CONTEXT = noClasses()
            .that().haveSimpleNameEndingWith("Test")
            .should().beMetaAnnotatedWith(BootstrapWith.class)
            .orShould().beMetaAnnotatedWith(ContextConfiguration.class)
            .orShould().dependOnClassesThat().resideInAnyPackage("org.springframework.test.context..",
                    "org.springframework.boot.test..")
            .as("*Test classes start no Spring context");
}
