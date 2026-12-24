package io.trellis.app.assessment;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.trellis.assessment.api.dto.QuestionType;
import io.trellis.assessment.api.dto.StatementScoring;
import io.trellis.assessment.domain.attempt.model.AnswerResponse;
import io.trellis.assessment.domain.grading.policy.ObjectiveMarking;
import io.trellis.assessment.domain.question.model.AnswerKey;
import io.trellis.assessment.domain.question.model.PairMatch;
import io.trellis.assessment.domain.question.model.QuestionBody;
import io.trellis.assessment.domain.question.model.StatementAnswer;
import java.math.BigDecimal;
import java.util.List;
import java.util.stream.IntStream;
import lombok.val;
import org.junit.jupiter.api.Test;

/** What a machine gives each kind of answer. */
class ObjectiveMarkingTest {
  private static final String PERSON = "person";

  @Test
  void aChoiceNeedsExactlyTheCorrectOptionsInAnyOrder() {
    val single = body(QuestionType.SINGLE_CHOICE, key(List.of("A"), null, null, null, null, null));
    val multiple =
        body(QuestionType.MULTIPLE_CHOICE, key(List.of("A", "B"), null, null, null, null, null));

    assertEquals("1.00", points(single, options("A")));
    assertEquals("0.00", points(single, options("B")));
    assertEquals("0.00", points(single, null));
    assertEquals("1.00", points(multiple, options("B", "A")));
    assertEquals("0.00", points(multiple, options("A")));
    assertEquals("0.00", points(multiple, options("A", "B", "C")));
    assertEquals("0.00", points(multiple, options()));
  }

  @Test
  void trueOrFalseNeedsTheKeysValue() {
    val truth = body(QuestionType.TRUE_FALSE, key(null, false, null, null, null, null));

    assertEquals("1.00", points(truth, value(false)));
    assertEquals("0.00", points(truth, value(true)));
    assertEquals("0.00", points(truth, null));
  }

  @Test
  void aGroupOfFourFollowsTheScaleWhenPartialAndIsAllOrNothingOtherwise() {
    val four = group(4);
    val partial = List.of("0.00", "0.10", "0.25", "0.50", "1.00");

    for (int right = 0; right <= 4; right++) {
      assertEquals(
          partial.get(right), points(four, statements(4, right), StatementScoring.PARTIAL, "1"));
      assertEquals(
          right == 4 ? "1.00" : "0.00",
          points(four, statements(4, right), StatementScoring.ALL_OR_NOTHING, "1"));
    }
  }

  @Test
  void aGroupOfAnotherSizeGivesTheShareThatIsRight() {
    for (val size : List.of(2, 3, 5, 6)) {
      for (int right = 0; right <= size; right++) {
        val expected =
            BigDecimal.valueOf(right)
                .divide(BigDecimal.valueOf(size), 2, java.math.RoundingMode.HALF_UP)
                .toPlainString();

        assertEquals(
            expected,
            points(group(size), statements(size, right), StatementScoring.PARTIAL, "1"),
            right + " of " + size);
      }
    }
  }

  @Test
  void pointsAreRoundedHalfUpToTwoDecimals() {
    assertEquals("1.75", points(group(4), statements(4, 4), StatementScoring.PARTIAL, "1.75"));
    assertEquals("0.88", points(group(4), statements(4, 3), StatementScoring.PARTIAL, "1.75"));
    assertEquals("0.18", points(group(4), statements(4, 1), StatementScoring.PARTIAL, "1.75"));
  }

  @Test
  void anUnansweredStatementIsNotRight() {
    val answeredThree = statements(3, 3);

    assertEquals("0.50", points(group(4), answeredThree, StatementScoring.PARTIAL, "1"));
    assertEquals("0.00", points(group(4), answeredThree, StatementScoring.ALL_OR_NOTHING, "1"));
    assertEquals("0.00", points(group(4), null, StatementScoring.PARTIAL, "1"));
  }

  @Test
  void aShortAnswerEqualsOneAcceptedAnswerAfterNormalizing() {
    val shortAnswer =
        body(
            QuestionType.SHORT_ANSWER,
            key(null, null, null, List.of("Hà Nội", "Thủ đô"), null, null));

    assertEquals("1.00", points(shortAnswer, text("\u3000HÀ \u00a0 NỘI ")));
    assertEquals("1.00", points(shortAnswer, text("thủ đô")));
    assertEquals("0.00", points(shortAnswer, text("Ha Noi")));
    assertEquals("0.00", points(shortAnswer, text("Hà Nội.")));
    assertEquals("0.00", points(shortAnswer, text("   ")));
  }

