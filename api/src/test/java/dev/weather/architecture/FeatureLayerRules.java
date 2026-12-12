package dev.weather.architecture;

import static com.tngtech.archunit.base.DescribedPredicate.alwaysTrue;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAnyPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/**
 * The code structure ADR 0003 records: package by feature, and inside each feature a pure {@code domain}, an
 * {@code application} layer with the use cases and ports, and {@code adapters/in} and {@code adapters/out}.
 */
@AnalyzeClasses(packages = "dev.weather", importOptions = ImportOption.DoNotIncludeTests.class)
class FeatureLayerRules {

    @ArchTest
    static final ArchRule DOMAIN_IS_PURE = classes()
            .that().resideInAPackage("dev.weather.(*).domain..")
            .should().onlyDependOnClassesThat().resideInAnyPackage("java..", "dev.weather.*.domain..")
            .as("domain classes depend only on the JDK and domain classes (no Spring, no adapters)");

    @ArchTest
    static final ArchRule APPLICATION_DOES_NOT_USE_ADAPTERS = noClasses()
            .that().resideInAPackage("dev.weather.*.application..")
            .should().dependOnClassesThat().resideInAPackage("dev.weather.*.adapters..")
            .as("application classes don't depend on adapters");

    @ArchTest
    static final ArchRule CONTROLLERS_DO_NOT_CALL_OUTBOUND_ADAPTERS = noClasses()
            .that().resideInAPackage("dev.weather.*.adapters.in..")
            .should().dependOnClassesThat().resideInAPackage("dev.weather.*.adapters.out..")
            .as("inbound adapters (controllers) don't call outbound adapters");

    @ArchTest
    static final ArchRule FEATURES_DO_NOT_REACH_INTO_EACH_OTHER = slices()
            .matching("dev.weather.(*)..")
            .should().notDependOnEachOther()
            .ignoreDependency(alwaysTrue(), resideInAnyPackage("dev.weather.*.application..", "dev.weather.*.domain.."))
            .as("features use each other only through their use cases and the domain types those return, never through"
                    + " their adapters");
}
