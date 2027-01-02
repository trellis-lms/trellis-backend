package io.trellis.learningcontent.domain.answer.policy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.learningcontent.domain.answer.model.AnswerUnit;
import io.trellis.learningcontent.domain.video.value.ReadingPiece;
import io.trellis.learningcontent.domain.video.value.Readings;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import lombok.val;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Contract test: the server's answer comparer must give exactly the answers the browser's grader
 * gave, recorded in {@code contracts/testdata/answer-text.json}. Every difference is listed at
 * once.
 */
class AnswerTextVectorsTest {
  private static final Path VECTORS =
      Path.of(System.getProperty("trellis.contracts.dir"), "testdata", "answer-text.json");
  private static final int MIN_KEYS = 500;
  private static final int MIN_COMPARISONS = 490;
  private static final int MIN_BLANKS = 190;
  private static final int MIN_CARDS = 190;

  private static JsonNode root;

  @BeforeAll
  static void read() throws IOException {
    root = JsonMapper.builder().build().readTree(Files.readString(VECTORS));
  }

  @Test
  void everyKeyMatches() {
    // Given
    final List<String> wrong = new ArrayList<>();

    // When
    for (val testCase : root.path("keys")) {
      val language = testCase.path("language").asString();
      val text = testCase.path("text").asString();
      compare(
          wrong,
          language + " [" + text + "]",
          testCase.path("key").asString(),
          AnswerKey.of(text, language));
    }

    // Then
    assertEquals(List.of(), wrong);
    assertTrue(root.path("keys").size() > MIN_KEYS, "the vectors hold the keys");
  }

  @Test
  void everyComparisonMatches() {
    // Given
    final List<String> wrong = new ArrayList<>();

    // When
    for (val testCase : root.path("compare")) {
      val language = testCase.path("language").asString();
      val original = testCase.path("original").asString();
      val typed = testCase.path("typed").asString();
      val pieces = pieces(testCase.path("pieces"));
      val label = language + " [" + original + "] typed [" + typed + "]";
      val recorded = testCase.path("alignment");
      val alignment = AnswerAlignment.align(typed, original, language, pieces);
      compare(
          wrong,
          label + " expected",
          units(recorded.path("expected")),
          units(alignment.expected()));
      compare(wrong, label + " given", units(recorded.path("given")), units(alignment.given()));
      compare(
          wrong,
          label + " steps",
          steps(recorded.path("steps")),
          alignment.steps().stream()
              .map(step -> lower(step.kind()) + ":" + step.expected() + ":" + step.given())
              .toList());
      val dictation = DictationMarking.compare(typed, original, language, pieces);
      compare(
          wrong,
          label + " dictation",
          tokens(testCase.path("dictation")),
          dictation.tokens().stream()
                  .map(token -> token.text() + ":" + lower(token.state()))
                  .toList()
              + " "
              + dictation.accuracy());
      compare(
          wrong,
          label + " accent slip",
          testCase.path("accentSlip").asBoolean(),
          AnswerAlignment.isAccentSlip(typed, original, language));
    }

    // Then
    assertEquals(List.of(), wrong);
    assertTrue(root.path("compare").size() > MIN_COMPARISONS, "the vectors hold the comparisons");
  }

  @Test
  void everyBlankAndCardMatches() {
    // Given
    final List<String> wrong = new ArrayList<>();

    // When
    for (val testCase : root.path("cloze")) {
      val language = testCase.path("language").asString();
      val typed = testCase.path("typed").asString();
      val answer = testCase.path("answer").asString();
      compare(
          wrong,
          "blank " + language + " [" + typed + "] for [" + answer + "]",
          testCase.path("correct").asBoolean(),
          AnswerAlignment.isSameAnswer(typed, answer, language, pieces(testCase.path("pieces"))));
    }
    for (val testCase : root.path("typed")) {
      val card = testCase.path("card");
      val language = card.path("language").asString();
      val typed = testCase.path("typed").asString();
      final List<String> pronunciation = new ArrayList<>();
      card.path("pronunciation").forEach(reading -> pronunciation.add(reading.asString()));
      compare(
          wrong,
          "card " + language + " [" + typed + "] for [" + card.path("surface").asString() + "]",
          testCase.path("result").asString().toUpperCase(Locale.ROOT),
          TypedAnswerCheck.check(
                  typed,
                  card.path("surface").asString(),
                  card.path("lemma").asString(),
                  pronunciation,
                  language)
              .name());
    }

    // Then
    assertEquals(List.of(), wrong);
    assertTrue(root.path("cloze").size() > MIN_BLANKS, "the vectors hold the blanks");
    assertTrue(root.path("typed").size() > MIN_CARDS, "the vectors hold the cards");
  }

  private static void compare(
      final List<String> wrong, final String label, final Object expected, final Object actual) {
    if (!expected.equals(actual)) {
      wrong.add(label + ": expected " + expected + " got " + actual);
    }
  }

  private static String lower(final Enum<?> value) {
    return value.name().toLowerCase(Locale.ROOT);
  }

  private static List<ReadingPiece> pieces(final JsonNode node) {
    if (node.isMissingNode()) {
      return null;
    }
    final List<ReadingPiece> pieces = new ArrayList<>();
    for (val piece : node) {
      val kana = piece.path("readings").path("kana");
      pieces.add(
          new ReadingPiece(
              piece.path("text").asString(),
              kana.isMissingNode() ? null : new Readings(kana.asString(), null, null),
              piece.path("isUncertain").asBoolean(false)));
    }
    return pieces;
  }

  private static List<String> units(final JsonNode node) {
    final List<String> units = new ArrayList<>();
    for (val unit : node) {
      val said = unit.path("said");
      units.add(
          unit.path("text").asString()
              + "@"
              + unit.path("from").asInt()
              + "-"
              + unit.path("to").asInt()
              + (said.isMissingNode() ? "" : "=" + said.asString()));
    }
    return units;
  }

  private static List<String> units(final List<AnswerUnit> units) {
    return units.stream()
        .map(
            unit ->
                unit.text()
                    + "@"
                    + unit.from()
                    + "-"
                    + unit.to()
                    + (unit.said() == null ? "" : "=" + unit.said()))
        .toList();
  }

  private static List<String> steps(final JsonNode node) {
    final List<String> steps = new ArrayList<>();
    for (val step : node) {
      steps.add(
          step.path("kind").asString()
              + ":"
              + step.path("expected").asInt()
              + ":"
              + step.path("given").asInt());
    }
    return steps;
  }

  private static String tokens(final JsonNode node) {
    final List<String> tokens = new ArrayList<>();
    for (val token : node.path("tokens")) {
      tokens.add(token.path("text").asString() + ":" + token.path("state").asString());
    }
    return tokens + " " + node.path("accuracy").asInt();
  }
}
