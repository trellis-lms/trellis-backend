package io.trellis.learningcontent.domain.videolesson.policy;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.trellis.common.validation.Violation;
import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.domain.video.value.ReadingPiece;
import io.trellis.learningcontent.domain.videolesson.value.LessonContent;
import io.trellis.learningcontent.domain.videolesson.value.LessonCue;
import io.trellis.learningcontent.domain.videolesson.value.LessonWord;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class LessonContentRulesTest {
  private static final String VIDEO = "aaaaaaaaaaa";

  static Stream<Arguments> savedLimits() {
    return Stream.of(
        Arguments.of("title", titled("t".repeat(160)), titled("t".repeat(161))),
        Arguments.of("cues", withCues(cues(10_000, "a")), withCues(cues(10_001, "a"))),
        Arguments.of(
            "cues[0]", withCues(cues(1, "a".repeat(1_000))), withCues(cues(1, "a".repeat(1_001)))),
        Arguments.of("cues", withCues(cues(1_000, "a".repeat(1_000))), withCues(overTotal())),
        Arguments.of("keyCueIndexes", withKeys(12), withKeys(13)),
        Arguments.of("keyCueIndexes", withKeys(1), withKeys(0)),
        Arguments.of("words", withWords(words(30)), withWords(words(31))),
        Arguments.of(
            "words[0].word",
            withWords(List.of(word("w".repeat(60), "m", 0))),
            withWords(List.of(word("w".repeat(61), "m", 0)))),
        Arguments.of(
            "words[0].meaning",
            withWords(List.of(word("w", "m".repeat(200), 0))),
            withWords(List.of(word("w", "m".repeat(201), 0)))),
        Arguments.of(
            "words[0].cueIndex",
            withWords(List.of(word("w", "m", 11))),
            withWords(List.of(word("w", "m", 20)))));
  }

  @ParameterizedTest
  @MethodSource("savedLimits")
  void aLimitIsAcceptedAndOneOverItIsRefused(
      final String field, final LessonContent atLimit, final LessonContent over) {
    // When
    val accepted = fields(LessonContentRules::checkSave, atLimit);
    val refused = fields(LessonContentRules::checkSave, over);

    // Then
    assertEquals(List.of(), accepted);
    assertEquals(List.of(field), refused);
  }

  static Stream<LessonCue> faultyCues() {
    return Stream.of(
        new LessonCue(-1, 10, "a", null, List.of(), null),
        new LessonCue(10, 10, "a", null, List.of(), null),
        new LessonCue(0, 10, null, null, List.of(), null),
        new LessonCue(0, 10, "a\u0000", null, List.of(), null),
        new LessonCue(0, 10, "a", "\ud800", List.of(), null),
        new LessonCue(0, 10, "ab", null, List.of(new ReadingPiece("a", null, false)), null));
  }

  @ParameterizedTest
  @MethodSource("faultyCues")
  void aDraftRefusesAFaultyCaption(final LessonCue cue) {
    // When
    val refused = fields(LessonContentRules::checkDraft, withCues(List.of(cue)));

    // Then
    assertEquals(List.of("cues[0]"), refused);
  }

  @Test
  void anEmptyDraftIsAcceptedButCannotBeSaved() {
    // Given
    val empty = new LessonContent(VIDEO, null, null, 0, "en", null, null, null, null, null, null);

    // When
    val draft = fields(LessonContentRules::checkDraft, empty);
    val save = fields(LessonContentRules::checkSave, empty);

    // Then
    assertEquals(List.of(), draft);
    assertEquals(List.of("title", "cues", "keyCueIndexes"), save);
  }

  @Test
  void faultyCaptionsAreListedOnlyUpToTheReportLimit() {
    // Given
    val backwards = new LessonCue(10, 10, "a", null, List.of(), null);
    val content = withCues(Collections.nCopies(100, backwards));

    // When
    val refused = fields(LessonContentRules::checkDraft, content);

    // Then
    assertEquals(LessonContentRules.MAX_REPORTED_CUES, refused.size());
  }

  @Test
  void tidyingKeepsEachKeySentenceOnceInCaptionOrder() {
    // Given
    val content = content("  Title ", cues(3, "a"), List.of(2, 0, 2), List.of(word(" w ", "m", 0)));

    // When
    val tidied = content.tidied();

    // Then
    assertEquals("Title", tidied.title());
    assertEquals(List.of(0, 2), tidied.keyCueIndexes());
    assertEquals("w", tidied.words().getFirst().word());
  }

  private static List<String> fields(
      final BiConsumer<LessonContent, Violations> rule, final LessonContent content) {
    val violations = new Violations();
    rule.accept(content, violations);
    return violations.asList().stream().map(Violation::field).toList();
  }

  private static LessonContent content(
      final String title,
      final List<LessonCue> cues,
      final List<Integer> keys,
      final List<LessonWord> words) {
    return new LessonContent(
        VIDEO, title, "Channel", 60, "en", null, cues, keys, words, null, null);
  }

  private static LessonContent titled(final String title) {
    return content(title, cues(1, "a"), List.of(0), List.of());
  }

  private static LessonContent withCues(final List<LessonCue> cues) {
    return content("Title", cues, List.of(0), List.of());
  }

  private static LessonContent withKeys(final int count) {
    return content("Title", cues(20, "a"), IntStream.range(0, count).boxed().toList(), List.of());
  }

  private static LessonContent withWords(final List<LessonWord> words) {
    return content("Title", cues(20, "a"), List.of(0), words);
  }

  private static List<LessonCue> cues(final int count, final String text) {
    return Collections.nCopies(count, new LessonCue(0, 10, text, null, List.of(), null));
  }

  private static List<LessonCue> overTotal() {
    val cues = new ArrayList<>(cues(1_000, "a".repeat(1_000)));
    cues.set(0, new LessonCue(0, 10, "a".repeat(1_000), "b", List.of(), null));
    return cues;
  }

  private static LessonWord word(final String word, final String meaning, final int cueIndex) {
    return new LessonWord("id", word, meaning, cueIndex);
  }

  private static List<LessonWord> words(final int count) {
    return IntStream.range(0, count)
        .mapToObj(index -> new LessonWord("w" + index, "word", "meaning", 0))
        .toList();
  }
}