  @Test
  void matchingAndOrderingNeedEveryPlaceRight() {
    val pair =
        body(
            QuestionType.PAIR,
            key(
                null,
                null,
                null,
                null,
                List.of(new PairMatch("l1", "r1"), new PairMatch("l2", "r2")),
                null));
    val ordering =
        body(QuestionType.ORDERING, key(null, null, null, null, null, List.of("i1", "i2")));

    assertEquals("1.00", points(pair, pairs("l2", "r2", "l1", "r1")));
    assertEquals("0.00", points(pair, pairs("l1", "r1")));
    assertEquals("0.00", points(pair, pairs("l1", "r2", "l2", "r1")));
    assertEquals("1.00", points(ordering, ordered("i1", "i2")));
    assertEquals("0.00", points(ordering, ordered("i2", "i1")));
    assertEquals("0.00", points(ordering, null));
  }

  @Test
  void onlyAnEssayWithTextWaitsForAPerson() {
    val essay = body(QuestionType.ESSAY, key(null, null, null, null, null, null));

    assertEquals("0.00", points(essay, null));
    assertEquals("0.00", points(essay, text(" \u3000\u00a0\n\ufeff")));
    assertEquals(PERSON, points(essay, text("Because")));
  }

  @Test
  void aQuestionWhoseKeyMakesNoSenseIsLeftToAPerson() {
    val none = key(null, null, null, null, null, null);

    for (val type : QuestionType.values()) {
      if (type != QuestionType.ESSAY) {
        assertEquals(PERSON, points(body(type, none), options("A")), type.name());
      }
    }
    assertEquals(PERSON, points(null, options("A")));
    assertEquals(PERSON, points(body(QuestionType.SINGLE_CHOICE, null), options("A")));
  }

  private static String points(final QuestionBody body, final AnswerResponse response) {
    return points(body, response, StatementScoring.ALL_OR_NOTHING, "1");
  }

  private static String points(
      final QuestionBody body,
      final AnswerResponse response,
      final StatementScoring scoring,
      final String maximum) {
    return ObjectiveMarking.mark(body, response, scoring)
        .map(share -> share.pointsOf(new BigDecimal(maximum)).toPlainString())
        .orElse(PERSON);
  }

  private static QuestionBody body(final QuestionType type, final AnswerKey key) {
    return new QuestionBody(type, "?", null, key, null, null, null, null, null);
  }

  private static AnswerKey key(
      final List<String> correctOptionIds,
      final Boolean correct,
      final List<StatementAnswer> statements,
      final List<String> accepted,
      final List<PairMatch> pairs,
      final List<String> order) {
    return new AnswerKey(correctOptionIds, correct, statements, accepted, pairs, order);
  }

  /** A group whose statements are all true. */
  private static QuestionBody group(final int size) {
    val statements =
        IntStream.range(0, size).mapToObj(i -> new StatementAnswer("s" + i, true)).toList();
    return body(QuestionType.TRUE_FALSE_GROUP, key(null, null, statements, null, null, null));
  }

  /** Answers to the first {@code right} statements right and the rest of the group wrong. */
  private static AnswerResponse statements(final int size, final int right) {
    return new AnswerResponse(
        null,
        null,
        IntStream.range(0, size)
            .mapToObj(i -> new AnswerResponse.StatementValue("s" + i, i < right))
            .toList(),
        null,
        null,
        null);
  }

  private static AnswerResponse options(final String... ids) {
    return new AnswerResponse(List.of(ids), null, null, null, null, null);
  }

  private static AnswerResponse value(final boolean value) {
    return new AnswerResponse(null, value, null, null, null, null);
  }

  private static AnswerResponse text(final String text) {
    return new AnswerResponse(null, null, null, text, null, null);
  }

  private static AnswerResponse pairs(final String... ids) {
    return new AnswerResponse(
        null,
        null,
        null,
        null,
        IntStream.range(0, ids.length / 2)
            .mapToObj(i -> new AnswerResponse.PairChoice(ids[2 * i], ids[2 * i + 1]))
            .toList(),
        null);
  }

  private static AnswerResponse ordered(final String... ids) {
    return new AnswerResponse(null, null, null, null, null, List.of(ids));
  }
}
