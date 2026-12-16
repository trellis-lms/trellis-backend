package io.trellis.app.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.domain.JavaModifier;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import io.trellis.common.aop.Audited;
import io.trellis.common.aop.DistributedLock;
import io.trellis.common.aop.Idempotent;
import io.trellis.common.aop.LogExecution;
import io.trellis.common.aop.RateLimited;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.arch.ArchExempt;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.annotation.Annotation;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import lombok.val;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Architecture rules of the backend (production classes of every module). Each rule has an id; an
 * intentional exception is marked {@code @ArchExempt(rule = "<id>", reason = "...")} on the class
 * or method.
 */
class ArchitectureTest {
  private static final List<Class<? extends Annotation>> AOP_ANNOTATIONS =
      List.of(
          Audited.class,
          SecurityAudited.class,
          RequiresPermission.class,
          Idempotent.class,
          DistributedLock.class,
          LogExecution.class,
          RequiresFeature.class);

  /** {@code io.trellis.<module>} where the module is not part of the platform. */
  private static final String BUSINESS_MODULE_PACKAGE =
      "^io\\.trellis\\.(?!(?:app|common|platform)\\.)[a-z][a-z0-9]*";

  private static JavaClasses classes;

  @BeforeAll
  static void importClasses() {
    classes =
        new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("io.trellis");
  }

  /** Packages of the modules dissolved by decisions T18 and T19; nothing may recreate them. */
  private static final List<String> DISSOLVED_MODULE_PACKAGES =
      List.of("io.trellis.aop..", "io.trellis.platform.graphql..");

  /** Removed Gradle projects; ADR 0014 retains the events/web Java packages, not their projects. */
  private static final List<String> DISSOLVED_MODULES =
      List.of(
          "trellis-aop",
          "trellis-platform-graphql",
          "trellis-platform-security",
          "trellis-platform-persistence",
          "trellis-platform-observability",
          "trellis-platform-events",
          "trellis-platform-web");

  @Test
  void commonHasNoFrameworkDependencies() {
    noClasses()
        .that()
        .resideInAPackage("io.trellis.common..")
        .should()
        .dependOnClassesThat()
        .resideInAnyPackage(
            "org.springframework..",
            "tools.jackson..",
            "com.fasterxml..",
            "jakarta..",
            "io.trellis.platform..",
            "io.trellis.app..")
        .because("trellis-common must stay usable without any framework (decisions T19, T18)")
        .check(classes);
  }

  /**
   * The infrastructure packages stay independent of HTTP types even inside the merged module, so
   * non-servlet setup and consumer runs do not require the HTTP edge to be instantiated.
   */
  @Test
  void platformBaseDoesNotDependOnTheWebTier() {
    noClasses()
        .that()
        .resideInAnyPackage(
            "io.trellis.platform.persistence..",
            "io.trellis.platform.security..",
            "io.trellis.platform.observability..",
            "io.trellis.platform.aspect..",
            "io.trellis.platform.events..")
        .should()
        .dependOnClassesThat()
        .resideInAnyPackage(
            "io.trellis.platform.web..",
            "org.springframework.web..",
            "org.springframework.graphql..",
            "org.springframework.security.web..",
            "graphql..",
            "jakarta.servlet..")
        .because("platform infrastructure must remain usable in non-servlet runs (ADR 0014)")
        .check(classes);
  }

  /**
   * Removed Gradle modules must not reappear. Only the packages dissolved by T18/T19 are forbidden;
   * ADR 0014 preserves the events and web packages within platform.
   */
  @Test
  void dissolvedModulesDoNotComeBack() {
    noClasses()
        .should()
        .resideInAnyPackage(DISSOLVED_MODULE_PACKAGES.toArray(String[]::new))
        .because("T18/T19 merged these modules away; their content lives in common and platform")
        .check(classes);

    val settings = readRepoFile("settings.gradle.kts");
    for (val module : DISSOLVED_MODULES) {
      assertFalse(
          settings.contains('"' + module + '"'),
          "settings.gradle.kts still declares the dissolved module " + module);
      assertFalse(
          moduleDirectoryExists(module),
          module + "/ came back in the source tree; this Gradle module was merged away");
    }
  }

