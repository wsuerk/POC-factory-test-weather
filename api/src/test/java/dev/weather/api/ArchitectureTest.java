package dev.weather.api;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import org.springframework.web.bind.annotation.RestController;

/** Architecture rules for the API, checked with ArchUnit. */
@AnalyzeClasses(packages = "dev.weather.api", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

  @ArchTest
  static final ArchRule controllersAreNamedController =
      classes().that().areAnnotatedWith(RestController.class)
          .should().haveSimpleNameEndingWith("Controller");

  @ArchTest
  static final ArchRule featurePackagesAreFreeOfCycles =
      slices().matching("dev.weather.api.(*)..").should().beFreeOfCycles();

  @ArchTest
  static final ArchRule noClassDependsOnTheApplicationClass =
      noClasses().that().doNotHaveSimpleName("WeatherApiApplication")
          .should().dependOnClassesThat().haveSimpleName("WeatherApiApplication");
}
