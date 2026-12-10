package dev.anden;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/**
 * The module boundaries of docs/ARCHITECTURE.md, checked on the compiled classes. {@code config}
 * and the application class are shared by every module and stay out of the rules.
 */
@AnalyzeClasses(packages = "dev.anden", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

  @ArchTest
  static final ArchRule modulesOnlyUseWhatTheTableSays =
      layeredArchitecture()
          .consideringOnlyDependenciesInLayers()
          .layer("Statics")
          .definedBy("dev.anden.gtfs.statics..")
          .layer("Realtime")
          .definedBy("dev.anden.gtfs.realtime..")
          .layer("Live")
          .definedBy("dev.anden.live..")
          .layer("Punctuality")
          .definedBy("dev.anden.punctuality..")
          .layer("Alerts")
          .definedBy("dev.anden.alerts..")
          .layer("Api")
          .definedBy("dev.anden.api..")
          .whereLayer("Api")
          .mayNotBeAccessedByAnyLayer()
          .whereLayer("Punctuality")
          .mayOnlyBeAccessedByLayers("Api")
          .whereLayer("Alerts")
          .mayOnlyBeAccessedByLayers("Api")
          .whereLayer("Live")
          .mayOnlyBeAccessedByLayers("Punctuality", "Api")
          // Punctuality reads the train's status, which LiveTrain carries from the feed.
          .whereLayer("Realtime")
          .mayOnlyBeAccessedByLayers("Live", "Punctuality", "Alerts", "Api")
          .whereLayer("Statics")
          .mayOnlyBeAccessedByLayers("Live", "Alerts", "Api");

  @ArchTest
  static final ArchRule modulesHaveNoCycles =
      slices().matching("dev.anden.(**)").should().beFreeOfCycles();

  /** D-015: the protobuf types stay in the module that reads the feed. */
  @ArchTest
  static final ArchRule protobufStaysInTheFeedReader =
      noClasses()
          .that()
          .resideOutsideOfPackage("dev.anden.gtfs.realtime..")
          .should()
          .dependOnClassesThat()
          .resideInAPackage("com.google.transit.realtime..");
}