  /**
   * Any directory a dissolved module could come back as. Modules are one flat directory at the repo
   * root named after the Gradle project (decision T25); both current and legacy directory spellings
   * are checked, two levels deep to also catch a stray grouping directory. Dot-directories and
   * build output are skipped.
   */
  private static boolean moduleDirectoryExists(final String module) {
    val root = repoRoot();
    val directory = module.replaceFirst("^trellis-", "");
    try (Stream<Path> tree = Files.walk(root, 2)) {
      return tree.filter(Files::isDirectory)
          .filter(
              path -> {
                val relative = root.relativize(path).toString();
                return !relative.startsWith(".") && !relative.contains("build");
              })
          .anyMatch(
              path -> {
                val name = path.getFileName().toString();
                return name.equals(module) || name.equals(directory);
              });
    } catch (IOException e) {
      throw new UncheckedIOException("cannot walk the source tree", e);
    }
  }

  private static Path repoRoot() {
    // trellis.contracts.dir is <repo>/contracts, set for every test task by the java-library
    // convention.
    return Path.of(System.getProperty("trellis.contracts.dir")).getParent();
  }

  private static String readRepoFile(final String relative) {
    try {
      return Files.readString(repoRoot().resolve(relative));
    } catch (IOException e) {
      throw new UncheckedIOException("cannot read " + relative, e);
    }
  }

  @Test
  void platformModulesDoNotDependOnTheApp() {
    noClasses()
        .that()
        .resideInAnyPackage("io.trellis.common..", "io.trellis.platform..")
        .should()
        .dependOnClassesThat()
        .resideInAPackage("io.trellis.app..")
        .check(classes);
  }

  @Test
  void businessModulesDoNotDependOnTheApp() {
    noClasses()
        .that()
        .resideInAPackage("io.trellis.(*)..")
        .and()
        .resideOutsideOfPackages("io.trellis.app..", "io.trellis.common..", "io.trellis.platform..")
        .should()
        .dependOnClassesThat()
        .resideInAPackage("io.trellis.app..")
        .check(classes);
  }

  @Test
  void moduleIntegrationsUseOnlyPublicContractsOrAppFacingPorts() {
    classes().should(useOnlyPublicBusinessContracts()).check(classes);
  }

  @Test
  void publicContractsDoNotLeakModuleInternalsOrFrameworks() {
    noClasses()
        .that(inBusinessLayer("api"))
        .should()
        .dependOnClassesThat(
            inBusinessLayer("domain")
                .or(inBusinessLayer("application"))
                .or(inBusinessLayer("infrastructure"))
                .or(inBusinessLayer("web")))
        .orShould()
        .dependOnClassesThat()
        .resideInAnyPackage("org.springframework..", "jakarta.persistence..")
        .check(classes);
  }

  @Test
  void integrationRuleAcceptsAnAppDependencyOnAPort() {
    // Given
    val fixtures = new ClassFileImporter().importClasses(ValidAppIntegration.class);

    // When
    val result = classes().should(useOnlyPublicBusinessContracts()).evaluate(fixtures);

    // Then
    assertFalse(result.hasViolation(), result.getFailureReport().toString());
  }

  @Test
  void integrationRuleRejectsAnAppDependencyOnPersistence() {
    // Given
    val fixtures = new ClassFileImporter().importClasses(InvalidAppIntegration.class);

    // When
    val result = classes().should(useOnlyPublicBusinessContracts()).evaluate(fixtures);

    // Then
    assertTrue(result.hasViolation());
    assertTrue(result.getFailureReport().toString().contains("CourseJpaRepository"));
  }

  private static ArchCondition<JavaClass> useOnlyPublicBusinessContracts() {
    return new ArchCondition<>(
        "use only another business module's public api, or its application ports from the app") {
      @Override
      public void check(final JavaClass origin, final ConditionEvents events) {
        for (val dependency : origin.getDirectDependenciesFromSelf()) {
          val target = dependency.getTargetClass();
          if (!target.getPackageName().matches(BUSINESS_MODULE_PACKAGE + "(?:\\..*)?")) {
            continue;
          }
          val sameModule =
              origin
                  .getPackageName()
                  .split("\\.")[2]
                  .equals(target.getPackageName().split("\\.")[2]);
          val publicApi =
              target.getPackageName().matches(BUSINESS_MODULE_PACKAGE + "\\.api(?:\\..*)?");
          // The app assembles the modules, so it may call their ports without a pass-through layer.
          val appUsingPort =
              origin.getPackageName().startsWith("io.trellis.app.")
                  && target
                      .getPackageName()
                      .matches(BUSINESS_MODULE_PACKAGE + "\\.application(?:\\.[a-z0-9]+)*\\.port");
          val platform =
              origin.getPackageName().startsWith("io.trellis.platform.")
                  || origin.getPackageName().startsWith("io.trellis.common.");
          if (platform || (!sameModule && !publicApi && !appUsingPort)) {
            events.add(SimpleConditionEvent.violated(origin, dependency.getDescription()));
          }
        }
      }
    };
  }

