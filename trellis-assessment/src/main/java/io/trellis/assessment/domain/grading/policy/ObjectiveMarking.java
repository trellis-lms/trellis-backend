package io.trellis.assessment.domain.grading.policy;

import io.trellis.assessment.api.dto.StatementScoring;
import io.trellis.assessment.domain.attempt.model.AnswerResponse;
import io.trellis.assessment.domain.grading.model.Share;
import io.trellis.assessment.domain.question.model.AnswerKey;
import io.trellis.assessment.domain.question.model.PairMatch;
import io.trellis.assessment.domain.question.model.QuestionBody;
import io.trellis.assessment.domain.question.model.StatementAnswer;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

/**
 * Marks what a machine can. Empty means a person has to: an essay with text in it, or stored data
 * that makes no sense. It never throws, because one paper that fails would hold back the whole
 * batch handed in with it.
 */
public final class ObjectiveMarking {
  /** The school-leaving exam's scale for a group of four: percent by number of right statements. */
  private static final int[] FOUR_STATEMENT_SCALE = {0, 10, 25, 50, 100};

  private static final int PERCENT = 100;

  private ObjectiveMarking() {}

  /**
   * @param response null when the question was not answered
   */
  public static Optional<Share> mark(
      final QuestionBody body, final AnswerResponse response, final StatementScoring scoring) {
    if (body == null || body.type() == null) {
      return Optional.empty();
    }
    final AnswerKey key = body.answerKey();
    final AnswerResponse given =
        response == null ? new AnswerResponse(null, null, null, null, null, null) : response;
    return switch (body.type()) {
      case SINGLE_CHOICE, MULTIPLE_CHOICE -> choice(key.correctOptionIds(), given.optionIds());
      case TRUE_FALSE -> truth(key.correct(), given.value());
      case TRUE_FALSE_GROUP ->
          statements(key.statementAnswers(), given.statementAnswers(), scoring);
      case SHORT_ANSWER -> shortAnswer(key.acceptedAnswers(), given.text());
      case PAIR -> pairs(key.pairs(), given.pairs());
      case ORDERING -> ordering(key.order(), given.orderedIds());
      case ESSAY ->
          ShortAnswerText.normalize(given.text()).isEmpty()
              ? Optional.of(Share.NONE)
              : Optional.empty();
    };
  }

  private static Optional<Share> choice(final List<String> correct, final List<String> chosen) {
    if (correct.isEmpty()) {
      return Optional.empty();
    }
    return allOrNothing(chosen != null && new HashSet<>(chosen).equals(new HashSet<>(correct)));
  }

  private static Optional<Share> truth(final Boolean correct, final Boolean value) {
    return correct == null ? Optional.empty() : allOrNothing(correct.equals(value));
  }

  private static Optional<Share> statements(
      final List<StatementAnswer> key,
      final List<AnswerResponse.StatementValue> given,
      final StatementScoring scoring) {
    final List<AnswerResponse.StatementValue> answers = given == null ? List.of() : given;
    if (key.isEmpty()
        || !distinct(key, StatementAnswer::statementId)
        || answers.stream().anyMatch(Objects::isNull)
        || !distinct(answers, AnswerResponse.StatementValue::statementId)) {
      return Optional.empty();
    }
    final int right =
        (int)
            key.stream()
                .filter(
                    statement ->
                        answers.contains(
                            new AnswerResponse.StatementValue(
                                statement.statementId(), statement.statementIsTrue())))
                .count();
    if (scoring != StatementScoring.PARTIAL) {
      return allOrNothing(right == key.size());
    }
    return Optional.of(
        key.size() == FOUR_STATEMENT_SCALE.length - 1
            ? new Share(FOUR_STATEMENT_SCALE[right], PERCENT)
            : new Share(right, key.size()));
  }

  private static Optional<Share> shortAnswer(final List<String> accepted, final String text) {
    if (accepted.isEmpty()) {
      return Optional.empty();
    }
    final String given = ShortAnswerText.normalize(text);
    return allOrNothing(
        !given.isEmpty()
            && accepted.stream().map(ShortAnswerText::normalize).anyMatch(given::equals));
  }

  private static Optional<Share> pairs(
      final List<PairMatch> key, final List<AnswerResponse.PairChoice> given) {
    if (key.isEmpty() || !distinct(key, PairMatch::leftId)) {
      return Optional.empty();
    }
    if (given == null || given.size() != key.size()) {
      return Optional.of(Share.NONE);
    }
    return allOrNothing(
        key.stream()
            .allMatch(
                pair ->
                    given.contains(new AnswerResponse.PairChoice(pair.leftId(), pair.rightId()))));
  }

  private static Optional<Share> ordering(final List<String> order, final List<String> given) {
    return order.isEmpty() ? Optional.empty() : allOrNothing(order.equals(given));
  }

  private static <T> boolean distinct(final List<T> parts, final Function<T, String> id) {
    final Set<String> seen = new HashSet<>();
    return parts.stream().map(id).allMatch(seen::add);
  }

  private static Optional<Share> allOrNothing(final boolean right) {
    return Optional.of(right ? Share.FULL : Share.NONE);
  }
}
