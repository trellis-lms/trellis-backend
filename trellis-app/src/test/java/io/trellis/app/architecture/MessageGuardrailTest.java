package io.trellis.app.architecture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import lombok.val;
import org.junit.jupiter.api.Test;

/**
 * AGENTS.md "No inline exception or precondition messages": the text of an exception, of a {@code
 * requireNonNull} or {@code Checks} precondition and its field label comes from a {@code
 * <Module>Messages} catalogue, never from a literal at the throw site. Log text, tests, generated
 * code, the catalogues and the {@code <Module>Errors} factories (client-visible problem details)
 * are exempt.
 */
class MessageGuardrailTest {
  private static final String MODULE_PREFIX = "trellis-";
  private static final String MAIN_SOURCES = "src/main/java";
  private static final String GENERATED_DIRECTORY = "/generated/";
  private static final Pattern EXEMPT_FILE = Pattern.compile("(Messages|Errors)\\.java$");

  /** The message is the first argument, or the second after a simple first one (an error code). */
  private static final Pattern EXCEPTION_LITERAL =
      Pattern.compile(
          "new\\s+[\\w.]*(?:Exception|Error)\\s*\\(\\s*(?:[^,()\"]+(?:\\([^()]*\\))?\\s*,\\s*)?\"");

  private static final Pattern REQUIRE_NON_NULL_LITERAL =
      Pattern.compile("requireNonNull\\s*\\(\\s*[^,;]+?,\\s*\"");

  private static final Pattern CHECKS_LITERAL =
      Pattern.compile("Checks\\.\\w+\\s*\\(\\s*[^,;]+?,\\s*\"");

  private static final Pattern COMMENTS = Pattern.compile("/\\*.*?\\*/|//[^\\n]*", Pattern.DOTALL);

  private static final int MINIMUM_FILES_SCANNED = 200;

  @Test
  void noThrowSiteWritesItsMessageInline() throws IOException {
    val offenders = new ArrayList<String>();
    int scanned = 0;
    val root = repositoryRoot();
    try (Stream<Path> modules = Files.list(root)) {
      for (val module : modules.filter(MessageGuardrailTest::isModule).toList()) {
        try (Stream<Path> sources = Files.walk(module.resolve(MAIN_SOURCES))) {
          for (val file : sources.filter(MessageGuardrailTest::isScanned).toList()) {
            scanned++;
            for (val finding : inlineMessages(Files.readString(file))) {
              offenders.add(root.relativize(file) + ": " + finding);
            }
          }
        }
      }
    }
    assertTrue(
        scanned > MINIMUM_FILES_SCANNED, "Expected to discover the main sources: " + scanned);
    assertTrue(
        offenders.isEmpty(),
        () -> "Move these messages into the module's <Module>Messages catalogue: " + offenders);
  }

  @Test
  void theScannerRecognisesTheInlineFormsItForbids() {
    val inline =
        """
        throw new IllegalArgumentException("role must not be blank");
        throw new TrellisException(PlatformErrorCode.INVALID_CURSOR, "The page cursor is invalid");
        this.random = Objects.requireNonNull(random, "random");
        Checks.notNull(role, "role");
        throw new IllegalStateException(
            "Dead-letter write failed: " + outcome);
        """;
    val cataloguePlusComment =
        """
        // throw new IllegalArgumentException("in a comment");
        throw new IllegalArgumentException(CommonMessages.MUST_NOT_BE_BLANK.formatted(Fields.ROLE));
        Checks.notNull(role, CommonMessages.Fields.ROLE);
        throw new IllegalStateException(cause.getMessage(), cause);
        """;

    assertEquals(5, inlineMessages(inline).size());
    assertTrue(inlineMessages(cataloguePlusComment).isEmpty());
  }

  private static List<String> inlineMessages(final String source) {
    val code = COMMENTS.matcher(source).replaceAll("");
    val findings = new ArrayList<String>();
    for (val pattern : List.of(EXCEPTION_LITERAL, REQUIRE_NON_NULL_LITERAL, CHECKS_LITERAL)) {
      val matcher = pattern.matcher(code);
      while (matcher.find()) {
        findings.add(lineOf(code, matcher.start()));
      }
    }
    return findings;
  }

  private static String lineOf(final String code, final int offset) {
    val line = code.substring(0, offset).lines().count();
    return "line "
        + line
        + " (comments removed): "
        + code.substring(offset).lines().findFirst().orElse("").strip();
  }

  private static boolean isModule(final Path path) {
    return path.getFileName().toString().startsWith(MODULE_PREFIX)
        && Files.isDirectory(path.resolve(MAIN_SOURCES));
  }

  private static boolean isScanned(final Path path) {
    val name = path.toString();
    return name.endsWith(".java")
        && !name.contains(GENERATED_DIRECTORY)
        && !EXEMPT_FILE.matcher(name).find()
        && !path.getFileName().toString().equals("Checks.java");
  }

  /** Gradle runs a module's tests from the module directory, so the modules are its siblings. */
  private static Path repositoryRoot() {
    return Path.of("").toAbsolutePath().getParent();
  }
}