  private static final class ValidAppIntegration {
    private io.trellis.learningcontent.application.course.port.CourseRepository courseRepository;
  }

  private static final class InvalidAppIntegration {
    private io.trellis.learningcontent.infrastructure.persistence.course.CourseJpaRepository
        courseRepository;
  }

  @Test
  void aopAnnotationsOnlyOnApplicationServices() {
    methods()
        .that(areAnnotatedWithAnyAopAnnotation())
        .and(notExempt("aop-application-layer"))
        .should()
        .beDeclaredInClassesThat()
        .resideInAPackage("..application..")
        .because(
            "aspects guard use cases; controllers, repositories and domain objects bypass or duplicate them")
        .allowEmptyShould(true)
        .check(classes);
  }

  @Test
  void rateLimitingBelongsToControllers() {
    methods()
        .that()
        .areAnnotatedWith(RateLimited.class)
        .should()
        .beDeclaredInClassesThat()
        .resideInAPackage("..web..")
        .andShould()
        .bePublic()
        .andShould()
        .notHaveModifier(JavaModifier.FINAL)
        .allowEmptyShould(true)
        .check(classes);
  }

  @Test
  void aopAnnotatedMethodsAreProxyable() {
    methods()
        .that(areAnnotatedWithAnyAopAnnotation())
        .should()
        .bePublic()
        .andShould()
        .notHaveModifier(JavaModifier.FINAL)
        .andShould()
        .notHaveModifier(JavaModifier.STATIC)
        .andShould(beDeclaredInNonFinalSpringBean())
        .because("Spring AOP proxies only intercept public, overridable methods of beans")
        .allowEmptyShould(true)
        .check(classes);
  }

  @Test
  void aopAnnotatedMethodsAreNeverSelfInvoked() {
    methods()
        .that(areAnnotatedWithAnyAopAnnotation())
        .should(notBeCalledFromTheirOwnClass())
        .because("a call through `this` skips the proxy, so the aspect silently does not run")
        .allowEmptyShould(true)
        .check(classes);
  }

  @Test
  void auditedMethodsAreTransactional() {
    methods()
        .that()
        .areAnnotatedWith(Audited.class)
        .should()
        .beAnnotatedWith(Transactional.class)
        .because("@Audited writes inside the business transaction")
        .allowEmptyShould(true)
        .check(classes);
  }

  @Test
  void noCommonPoolAsync() {
    noClasses()
        .should()
        .callMethod(CompletableFuture.class, "runAsync", Runnable.class)
        .orShould()
        .callMethod(CompletableFuture.class, "supplyAsync", Supplier.class)
        .because(
            "the common pool drops MDC, trace and RequestContext; pass the applicationTaskExecutor")
        .check(classes);
  }

  @Test
  void noDirectClockReads() {
    noClasses()
        .that(notExemptClass("no-direct-clock"))
        .should()
        .callMethod(Instant.class, "now")
        .orShould()
        .callMethod(LocalDateTime.class, "now")
        .orShould()
        .callMethod(LocalDate.class, "now")
        .orShould()
        .callMethod(OffsetDateTime.class, "now")
        .orShould()
        .callMethod(ZonedDateTime.class, "now")
        .orShould()
        .callMethod(System.class, "currentTimeMillis")
        .because("time comes from the injected java.time.Clock so tests and jobs can control it")
        .check(classes);
  }

  @Test
  void jpaStaysInPersistenceAdapters() {
    noClasses()
        .that()
        .resideOutsideOfPackages(
            "..infrastructure.persistence..",
            "io.trellis.platform.audit.persistence..",
            "io.trellis.platform.aspect.idempotency.persistence..",
            "io.trellis.platform.events.persistence..",
            "io.trellis.platform.security.audit.persistence..")
        .should()
        .dependOnClassesThat()
        .resideInAnyPackage("jakarta.persistence..", "org.hibernate..")
        .because(
            "entities and their mappings are an adapter detail; domain, application and web"
                + " must stay free of them (ADR 0004, which replaced the blanket ban of T10)")
        .check(classes);
  }

  /*
   * Business modules (io.trellis.<module>.{api,domain,application,infrastructure,web}, the Notification sample first):
   * web -> application -> domain, infrastructure implements application ports, nobody depends on web. Platform
   * modules, aop, common and the app are not business modules and are not matched.
   */

