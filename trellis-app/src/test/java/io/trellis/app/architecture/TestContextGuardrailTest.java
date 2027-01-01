package io.trellis.app.architecture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import io.trellis.app.support.SecurityTestContext;
import java.lang.annotation.Annotation;
import java.lang.reflect.AnnotatedElement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import lombok.val;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.BootstrapWith;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

/**
 * Every distinct test configuration is one more application context kept in the test JVM, each with
 * its own connection pool, schedulers and threads. Integration tests therefore share {@link
 * SecurityTestContext}, and each exception is listed here with its reason.
 */
class TestContextGuardrailTest {
  private static final Map<String, String> OWN_CONTEXT =
      Map.of(
          "io.trellis.app.ContextLoadTest",
          "proves the application starts without any test double that could hide a wiring fault",
          "io.trellis.app.contracts.ApiContractsExport",
          "exports the contract of the application without test doubles, in a JVM of its own",
          "io.trellis.app.AspectOrderingTest",
          "replaces the platform collaborators with journaling ones",
          "io.trellis.app.ForgotPasswordRateLimitTest",
          "mocks the rate limiter and persistence to prove a refused request reaches neither",
          "io.trellis.app.notification.NotificationFlowTest",
          "runs the outbox relay, which every other test keeps off",
          "io.trellis.app.identity.SingleActiveSessionNativeTest",
          "turns single active session on and raises the login quotas",
          "io.trellis.app.video.WordDictionaryTest",
          "reads recorded Wiktionary pages, which the in-memory cache must not pass to other tests");

  private static final List<Class<? extends Annotation>> CONTEXT_CHANGING =
      List.of(
          MockitoBean.class,
          MockitoSpyBean.class,
          TestBean.class,
          TestPropertySource.class,
          DynamicPropertySource.class,
          DirtiesContext.class,
          ActiveProfiles.class,
          ContextConfiguration.class,
          Import.class,
          SpringBootTest.class);

  /** Prefix of the Boot test slices' switches, each of which makes a context of its own. */
  private static final String AUTO_CONFIGURE = "AutoConfigure";

  @Test
  void integrationTestsShareOneContextUnlessListed() {
    // When
    val violations =
        springTests()
            .filter(test -> !OWN_CONTEXT.containsKey(test.getName()))
            .flatMap(test -> violationsOf(test).stream())
            .sorted()
            .toList();

    // Then
    assertEquals(
        List.of(),
        violations,
        "Use @SecurityTestContext and add what the test replaces to it, or list the class in"
            + " TestContextGuardrailTest.OWN_CONTEXT with the reason it needs its own context.");
  }

  @Test
  void everyListedExceptionStillNeedsItsOwnContext() {
    // When
    val needed =
        springTests().filter(test -> !violationsOf(test).isEmpty()).map(Class::getName).toList();
    val stale = OWN_CONTEXT.keySet().stream().filter(test -> !needed.contains(test)).toList();

    // Then
    assertEquals(List.of(), stale, "Remove these from OWN_CONTEXT");
  }

  private static Stream<Class<?>> springTests() {
    val tests =
        new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.ONLY_INCLUDE_TESTS)
                .importPackages("io.trellis.app")
                .stream()
                .<Class<?>>map(javaClass -> javaClass.reflect())
                .filter(type -> !type.isAnnotation())
                .filter(type -> AnnotatedElementUtils.hasAnnotation(type, BootstrapWith.class))
                .toList();
    assertFalse(tests.isEmpty(), "the scan found no Spring test");
    return tests.stream();
  }

  // A test's configuration is also what its base classes, its interfaces and its @Nested classes
  // declare, directly or through a composed annotation.
  private static List<String> violationsOf(final Class<?> test) {
    val violations = new ArrayList<String>();
    if (!AnnotatedElementUtils.hasAnnotation(test, SecurityTestContext.class)) {
      violations.add(test.getName() + " does not use @SecurityTestContext");
    }
    inspect(test, test, violations);
    return violations;
  }

  private static void inspect(
      final Class<?> test, final Class<?> declaring, final List<String> violations) {
    for (val type : hierarchyOf(declaring)) {
      final Stream<AnnotatedElement> declared =
          Stream.<Stream<? extends AnnotatedElement>>of(
                  Stream.of(type),
                  Arrays.stream(type.getDeclaredFields()),
                  Arrays.stream(type.getDeclaredMethods()))
              .flatMap(elements -> elements);
      declared
          .flatMap(element -> contextChangesOf(element, new HashSet<>()))
          .forEach(change -> violations.add(test.getName() + " declares @" + change));

      for (val member : type.getDeclaredClasses()) {
        if (member.isAnnotationPresent(TestConfiguration.class)) {
          violations.add(member.getName() + " is a nested @TestConfiguration");
        }
        if (member.isAnnotationPresent(Nested.class)) {
          inspect(test, member, violations);
        }
      }
    }
  }

  /** The class, its superclasses and every interface any of them implements. */
  private static Set<Class<?>> hierarchyOf(final Class<?> type) {
    val hierarchy = new LinkedHashSet<Class<?>>();
    if (type == null || type == Object.class) {
      return hierarchy;
    }
    hierarchy.add(type);
    hierarchy.addAll(hierarchyOf(type.getSuperclass()));
    Arrays.stream(type.getInterfaces()).forEach(face -> hierarchy.addAll(hierarchyOf(face)));
    return hierarchy;
  }

  // The shared annotation is skipped with everything it is composed of; whatever stands next to it,
  // or inside another composed annotation, counts.
  private static Stream<String> contextChangesOf(
      final AnnotatedElement element, final Set<Class<? extends Annotation>> seen) {
    final Stream<String> direct =
        CONTEXT_CHANGING.stream()
            .filter(type -> element.getDeclaredAnnotationsByType(type).length > 0)
            .map(Class::getSimpleName);
    final Stream<String> composed =
        Arrays.stream(element.getDeclaredAnnotations())
            .<Class<? extends Annotation>>map(Annotation::annotationType)
            .filter(type -> type != SecurityTestContext.class)
            .filter(type -> !type.getName().startsWith("java.lang."))
            .filter(seen::add)
            .flatMap(
                type ->
                    Stream.concat(
                        Stream.of(type.getSimpleName())
                            .filter(name -> name.startsWith(AUTO_CONFIGURE)),
                        contextChangesOf(type, seen)));
    return Stream.concat(direct, composed);
  }
}
