package com.weather.api.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import org.springframework.web.bind.annotation.RestController;

/** The API's architecture rules. */
@AnalyzeClasses(packages = "com.weather.api", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

  /** Feature packages under com.weather.api don't depend on each other in a cycle. */
  @ArchTest
  static final ArchRule FEATURE_PACKAGES_ARE_FREE_OF_CYCLES =
      slices().matching("com.weather.api.(*)..").should().beFreeOfCycles();

  /** Controllers are the API's entry points: no other class depends on them. */
  @ArchTest
  static final ArchRule NOTHING_DEPENDS_ON_CONTROLLERS =
      noClasses()
          .that().areNotAnnotatedWith(RestController.class)
          .should().dependOnClassesThat().areAnnotatedWith(RestController.class)
          .allowEmptyShould(true);

  /** Controllers are named for what they are. */
  @ArchTest
  static final ArchRule CONTROLLERS_ARE_NAMED_CONTROLLER =
      classes()
          .that().areAnnotatedWith(RestController.class)
          .should().haveSimpleNameEndingWith("Controller")
          .allowEmptyShould(true);
}