  @Test
  void businessDomainIsFrameworkFree() {
    noClasses()
        .that(inBusinessLayer("domain"))
        .should()
        .dependOnClassesThat(
            inBusinessLayer("application")
                .or(inBusinessLayer("infrastructure"))
                .or(inBusinessLayer("web")))
        .orShould()
        .dependOnClassesThat()
        .resideInAnyPackage("org.springframework..", "jakarta..", "tools.jackson..", "java.sql..")
        .because(
            "the domain holds rules only: no Spring, no SQL, no knowledge of use cases or adapters")
        .allowEmptyShould(true)
        .check(classes);
  }

  @Test
  void businessApplicationDoesNotDependOnAdapters() {
    noClasses()
        .that(inBusinessLayer("application"))
        .should()
        .dependOnClassesThat(inBusinessLayer("infrastructure").or(inBusinessLayer("web")))
        .because("use cases declare ports; infrastructure implements them and web calls them")
        .allowEmptyShould(true)
        .check(classes);
  }

  @Test
  void businessWebStaysThin() {
    noClasses()
        .that(inBusinessLayer("web"))
        .should()
        .dependOnClassesThat(inBusinessLayer("infrastructure"))
        .orShould()
        .dependOnClassesThat()
        .resideInAnyPackage("org.springframework.jdbc..", "io.trellis.platform.events.outbox..")
        .because(
            "REST and GraphQL controllers (resolvers included) go through application services, which"
                + " own authorization and transactions; a resolver reading a repository bypasses both")
        .allowEmptyShould(true)
        .check(classes);
  }

  @Test
  void nothingDependsOnBusinessWeb() {
    noClasses()
        .that(DescribedPredicate.not(inBusinessLayer("web")))
        .should()
        .dependOnClassesThat(inBusinessLayer("web"))
        .because("controllers are entry points; logic other modules need belongs in application")
        .allowEmptyShould(true)
        .check(classes);
  }

  private static DescribedPredicate<JavaClass> inBusinessLayer(final String layer) {
    val pattern = Pattern.compile(BUSINESS_MODULE_PACKAGE + "\\." + layer + "(\\..*)?$");
    return DescribedPredicate.describe(
        "are in the " + layer + " layer of a business module",
        type -> pattern.matcher(type.getPackageName()).matches());
  }

  private static DescribedPredicate<JavaMethod> areAnnotatedWithAnyAopAnnotation() {
    return DescribedPredicate.describe(
        "are annotated with a platform AOP annotation",
        method -> AOP_ANNOTATIONS.stream().anyMatch(method::isAnnotatedWith));
  }

  private static DescribedPredicate<JavaMethod> notExempt(final String rule) {
    return DescribedPredicate.describe(
        "are not exempt from " + rule,
        method ->
            !isExempt(method.tryGetAnnotationOfType(ArchExempt.class).orElse(null), rule)
                && !isExempt(
                    method.getOwner().tryGetAnnotationOfType(ArchExempt.class).orElse(null), rule));
  }

  private static DescribedPredicate<JavaClass> notExemptClass(final String rule) {
    return DescribedPredicate.describe(
        "are not exempt from " + rule,
        type -> !isExempt(type.tryGetAnnotationOfType(ArchExempt.class).orElse(null), rule));
  }

  private static boolean isExempt(final ArchExempt exempt, final String rule) {
    return exempt != null && exempt.rule().equals(rule);
  }

  private static ArchCondition<JavaMethod> beDeclaredInNonFinalSpringBean() {
    return new ArchCondition<>(
        "be declared in a non-final Spring bean (@Component or a stereotype)") {
      @Override
      public void check(final JavaMethod method, final ConditionEvents events) {
        val owner = method.getOwner();
        val bean =
            owner.isMetaAnnotatedWith(Component.class) || owner.isAnnotatedWith(Component.class);
        val ok = bean && !owner.getModifiers().contains(JavaModifier.FINAL);
        events.add(
            new SimpleConditionEvent(
                method, ok, method.getFullName() + " owner is not a non-final bean"));
      }
    };
  }

  private static ArchCondition<JavaMethod> notBeCalledFromTheirOwnClass() {
    return new ArchCondition<>("not be called from their own class") {
      @Override
      public void check(final JavaMethod method, final ConditionEvents events) {
        for (val call : method.getCallsOfSelf()) {
          if (call.getOriginOwner().equals(method.getOwner())) {
            events.add(
                SimpleConditionEvent.violated(
                    method, call.getDescription() + " bypasses the proxy (self-invocation)"));
          }
        }
      }
    };
  }
}
